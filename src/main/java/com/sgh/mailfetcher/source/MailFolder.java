package com.sgh.mailfetcher.source;

import jakarta.mail.Folder;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;

/**
 * An opened mailbox folder, hiding the protocol differences (IMAP UIDs vs POP3 message numbers).
 */
public interface MailFolder extends AutoCloseable {

	/** full folder name, e.g. {@code INBOX} */
	String getName();

	/**
	 * IMAP UIDVALIDITY; when it changes the stored checkpoint is no longer valid. 0 when the protocol has none.
	 */
	long getUidValidity() throws MessagingException;

	/**
	 * mails with an id greater than {@code afterUid}, at most {@code maxMessages}, ascending
	 */
	MailWindow nextWindow(long afterUid, int maxMessages) throws MessagingException;

	/** id stored in the checkpoint for this mail (IMAP UID, POP3 message number) */
	long uidOf(Message message) throws MessagingException;

	boolean isOpen();

	/** whether mails can be moved to archive folders on the server */
	boolean supportsArchive();

	/** the underlying folder, for server side operations such as archiving */
	Folder getRawFolder();

	/** closes without expunging; never throws */
	@Override
	void close();
}
