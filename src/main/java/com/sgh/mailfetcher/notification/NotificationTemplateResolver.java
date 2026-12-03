package com.sgh.mailfetcher.notification;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Component;

import com.sgh.mailfetcher.config.NotificationSettings;
import com.sgh.mailfetcher.config.NotificationSettings.BounceTemplate;
import com.sgh.mailfetcher.config.NotificationSettings.TechnicalAlert;

import lombok.extern.slf4j.Slf4j;

/**
 * Builds the email requests from a job's notification settings, with the DPP mail-fetcher rules:
 * <ul>
 * <li>bounce goes to the original sender, or to {@code forceSendTo} (the subject then names the original
 * sender), or to {@code businessRecipients} when the sender is unknown</li>
 * <li>technical alert goes to {@code technical.recipients}; none is sent when it is empty</li>
 * </ul>
 */
@Slf4j
@Component
public class NotificationTemplateResolver {

	public Optional<EmailSendRequest> bounce(final NotificationSettings settings, final String jobName,
			final String code, final String sender, final String attachmentPath) {
		final Optional<BounceTemplate> found = findTemplate(settings, code);
		if (found.isEmpty()) {
			log.warn("[{}] no bounce template for code '{}', no bounce sent", jobName, code);
			return Optional.empty();
		}
		final BounceTemplate template = found.get();
		if (!template.isActive()) {
			log.info("[{}] bounce template '{}' is not active, no bounce sent", jobName, code);
			return Optional.empty();
		}
		final boolean forced = notBlank(template.getForceSendTo());
		String recipients = forced ? template.getForceSendTo() : sender;
		if (!notBlank(recipients)) {
			recipients = settings.getBusinessRecipients();
		}
		if (!notBlank(recipients)) {
			log.warn("[{}] bounce '{}' has no recipient (unknown sender, no business recipients)", jobName, code);
			return Optional.empty();
		}
		final String subject = forced
				? template.getSubject() + " [Original sender : " + (sender == null ? "unknown" : sender) + " ]"
				: template.getSubject();
		final Map<String, Object> data = new LinkedHashMap<>();
		data.put("emails", settings.getContactEmails());
		return Optional.of(EmailSendRequest.builder()
				.language(settings.getLanguage())
				.group(group(settings, jobName))
				.profile(template.getProfile())
				.subject(subject)
				.recipients(recipients)
				.ccRecipients(firstNotBlank(template.getForceCcTo(), settings.getCcRecipients()))
				.data(data)
				.files(attachmentPath)
				.build());
	}

	public Optional<EmailSendRequest> technicalAlert(final NotificationSettings settings, final String jobName,
			final String item, final String error) {
		final TechnicalAlert alert = settings.getTechnical();
		if (!alert.isEnabled() || !notBlank(alert.getRecipients())) {
			return Optional.empty();
		}
		final Map<String, Object> data = new LinkedHashMap<>();
		data.put("module", "Mail Fetcher");
		data.put("job", jobName);
		data.put("item", item);
		data.put("errors", error);
		return Optional.of(EmailSendRequest.builder()
				.language(settings.getLanguage())
				.group(group(settings, jobName))
				.profile(alert.getProfile())
				.subject(firstNotBlank(alert.getSubject(), "[" + jobName + "] Exception at Mail Fetcher"))
				.recipients(alert.getRecipients())
				.ccRecipients(firstNotBlank(alert.getCcRecipients(), settings.getCcRecipients()))
				.data(data)
				.build());
	}

	private static Optional<BounceTemplate> findTemplate(final NotificationSettings settings, final String code) {
		if (code == null) {
			return Optional.empty();
		}
		final BounceTemplate exact = settings.getBounces().get(code);
		if (exact != null) {
			return Optional.of(exact);
		}
		return settings.getBounces().entrySet().stream()
				.filter(entry -> entry.getKey().equalsIgnoreCase(code))
				.map(Map.Entry::getValue)
				.findFirst();
	}

	private static String group(final NotificationSettings settings, final String jobName) {
		return firstNotBlank(settings.getGroup(), jobName);
	}

	private static String firstNotBlank(final String first, final String second) {
		return notBlank(first) ? first : (notBlank(second) ? second : null);
	}

	private static boolean notBlank(final String value) {
		return value != null && !value.isBlank();
	}
}
