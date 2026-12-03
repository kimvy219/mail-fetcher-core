package com.sgh.mailfetcher.source;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.sgh.mailfetcher.config.SourceSettings;

/**
 * Factory selecting the {@link MailSourceProvider} of a protocol.
 */
@Component
public class MailSourceFactory {

	private final Map<MailProtocol, MailSourceProvider> providers = new EnumMap<>(MailProtocol.class);

	public MailSourceFactory(final List<MailSourceProvider> providers) {
		for (final MailSourceProvider provider : providers) {
			final MailSourceProvider previous = this.providers.put(provider.protocol(), provider);
			if (previous != null) {
				throw new IllegalStateException("two mail source providers for protocol " + provider.protocol());
			}
		}
	}

	public boolean supports(final MailProtocol protocol) {
		return providers.containsKey(protocol);
	}

	public MailSource create(final String jobName, final SourceSettings settings) {
		final MailSourceProvider provider = providers.get(settings.getProtocol());
		if (provider == null) {
			throw new IllegalArgumentException("no mail source provider for protocol " + settings.getProtocol());
		}
		return provider.create(jobName, settings);
	}
}
