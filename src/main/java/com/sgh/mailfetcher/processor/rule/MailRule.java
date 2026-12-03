package com.sgh.mailfetcher.processor.rule;

import java.util.Optional;

import com.sgh.mailfetcher.mail.InboundMail;

/** A business check on a mail (one link of a {@link RuleChain}). Rules only read the mail. */
public interface MailRule {

	/** {@code empty} when the mail passes, otherwise the reason to reject it */
	Optional<RuleViolation> check(InboundMail mail);
}
