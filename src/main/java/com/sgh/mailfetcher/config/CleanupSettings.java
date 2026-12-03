package com.sgh.mailfetcher.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * Deletes {@code <source folder>/<succeed folder>/<yyyyMMdd>} archive folders older than the retention.
 * Only the succeed archive is cleaned; failed mails are kept for investigation.
 */
@Getter
@Setter
@ToString
public class CleanupSettings {

	private boolean enabled;

	@NotBlank
	private String cron = "0 0 2 * * ?";

	@Min(1)
	private int retentionDays = 90;

	/** only log what would be deleted; on by default so enabling cleanup never deletes on first deploy */
	private boolean dryRun = true;

	/** oldest folders first; 0 = no limit */
	@Min(0)
	private int maxFoldersPerRun;
}
