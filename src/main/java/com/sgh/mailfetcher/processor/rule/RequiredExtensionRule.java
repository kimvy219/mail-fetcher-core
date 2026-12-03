package com.sgh.mailfetcher.processor.rule;

import java.util.Optional;
import java.util.Set;

import com.sgh.mailfetcher.config.ProcessorDefinition.RuleDefinition;
import com.sgh.mailfetcher.mail.InboundMail;

/**
 * {@code required-extension}: at least one attachment must have one of the extensions.
 * <p>
 * params: {@code extension} comma separated, e.g. {@code pdf} or {@code csv,xlsx}
 */
public class RequiredExtensionRule implements MailRule {

	public static final String TYPE = "required-extension";

	private final String code;
	private final Set<String> extensions;

	public RequiredExtensionRule(final RuleDefinition definition) {
		this.code = definition.getRejectCode();
		this.extensions = RuleParams.requiredExtensions(definition, "extension");
	}

	@Override
	public Optional<RuleViolation> check(final InboundMail mail) {
		final boolean found = mail.getAttachments().stream()
				.anyMatch(attachment -> extensions.contains(attachment.getExtension()));
		return found ? Optional.empty()
				: Optional.of(RuleViolation.of(TYPE, code, "mail contains no attachment of type " + extensions));
	}
}
