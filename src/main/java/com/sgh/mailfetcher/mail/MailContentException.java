package com.sgh.mailfetcher.mail;

/** The content of a mail cannot be read (broken MIME structure, I/O error while streaming from the server). */
public class MailContentException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public MailContentException(final String message, final Throwable cause) {
		super(message, cause);
	}
}
