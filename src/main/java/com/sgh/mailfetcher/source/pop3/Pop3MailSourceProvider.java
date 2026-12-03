package com.sgh.mailfetcher.source.pop3;

import org.springframework.stereotype.Component;

import com.sgh.mailfetcher.config.SourceSettings;
import com.sgh.mailfetcher.source.MailProtocol;
import com.sgh.mailfetcher.source.MailSessionFactory;
import com.sgh.mailfetcher.source.MailSource;
import com.sgh.mailfetcher.source.MailSourceProvider;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class Pop3MailSourceProvider implements MailSourceProvider {

	private final MailSessionFactory sessionFactory;

	@Override
	public MailProtocol protocol() {
		return MailProtocol.POP3;
	}

	@Override
	public MailSource create(final String jobName, final SourceSettings settings) {
		return new Pop3MailSource(jobName, settings, sessionFactory.create(settings));
	}
}
