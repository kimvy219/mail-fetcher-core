package com.sgh.mailfetcher.engine;

/**
 * The mailbox connection broke while handling a mail. The run stops without moving the checkpoint, so the mail is
 * read again by the next run.
 */
public class ConnectionLostException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public ConnectionLostException(final String message, final Throwable cause) {
		super(message, cause);
	}
}
