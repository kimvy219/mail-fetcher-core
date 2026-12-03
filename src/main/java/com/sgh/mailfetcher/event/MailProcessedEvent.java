package com.sgh.mailfetcher.event;

import java.time.ZonedDateTime;

import com.sgh.mailfetcher.engine.MailJob;
import com.sgh.mailfetcher.mail.InboundMail;
import com.sgh.mailfetcher.processor.ProcessingResult;

import lombok.Getter;

/**
 * Published (synchronously) after a mail was processed and before it is archived, so listeners can still read the
 * mail, e.g. to attach it to a bounce. Listeners must not throw and must not change the mail on the server.
 * <p>
 * Observer extension point: notification, tracking and metrics listen to this event.
 */
@Getter
public class MailProcessedEvent {

	private final MailJob job;
	private final InboundMail mail;
	private final String emailName;
	private final ZonedDateTime processedAt;
	private final ProcessingResult result;

	public MailProcessedEvent(final MailJob job, final InboundMail mail, final String emailName,
			final ZonedDateTime processedAt, final ProcessingResult result) {
		this.job = job;
		this.mail = mail;
		this.emailName = emailName;
		this.processedAt = processedAt;
		this.result = result;
	}
}
