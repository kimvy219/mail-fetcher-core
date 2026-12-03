package com.sgh.mailfetcher.source.imap;

import com.sgh.mailfetcher.config.SourceSettings;
import com.sgh.mailfetcher.source.AbstractMailSource;
import com.sgh.mailfetcher.source.MailFolder;

import jakarta.mail.Folder;
import jakarta.mail.MessagingException;
import jakarta.mail.Session;

public class ImapMailSource extends AbstractMailSource {

	public ImapMailSource(final String jobName, final SourceSettings settings, final Session session) {
		super(jobName, settings, session);
	}

	@Override
	protected MailFolder wrapFolder(final Folder folder) throws MessagingException {
		return new ImapMailFolder(folder);
	}
}
