package com.sgh.mailfetcher.processor.rule;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.stereotype.Component;

import com.sgh.mailfetcher.config.ProcessorDefinition.RuleDefinition;

/** Registry of {@link MailRuleFactory} beans; builds the rule chain of a job. */
@Component
public class MailRuleRegistry {

	private final Map<String, MailRuleFactory> factories = new TreeMap<>();

	public MailRuleRegistry(final List<MailRuleFactory> factories) {
		for (final MailRuleFactory factory : factories) {
			if (this.factories.put(factory.type(), factory) != null) {
				throw new IllegalStateException("rule type '" + factory.type() + "' is registered twice");
			}
		}
	}

	/** throws {@link IllegalArgumentException} for unknown types or invalid parameters */
	public RuleChain buildChain(final List<RuleDefinition> definitions) {
		final List<MailRule> rules = new ArrayList<>();
		for (final RuleDefinition definition : definitions) {
			final MailRuleFactory factory = factories.get(definition.getType());
			if (factory == null) {
				throw new IllegalArgumentException(String.format("unknown rule type '%s', known: %s",
						definition.getType(), factories.keySet()));
			}
			rules.add(factory.create(definition));
		}
		return RuleChain.of(rules);
	}
}
