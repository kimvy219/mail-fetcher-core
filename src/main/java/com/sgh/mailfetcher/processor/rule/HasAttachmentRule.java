package com.sgh.mailfetcher.processor.rule;

import java.util.Optional;
import java.util.Set;

import com.sgh.mailfetcher.config.ProcessorDefinition.RuleDefinition;
import com.sgh.mailfetcher.mail.InboundMail;

/**
 * {@code has-attachment}: the mail must have at least one attachment.
 * <p>
 * params: {@code ignored} (optional) extensions that do not count, e.g. signature images {@code png,jpg}
 */
public class HasAttachmentRule implements MailRule {

	public static final String TYPE = "has-attachment";

	private final String code;
	private final Set<String> ignored;

	public HasAttachmentRule(final RuleDefinition definition) {
		this.code = definition.getRejectCode();
		this.ignored = RuleParams.extensions(definition, "ignored");
	}

	@Override
	public Optional<RuleViolation> check(final InboundMail mail) {
		final boolean hasAttachment = mail.getAttachments().stream()
				.anyMatch(attachment -> !ignored.contains(attachment.getExtension()));
		return hasAttachment ? Optional.empty()
				: Optional.of(RuleViolation.of(TYPE, code, "mail contains no attachment"));
	}
}
