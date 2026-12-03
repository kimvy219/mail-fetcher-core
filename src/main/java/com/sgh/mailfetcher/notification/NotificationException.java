package com.sgh.mailfetcher.notification;

public class NotificationException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public NotificationException(final String message, final Throwable cause) {
		super(message, cause);
	}
}
