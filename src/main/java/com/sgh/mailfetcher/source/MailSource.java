package com.sgh.mailfetcher.source;

import jakarta.mail.Folder;
import jakarta.mail.MessagingException;

/**
 * Connection to a mailbox (Strategy per protocol). Always use it in try-with-resources: {@link #close()} releases
 * the server connection.
 */
public interface MailSource extends AutoCloseable {

	void connect() throws MessagingException;

	boolean isConnected();

	MailFolder openFolder(String folderName) throws MessagingException;

	Folder getRawFolder(String folderName) throws MessagingException;

	@Override
	void close();
}
