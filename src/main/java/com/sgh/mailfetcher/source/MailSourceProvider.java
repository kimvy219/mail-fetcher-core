package com.sgh.mailfetcher.source;

import com.sgh.mailfetcher.config.SourceSettings;

/**
 * Creates {@link MailSource}s for one protocol. Register a new protocol (e.g. Microsoft Graph) by adding an enum
 * constant to {@link MailProtocol} and a provider bean.
 */
public interface MailSourceProvider {

	MailProtocol protocol();

	MailSource create(String jobName, SourceSettings settings);
}
