package com.sgh.mailfetcher.notification;

import java.util.Optional;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import com.sgh.mailfetcher.config.NotificationSettings;
import com.sgh.mailfetcher.engine.MailJob;
import com.sgh.mailfetcher.event.MailProcessedEvent;
import com.sgh.mailfetcher.processor.ProcessingResult;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Observer of {@link MailProcessedEvent}: bounce for rejected mails, technical alert for failed ones. A failed
 * notification is logged and never affects the processing of the mail.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationListener {

	private final NotificationTemplateResolver templates;
	private final EmlAttachmentWriter emlWriter;
	private final Notifier notifier;

	@EventListener
	public void onMailProcessed(final MailProcessedEvent event) {
		final MailJob job = event.getJob();
		final NotificationSettings settings = job.getNotification();
		if (!settings.isEnabled()) {
			return;
		}
		try {
			switch (event.getResult().getOutcome()) {
				case REJECTED -> bounce(event, settings);
				case FAILED -> alert(event, settings);
				default -> {
					// nothing to notify
				}
			}
		} catch (RuntimeException e) {
			log.error("[{}] notification for mail {} failed: {}", job.getName(), event.getEmailName(), e.getMessage(), e);
		}
	}

	private void bounce(final MailProcessedEvent event, final NotificationSettings settings) {
		final MailJob job = event.getJob();
		final String code = event.getResult().getCode();
		final String sender = event.getMail().getFrom().orElse(null);
		if (templates.bounce(settings, job.getName(), code, sender, null).isEmpty()) {
			// no template, inactive or no recipient: do not write the attachment either
			return;
		}
		final String attachment = emlWriter.write(job, event.getMail(), event.getEmailName()).orElse(null);
		templates.bounce(settings, job.getName(), code, sender, attachment)
				.ifPresent(request -> notifier.send(NotificationMessage.of(NotificationMessage.Kind.BOUNCE,
						settings.getUrl(), request)));
	}

	private void alert(final MailProcessedEvent event, final NotificationSettings settings) {
		final ProcessingResult result = event.getResult();
		final String error = Optional.ofNullable(result.getMessage()).orElse("unknown error");
		final String item = event.getEmailName() + " " + event.getMail().describe();
		templates.technicalAlert(settings, event.getJob().getName(), item, error)
				.ifPresent(request -> notifier.send(NotificationMessage.of(NotificationMessage.Kind.TECHNICAL_ALERT,
						settings.getUrl(), request)));
	}
}
