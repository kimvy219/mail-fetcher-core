package com.sgh.mailfetcher.config;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * Server side archive: after processing, a mail is moved to
 * {@code <source folder>/<outcome folder>/<yyyyMMdd>} (IMAP only). Skipped mails stay where they are.
 */
@Getter
@Setter
@ToString
public class ArchiveSettings {

	private boolean enabled = true;

	@NotBlank
	private String succeedFolder = "SUCCEED";

	@NotBlank
	private String businessFolder = "FAIL_BUSINESS";

	@NotBlank
	private String technicalFolder = "FAIL_TECHNICAL";
}
