package com.sgh.mailfetcher.source;

import java.util.Properties;

import org.springframework.stereotype.Component;

import com.sgh.mailfetcher.config.SourceSettings;

import jakarta.mail.Session;

/**
 * Builds one Jakarta Mail {@link Session} per connection. Never use {@code Session.getDefaultInstance}: it is a
 * JVM-wide singleton, so every job would share the properties of the first one.
 */
@Component
public class MailSessionFactory {

	private static final String FETCH_SIZE = String.valueOf(1024 * 1024);

	public Session create(final SourceSettings settings) {
		final String protocol = settings.getProtocol().storeProtocol(settings.isSsl());
		final String prefix = "mail." + protocol + ".";
		final Properties properties = new Properties();
		properties.setProperty("mail.store.protocol", protocol);
		properties.setProperty(prefix + "host", settings.getHost());
		properties.setProperty(prefix + "port", String.valueOf(port(settings)));
		properties.setProperty(prefix + "connectiontimeout", String.valueOf(settings.getConnectionTimeoutMs()));
		properties.setProperty(prefix + "timeout", String.valueOf(settings.getReadTimeoutMs()));
		properties.setProperty(prefix + "writetimeout", String.valueOf(settings.getReadTimeoutMs()));
		if (settings.isSsl()) {
			properties.setProperty(prefix + "ssl.checkserveridentity", "true");
			if (settings.getSslTrust() != null && !settings.getSslTrust().isBlank()) {
				properties.setProperty(prefix + "ssl.trust", settings.getSslTrust());
				if ("*".equals(settings.getSslTrust().trim())) {
					properties.setProperty(prefix + "ssl.checkserveridentity", "false");
				}
			}
		}
		if (settings.getProtocol() == MailProtocol.IMAP) {
			// bigger fetch blocks: attachments are read in 16 KB chunks by default, which is slow for large PDFs
			properties.setProperty(prefix + "fetchsize", FETCH_SIZE);
		}
		properties.putAll(settings.getProperties());

		final Session session = Session.getInstance(properties);
		session.setDebug(settings.isDebug());
		return session;
	}

	public static int port(final SourceSettings settings) {
		return settings.getPort() > 0 ? settings.getPort() : settings.getProtocol().defaultPort(settings.isSsl());
	}
}
