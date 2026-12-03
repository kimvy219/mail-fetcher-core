package com.sgh.mailfetcher.processor.attachment;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.stereotype.Component;

/** Registry of {@link AttachmentHandler} beans; builds the extension mapping of a job. */
@Component
public class AttachmentHandlerRegistry {

	private final Map<String, AttachmentHandler> handlers = new TreeMap<>();

	public AttachmentHandlerRegistry(final List<AttachmentHandler> handlers) {
		for (final AttachmentHandler handler : handlers) {
			if (this.handlers.put(handler.type(), handler) != null) {
				throw new IllegalStateException("attachment handler type '" + handler.type() + "' is registered twice");
			}
		}
	}

	/**
	 * @param extensionToType {@code processor.handlers} of a job
	 * @throws IllegalArgumentException for unknown handler types
	 */
	public AttachmentHandlerResolver resolver(final Map<String, String> extensionToType) {
		final Map<String, AttachmentHandler> byExtension = new HashMap<>();
		extensionToType.forEach((extension, type) -> {
			final AttachmentHandler handler = handlers.get(type);
			if (handler == null) {
				throw new IllegalArgumentException(String.format("unknown attachment handler '%s' for '%s', known: %s",
						type, extension, handlers.keySet()));
			}
			byExtension.put(normalize(extension), handler);
		});
		return new AttachmentHandlerResolver(byExtension);
	}

	private static String normalize(final String extension) {
		final String trimmed = extension.trim().toLowerCase(Locale.ROOT);
		return trimmed.startsWith(".") ? trimmed.substring(1) : trimmed;
	}
}
