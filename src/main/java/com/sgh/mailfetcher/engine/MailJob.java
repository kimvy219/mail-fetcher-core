package com.sgh.mailfetcher.engine;

import java.nio.file.Path;
import java.time.ZoneId;

import com.sgh.mailfetcher.config.ArchiveSettings;
import com.sgh.mailfetcher.config.CleanupSettings;
import com.sgh.mailfetcher.config.JobDefinition;
import com.sgh.mailfetcher.config.NotificationSettings;
import com.sgh.mailfetcher.config.SourceSettings;
import com.sgh.mailfetcher.processor.MailContext;
import com.sgh.mailfetcher.processor.ProcessingResult;
import com.sgh.mailfetcher.processor.attachment.AttachmentHandlerResolver;
import com.sgh.mailfetcher.processor.rule.RuleChain;

import lombok.Getter;

/**
 * A validated, ready to run job: its definition plus the resolved processor, settings, rules and handlers.
 * Built once at startup by {@link JobCatalog}.
 */
@Getter
public class MailJob {

	private final JobDefinition definition;
	private final ZoneId zone;
	private final Path workspace;
	private final RuleChain rules;
	private final AttachmentHandlerResolver handlers;
	private final BoundProcessor<?> processor;

	MailJob(final JobDefinition definition, final ZoneId zone, final Path workspace, final RuleChain rules,
			final AttachmentHandlerResolver handlers, final BoundProcessor<?> processor) {
		this.definition = definition;
		this.zone = zone;
		this.workspace = workspace;
		this.rules = rules;
		this.handlers = handlers;
		this.processor = processor;
	}

	public String getName() {
		return definition.getName();
	}

	public boolean isEnabled() {
		return definition.isEnabled();
	}

	public String getProcessorType() {
		return processor.type();
	}

	public SourceSettings getSource() {
		return definition.getSource();
	}

	public ArchiveSettings getArchive() {
		return definition.getArchive();
	}

	public CleanupSettings getCleanup() {
		return definition.getCleanup();
	}

	public NotificationSettings getNotification() {
		return definition.getNotification();
	}

	ProcessingResult process(final MailContext context) throws Exception {
		return processor.process(context);
	}
}
