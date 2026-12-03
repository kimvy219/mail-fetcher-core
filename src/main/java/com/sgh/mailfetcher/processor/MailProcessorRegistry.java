package com.sgh.mailfetcher.processor;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

import org.springframework.stereotype.Component;

/** Registry of all {@link MailProcessor} beans by {@link MailProcessor#type()}. */
@Component
public class MailProcessorRegistry {

	private final Map<String, MailProcessor<?>> processors = new TreeMap<>();

	public MailProcessorRegistry(final List<MailProcessor<?>> processors) {
		for (final MailProcessor<?> processor : processors) {
			final MailProcessor<?> previous = this.processors.put(processor.type(), processor);
			if (previous != null) {
				throw new IllegalStateException(String.format("processor type '%s' is used by %s and %s",
						processor.type(), previous.getClass().getName(), processor.getClass().getName()));
			}
		}
	}

	public Optional<MailProcessor<?>> find(final String type) {
		return Optional.ofNullable(processors.get(type));
	}

	public Set<String> types() {
		return processors.keySet();
	}
}
