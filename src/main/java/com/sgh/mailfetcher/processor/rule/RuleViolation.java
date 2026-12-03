package com.sgh.mailfetcher.processor.rule;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.ToString;

/** Why a rule rejected a mail. */
@Getter
@ToString
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public final class RuleViolation {

	private final String ruleType;
	/** reject code configured on the rule; selects the bounce template */
	private final String code;
	private final String message;

	public static RuleViolation of(final String ruleType, final String code, final String message) {
		return new RuleViolation(ruleType, code, message);
	}
}
