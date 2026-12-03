package com.sgh.mailfetcher.processor;

import java.nio.file.Path;
import java.time.ZonedDateTime;

import com.sgh.mailfetcher.mail.InboundMail;
import com.sgh.mailfetcher.processor.attachment.AttachmentHandlerResolver;
import com.sgh.mailfetcher.processor.rule.RuleChain;

import lombok.Builder;
import lombok.Getter;
import lombok.NonNull;

/** Everything a processor needs for one mail; built by the core for each mail. */
@Getter
@Builder
public class MailContext {

	@NonNull
	private final String jobName;

	@NonNull
	private final InboundMail mail;

	/** unique SGH name of this mail ({@code yyyyMMdd_HHmmssSSS}), used for output folders and files */
	@NonNull
	private final String emailName;

	/** processing time in the job's zone */
	@NonNull
	private final ZonedDateTime processedAt;

	/** private working directory of the job ({@code <workspace>/<job>}) */
	@NonNull
	private final Path jobWorkspace;

	@NonNull
	private final RuleChain rules;

	@NonNull
	private final AttachmentHandlerResolver handlers;
}
