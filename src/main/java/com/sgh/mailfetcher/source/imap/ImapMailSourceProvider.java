package com.sgh.mailfetcher.source.imap;

import org.springframework.stereotype.Component;

import com.sgh.mailfetcher.config.SourceSettings;
import com.sgh.mailfetcher.source.MailProtocol;
import com.sgh.mailfetcher.source.MailSessionFactory;
import com.sgh.mailfetcher.source.MailSource;
import com.sgh.mailfetcher.source.MailSourceProvider;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class ImapMailSourceProvider implements MailSourceProvider {

	private final MailSessionFactory sessionFactory;

	@Override
	public MailProtocol protocol() {
		return MailProtocol.IMAP;
	}

	@Override
	public MailSource create(final String jobName, final SourceSettings settings) {
		return new ImapMailSource(jobName, settings, sessionFactory.create(settings));
	}
}
