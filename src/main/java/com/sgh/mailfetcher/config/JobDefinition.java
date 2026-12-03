package com.sgh.mailfetcher.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * One mail job: which mailbox to read SourceSettings, how to process each mail
 * ProcessorDefinition and what to do afterwards (archive, notification, cleanup).
 */
@Getter
@Setter
@ToString
public class JobDefinition {

	/** unique job name; also used as Quartz job key, checkpoint key and workspace folder name */
	@NotBlank
	@Pattern(regexp = "[A-Za-z0-9._-]{1,100}", message = "only letters, digits, '.', '_' and '-' (max 100)")
	private String name;

	private boolean enabled = true;

	@NotBlank
	private String cron;

	private String zone;

	@Valid
	@NotNull
	private SourceSettings source;

	@Valid
	@NotNull
	private ProcessorDefinition processor;

	@Valid
	@NotNull
	private ArchiveSettings archive = new ArchiveSettings();

	@Valid
	@NotNull
	private CleanupSettings cleanup = new CleanupSettings();

	@Valid
	@NotNull
	private NotificationSettings notification = new NotificationSettings();
}
