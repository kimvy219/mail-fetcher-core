package com.sgh.mailfetcher.processor.rule;

import java.util.List;
import java.util.Optional;

import com.sgh.mailfetcher.mail.InboundMail;

/**
 * Chain of Responsibility over the rules of a job: rules run in configuration order and the first violation
 * ends the chain.
 */
public final class RuleChain {

	private static final RuleChain EMPTY = new RuleChain(List.of());

	private final List<MailRule> rules;

	private RuleChain(final List<MailRule> rules) {
		this.rules = List.copyOf(rules);
	}

	public static RuleChain of(final List<MailRule> rules) {
		return rules.isEmpty() ? EMPTY : new RuleChain(rules);
	}

	public static RuleChain empty() {
		return EMPTY;
	}

	public Optional<RuleViolation> check(final InboundMail mail) {
		for (final MailRule rule : rules) {
			final Optional<RuleViolation> violation = rule.check(mail);
			if (violation.isPresent()) {
				return violation;
			}
		}
		return Optional.empty();
	}

	public int size() {
		return rules.size();
	}
}
