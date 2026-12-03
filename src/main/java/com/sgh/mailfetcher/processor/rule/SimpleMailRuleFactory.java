package com.sgh.mailfetcher.processor.rule;

import java.util.function.Function;

import com.sgh.mailfetcher.config.ProcessorDefinition.RuleDefinition;

/** {@link MailRuleFactory} backed by a constructor reference. */
public class SimpleMailRuleFactory implements MailRuleFactory {

	private final String type;
	private final Function<RuleDefinition, MailRule> constructor;

	public SimpleMailRuleFactory(final String type, final Function<RuleDefinition, MailRule> constructor) {
		this.type = type;
		this.constructor = constructor;
	}

	@Override
	public String type() {
		return type;
	}

	@Override
	public MailRule create(final RuleDefinition definition) {
		return constructor.apply(definition);
	}
}
