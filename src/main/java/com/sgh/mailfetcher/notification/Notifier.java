package com.sgh.mailfetcher.notification;

/**
 * Delivers notifications (Strategy). The default implementation calls generic-email-sender over REST; another
 * channel (SMTP, Teams...) can replace it by declaring a {@code @Primary} bean.
 */
public interface Notifier {

	/** @throws NotificationException when the message could not be delivered */
	void send(NotificationMessage message);
}
