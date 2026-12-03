package com.sgh.mailfetcher.source.pop3;

import java.util.Arrays;

import com.sgh.mailfetcher.source.MailFolder;
import com.sgh.mailfetcher.source.MailWindow;

import jakarta.mail.Folder;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import lombok.extern.slf4j.Slf4j;

/**
 * POP3 INBOX, addressed by message number. The folder is opened read-only and mails are never deleted, so
 * numbers stay stable as long as no other client deletes mails. POP3 has no folders, so there is no archive.
 */
@Slf4j
public class Pop3MailFolder implements MailFolder {

	private final Folder folder;

	public Pop3MailFolder(final Folder folder) throws MessagingException {
		this.folder = folder;
		folder.open(Folder.READ_ONLY);
	}

	@Override
	public String getName() {
		return folder.getFullName();
	}

	@Override
	public long getUidValidity() {
		return 0;
	}

	@Override
	public MailWindow nextWindow(final long afterUid, final int maxMessages) throws MessagingException {
		final int total = folder.getMessageCount();
		if (afterUid >= total) {
			return MailWindow.empty(afterUid);
		}
		final int start = (int) afterUid + 1;
		final int end = (int) Math.min(total, afterUid + maxMessages);
		final Message[] messages = folder.getMessages(start, end);
		return MailWindow.of(Arrays.asList(messages), end, end < total);
	}

	@Override
	public long uidOf(final Message message) {
		return message.getMessageNumber();
	}

	@Override
	public boolean isOpen() {
		return folder.isOpen();
	}

	@Override
	public boolean supportsArchive() {
		return false;
	}

	@Override
	public Folder getRawFolder() {
		return folder;
	}

	@Override
	public void close() {
		try {
			if (folder.isOpen()) {
				folder.close(false);
			}
		} catch (MessagingException | IllegalStateException e) {
			log.warn("{}: cannot close folder: {}", getName(), e.getMessage());
		}
	}
}
