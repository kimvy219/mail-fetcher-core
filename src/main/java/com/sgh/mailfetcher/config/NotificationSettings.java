package com.sgh.mailfetcher.config;

import java.util.LinkedHashMap;
import java.util.Map;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * Notifications sent through the generic-email-sender REST API: a bounce for rejected mails (per reject code)
 * and a technical alert for mails that failed with an error.
 */
@Getter
@Setter
@ToString
public class NotificationSettings {

	private boolean enabled;

	/** generic-email-sender endpoint, e.g. {@code http://host:8096/api/email/send?origin=dpp} */
	private String url;

	/** {@code group} field of the email request; defaults to the job name */
	private String group;

	private String language = "en";

	/** template data {@code emails} of bounce mails (contact address shown to the sender) */
	private String contactEmails;

	/** recipients of a bounce when the sender address is unknown */
	private String businessRecipients;

	/** CC of every notification unless the template overrides it */
	private String ccRecipients;

	/** folder for the original mail attached to bounces; defaults to {@code <workspace>/<job>/notification} */
	private String attachmentDir;

	/**
	 * path prefix under which the email sender sees {@link #attachmentDir} (shared mount); the attached file is
	 * sent as {@code <mountPoint>/<file name>}. Empty = send the local path.
	 */
	private String mountPoint;

	@Valid
	@NotNull
	private TechnicalAlert technical = new TechnicalAlert();

	/** reject code (see rule {@code reject-code}) to bounce template */
	@Valid
	@NotNull
	private Map<String, BounceTemplate> bounces = new LinkedHashMap<>();

	@Getter
	@Setter
	@ToString
	public static class TechnicalAlert {
		private boolean enabled = true;
		private String profile = "DPP Exception";
		private String subject;
		/** no alert is sent when blank */
		private String recipients;
		private String ccRecipients;
	}

	@Getter
	@Setter
	@ToString
	public static class BounceTemplate {
		private boolean active = true;
		@NotBlank
		private String profile;
		@NotBlank
		private String subject;
		/** send to this address instead of the original sender (subject gets the original sender appended) */
		private String forceSendTo;
		private String forceCcTo;
	}
}
