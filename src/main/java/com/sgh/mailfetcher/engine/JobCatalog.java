package com.sgh.mailfetcher.engine;

import java.nio.file.Path;
import java.time.DateTimeException;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.quartz.CronExpression;
import org.springframework.stereotype.Component;

import com.sgh.mailfetcher.config.JobDefinition;
import com.sgh.mailfetcher.config.MailFetcherProperties;
import com.sgh.mailfetcher.config.NotificationSettings;
import com.sgh.mailfetcher.config.ProcessorDefinition.RuleDefinition;
import com.sgh.mailfetcher.processor.MailProcessor;
import com.sgh.mailfetcher.processor.MailProcessorRegistry;
import com.sgh.mailfetcher.processor.ProcessorSettingsBinder;
import com.sgh.mailfetcher.processor.attachment.AttachmentHandlerRegistry;
import com.sgh.mailfetcher.processor.rule.MailRuleRegistry;
import com.sgh.mailfetcher.source.MailProtocol;
import com.sgh.mailfetcher.source.MailSourceFactory;

import lombok.extern.slf4j.Slf4j;

/**
 * Registry of the configured jobs, built and validated once at startup (fail fast): every problem of every job
 * is collected and reported together, and the application does not start until the configuration is fixed.
 */
@Slf4j
@Component
public class JobCatalog {

	private final Map<String, MailJob> jobs;

	public JobCatalog(final MailFetcherProperties properties, final MailProcessorRegistry processors,
			final MailRuleRegistry rules, final AttachmentHandlerRegistry handlers,
			final ProcessorSettingsBinder settingsBinder, final MailSourceFactory sources) {
		final List<String> errors = new ArrayList<>();
		final ZoneId defaultZone = zone(properties.getDefaultZone(), "mailfetcher.default-zone", errors);
		final Path workspace = Path.of(properties.getWorkspace());
		final Map<String, MailJob> result = new LinkedHashMap<>();
		final List<JobDefinition> definitions = properties.getJobs();
		for (int index = 0; index < definitions.size(); index++) {
			final JobDefinition definition = definitions.get(index);
			final String label = definition.getName() != null ? definition.getName() : "jobs[" + index + "]";
			if (result.containsKey(definition.getName())) {
				errors.add(label + ": duplicate job name");
				continue;
			}
			try {
				result.put(definition.getName(), build(index, definition, defaultZone, workspace, processors, rules,
						handlers, settingsBinder, sources));
			} catch (RuntimeException e) {
				errors.add(label + ": " + e.getMessage());
			}
		}
		if (!errors.isEmpty()) {
			throw new InvalidJobConfigurationException(errors);
		}
		this.jobs = Collections.unmodifiableMap(result);
		log.info("{} mail job(s) configured: {}", jobs.size(), jobs.keySet());
	}

	public Collection<MailJob> all() {
		return jobs.values();
	}

	public Optional<MailJob> find(final String name) {
		return Optional.ofNullable(jobs.get(name));
	}

	public MailJob require(final String name) {
		return find(name).orElseThrow(() -> new JobNotFoundException(name));
	}

	private static MailJob build(final int index, final JobDefinition definition, final ZoneId defaultZone,
			final Path workspace, final MailProcessorRegistry processors, final MailRuleRegistry rules,
			final AttachmentHandlerRegistry handlers, final ProcessorSettingsBinder settingsBinder,
			final MailSourceFactory sources) {
		requireCron(definition.getCron(), "cron");
		final List<String> zoneErrors = new ArrayList<>();
		final ZoneId zone = definition.getZone() == null || definition.getZone().isBlank()
				? defaultZone
				: zone(definition.getZone(), "zone", zoneErrors);
		if (!zoneErrors.isEmpty()) {
			throw new IllegalArgumentException(zoneErrors.get(0));
		}
		if (!sources.supports(definition.getSource().getProtocol())) {
			throw new IllegalArgumentException("no mail source for protocol " + definition.getSource().getProtocol());
		}
		final String processorType = definition.getProcessor().getType();
		final MailProcessor<?> processor = processors.find(processorType)
				.orElseThrow(() -> new IllegalArgumentException(String.format(
						"unknown processor type '%s', known: %s", processorType, processors.types())));

		final BoundProcessor<?> bound = BoundProcessor.bind(processor, index, settingsBinder);
		final MailJob job = new MailJob(definition, zone, workspace.resolve(definition.getName()),
				rules.buildChain(definition.getProcessor().getRules()),
				handlers.resolver(definition.getProcessor().getHandlers()), bound);

		final boolean imap = definition.getSource().getProtocol() == MailProtocol.IMAP;
		if (definition.getArchive().isEnabled() && !imap) {
			log.warn("[{}] archive is only supported for IMAP and is ignored", definition.getName());
		}
		if (definition.getCleanup().isEnabled()) {
			requireCron(definition.getCleanup().getCron(), "cleanup.cron");
			if (!imap || !definition.getArchive().isEnabled()) {
				throw new IllegalArgumentException("cleanup needs an IMAP source with archive enabled");
			}
		}
		validateNotification(definition);
		log.info("[{}] {} -> processor '{}' with {} rule(s), handlers {}, zone {}, settings {}", definition.getName(),
				definition.getSource().getHost(), processorType, job.getRules().size(),
				job.getHandlers().extensions(), zone, bound.settings());
		return job;
	}

	private static void validateNotification(final JobDefinition definition) {
		final NotificationSettings notification = definition.getNotification();
		if (!notification.isEnabled()) {
			return;
		}
		if (notification.getUrl() == null || notification.getUrl().isBlank()) {
			throw new IllegalArgumentException("notification.url is required when notification is enabled");
		}
		for (final RuleDefinition rule : definition.getProcessor().getRules()) {
			if (!notification.getBounces().containsKey(rule.getRejectCode())) {
				log.warn("[{}] no bounce template for reject code '{}' (rule {}): rejected senders get no answer",
						definition.getName(), rule.getRejectCode(), rule.getType());
			}
		}
		if (notification.getTechnical().isEnabled()
				&& (notification.getTechnical().getRecipients() == null
						|| notification.getTechnical().getRecipients().isBlank())) {
			log.warn("[{}] notification.technical.recipients is empty: technical alerts are not sent",
					definition.getName());
		}
	}

	private static void requireCron(final String cron, final String property) {
		if (!CronExpression.isValidExpression(cron)) {
			throw new IllegalArgumentException(String.format("%s '%s' is not a valid Quartz cron expression", property, cron));
		}
	}

	private static ZoneId zone(final String zone, final String property, final List<String> errors) {
		try {
			return ZoneId.of(zone);
		} catch (DateTimeException e) {
			errors.add(String.format("%s '%s' is not a valid zone id", property, zone));
			return ZoneId.systemDefault();
		}
	}
}
