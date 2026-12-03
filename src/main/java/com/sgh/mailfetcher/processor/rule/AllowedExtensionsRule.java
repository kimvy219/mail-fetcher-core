package com.sgh.mailfetcher.processor.rule;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.sgh.mailfetcher.config.ProcessorDefinition.RuleDefinition;
import com.sgh.mailfetcher.mail.InboundMail;
import com.sgh.mailfetcher.mail.MailAttachment;

/**
 * {@code allowed-extensions}: every attachment must have an allowed or ignored extension.
 * <p>
 * params: {@code extensions} allowed list (required), {@code ignored} tolerated but not processed, e.g.
 * {@code png,jpg} for signature images
 */
public class AllowedExtensionsRule implements MailRule {

	public static final String TYPE = "allowed-extensions";

	private final String code;
	private final Set<String> allowed;
	private final Set<String> ignored;

	public AllowedExtensionsRule(final RuleDefinition definition) {
		this.code = definition.getRejectCode();
		this.allowed = RuleParams.requiredExtensions(definition, "extensions");
		this.ignored = RuleParams.extensions(definition, "ignored");
	}

	@Override
	public Optional<RuleViolation> check(final InboundMail mail) {
		final List<String> notAllowed = mail.getAttachments().stream()
				.filter(attachment -> !allowed.contains(attachment.getExtension())
						&& !ignored.contains(attachment.getExtension()))
				.map(MailAttachment::getFileName)
				.toList();
		return notAllowed.isEmpty() ? Optional.empty()
				: Optional.of(RuleViolation.of(TYPE, code, "attachments not allowed: " + notAllowed));
	}
}
