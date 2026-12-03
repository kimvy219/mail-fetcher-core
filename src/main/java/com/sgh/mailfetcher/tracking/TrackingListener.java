package com.sgh.mailfetcher.tracking;

import java.util.List;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import com.sgh.mailfetcher.event.MailProcessedEvent;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/** Fans {@link MailProcessedEvent} out to every {@link MailTracker}; one failing tracker does not stop others. */
@Slf4j
@Component
@RequiredArgsConstructor
public class TrackingListener {

	private final List<MailTracker> trackers;

	@EventListener
	public void onMailProcessed(final MailProcessedEvent event) {
		for (final MailTracker tracker : trackers) {
			try {
				tracker.track(event);
			} catch (RuntimeException e) {
				log.error("tracker {} failed for mail {}", tracker.getClass().getSimpleName(), event.getEmailName(), e);
			}
		}
	}
}
