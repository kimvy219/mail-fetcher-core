package com.sgh.mailfetcher.processor.attachment;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Handlers of one job by attachment extension. */
public final class AttachmentHandlerResolver {

	private final Map<String, AttachmentHandler> byExtension;

	AttachmentHandlerResolver(final Map<String, AttachmentHandler> byExtension) {
		this.byExtension = Map.copyOf(byExtension);
	}

	public static AttachmentHandlerResolver none() {
		return new AttachmentHandlerResolver(Map.of());
	}

	public Optional<AttachmentHandler> forExtension(final String extension) {
		return Optional.ofNullable(byExtension.get(extension));
	}

	public Set<String> extensions() {
		return byExtension.keySet();
	}
}
