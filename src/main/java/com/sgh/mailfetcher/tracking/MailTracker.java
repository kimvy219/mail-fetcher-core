package com.sgh.mailfetcher.tracking;

import com.sgh.mailfetcher.event.MailProcessedEvent;

/**
 * Records processed mails (database, Elasticsearch, metrics...). Every bean of this type receives every
 * {@link MailProcessedEvent}; implementations must not throw.
 */
public interface MailTracker {

	void track(MailProcessedEvent event);
}
