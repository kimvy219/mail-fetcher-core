package com.sgh.mailfetcher.tracking;

import org.springframework.stereotype.Component;

import com.sgh.mailfetcher.event.MailProcessedEvent;

import lombok.extern.slf4j.Slf4j;

/** Default tracker: one structured log line per mail (logger {@code com.sgh.mailfetcher.tracking}). */
@Slf4j
@Component
public class LoggingMailTracker implements MailTracker {

	@Override
	public void track(final MailProcessedEvent event) {
		if (log.isDebugEnabled()) {
			log.debug("tracking job={} emailName={} uid={} folder={} from={} subject={} outcome={} code={} outputs={}",
					event.getJob().getName(), event.getEmailName(), event.getMail().getUid(),
					event.getMail().getFolder(), event.getMail().getFrom().orElse("-"), event.getMail().getSubject(),
					event.getResult().getOutcome(), event.getResult().getCode(), event.getResult().getOutputs().size());
		}
	}
}
