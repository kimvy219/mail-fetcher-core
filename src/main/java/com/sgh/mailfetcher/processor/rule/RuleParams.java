package com.sgh.mailfetcher.processor.rule;

import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import com.sgh.mailfetcher.config.ProcessorDefinition.RuleDefinition;

/** Reads rule parameters with clear errors for misconfiguration. */
public final class RuleParams {

	private RuleParams() {
	}

	public static String required(final RuleDefinition definition, final String name) {
		final String value = definition.getParams().get(name);
		if (value == null || value.isBlank()) {
			throw new IllegalArgumentException(
					String.format("rule '%s' needs parameter params.%s", definition.getType(), name));
		}
		return value.trim();
	}

	/** comma separated list, lower case, without dots; empty when the parameter is missing */
	public static Set<String> extensions(final RuleDefinition definition, final String name) {
		final String value = definition.getParams().get(name);
		if (value == null || value.isBlank()) {
			return Set.of();
		}
		return Arrays.stream(value.split(","))
				.map(String::trim)
				.map(ext -> ext.startsWith(".") ? ext.substring(1) : ext)
				.map(ext -> ext.toLowerCase(Locale.ROOT))
				.filter(ext -> !ext.isEmpty())
				.collect(Collectors.toUnmodifiableSet());
	}

	public static Set<String> requiredExtensions(final RuleDefinition definition, final String name) {
		required(definition, name);
		return extensions(definition, name);
	}
}
