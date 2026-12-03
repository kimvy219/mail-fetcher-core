package com.sgh.mailfetcher.notification;

import java.util.Map;

import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.Builder;
import lombok.Getter;
import lombok.ToString;

/**
 * Body of {@code POST /api/email/send} of generic-email-sender (same fields as its {@code EmailDto}).
 * {@code profile} selects the mail template there, {@code data} fills it.
 */
@Getter
@Builder
@ToString
@JsonInclude(JsonInclude.Include.NON_NULL)
public class EmailSendRequest {

	private final String language;
	private final String group;
	private final String tag;
	private final String subject;
	private final String profile;
	/** comma separated */
	private final String recipients;
	private final String ccRecipients;
	private final String bccRecipients;
	private final Map<String, Object> data;
	/** path of a file to attach, as seen by the email sender */
	private final String files;
}
