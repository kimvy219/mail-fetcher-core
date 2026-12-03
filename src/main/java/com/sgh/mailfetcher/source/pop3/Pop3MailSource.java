package com.sgh.mailfetcher.source.pop3;

import com.sgh.mailfetcher.config.SourceSettings;
import com.sgh.mailfetcher.source.AbstractMailSource;
import com.sgh.mailfetcher.source.MailFolder;

import jakarta.mail.Folder;
import jakarta.mail.MessagingException;
import jakarta.mail.Session;

public class Pop3MailSource extends AbstractMailSource {

	public Pop3MailSource(final String jobName, final SourceSettings settings, final Session session) {
		super(jobName, settings, session);
	}

	@Override
	protected MailFolder wrapFolder(final Folder folder) throws MessagingException {
		return new Pop3MailFolder(folder);
	}
}
