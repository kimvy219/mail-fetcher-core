package com.sgh.mailfetcher.processor.rule;

import com.sgh.mailfetcher.config.ProcessorDefinition.RuleDefinition;

/**
 * Creates a configured {@link MailRule} from its definition. Register a new rule type by declaring a bean of
 * this interface (see {@link BuiltinRules}).
 */
public interface MailRuleFactory {

	/** value of {@code rules[].type} */
	String type();

	/** throws {@link IllegalArgumentException} when the parameters are invalid */
	MailRule create(RuleDefinition definition);
}
