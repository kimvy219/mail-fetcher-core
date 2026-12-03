package com.sgh.mailfetcher.notification;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.ToString;

/** A notification to deliver: kind, target endpoint and request. */
@Getter
@ToString
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public final class NotificationMessage {

	public enum Kind {
		BOUNCE, TECHNICAL_ALERT
	}

	private final Kind kind;
	private final String endpoint;
	private final EmailSendRequest request;

	public static NotificationMessage of(final Kind kind, final String endpoint, final EmailSendRequest request) {
		return new NotificationMessage(kind, endpoint, request);
	}
}
