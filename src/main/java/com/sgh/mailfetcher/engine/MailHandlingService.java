package com.sgh.mailfetcher.engine;

import java.time.Clock;
import java.time.ZonedDateTime;
import java.util.Optional;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import com.sgh.mailfetcher.archive.ServerArchiveService;
import com.sgh.mailfetcher.event.MailProcessedEvent;
import com.sgh.mailfetcher.mail.InboundMail;
import com.sgh.mailfetcher.processor.MailContext;
import com.sgh.mailfetcher.processor.ProcessingResult;
import com.sgh.mailfetcher.source.MailFolder;
import com.sgh.mailfetcher.support.FileNameGenerator;

import jakarta.mail.Message;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Pipeline for one mail: process (processor + rules) -> publish {@link MailProcessedEvent} (notification,
 * tracking) -> archive on the server.
 * <p>
 * Errors of the mail itself never escape: they become a {@code FAILED} result. Only a lost connection is thrown
 * ({@link ConnectionLostException}), so the caller stops without moving the checkpoint past this mail.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MailHandlingService {

	private final ServerArchiveService archiveService;
	private final ApplicationEventPublisher events;
	private final FileNameGenerator fileNames;
	private final Clock clock;

	public ProcessingResult handle(final MailJob job, final MailFolder folder, final Message message, final long uid,
			final RunSummary summary) {
		final InboundMail mail = new InboundMail((MimeMessage) message, uid, folder.getName());
		final ZonedDateTime processedAt = ZonedDateTime.now(clock).withZoneSameInstant(job.getZone());
		final String emailName = fileNames.emailName(processedAt);

		final ProcessingResult result = process(job, folder, mail, emailName, processedAt);
		summary.count(result.getOutcome());
		log.info("[{}] {} {} -> {}{}", job.getName(), emailName, mail.describe(), result.getOutcome(),
				result.getCode() != null ? " (" + result.getCode() + ")" : "");

		publish(new MailProcessedEvent(job, mail, emailName, processedAt, result));
		archive(job, folder, mail, result, processedAt, summary);
		return result;
	}

	private ProcessingResult process(final MailJob job, final MailFolder folder, final InboundMail mail,
			final String emailName, final ZonedDateTime processedAt) {
		try {
			final MailContext context = MailContext.builder()
					.jobName(job.getName())
					.mail(mail)
					.emailName(emailName)
					.processedAt(processedAt)
					.jobWorkspace(job.getWorkspace())
					.rules(job.getRules())
					.handlers(job.getHandlers())
					.build();
			final ProcessingResult result = job.process(context);
			return result != null ? result : ProcessingResult.failed("processor returned no result", null);
		} catch (Exception e) {
			if (ConnectionChecks.isConnectionLost(e, folder)) {
				throw new ConnectionLostException("connection lost while processing mail uid=" + mail.getUid(), e);
			}
			log.error("[{}] processing mail {} failed", job.getName(), mail.describe(), e);
			final String message = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
			return ProcessingResult.failed(message, e);
		}
	}

	private void publish(final MailProcessedEvent event) {
		try {
			events.publishEvent(event);
		} catch (RuntimeException e) {
			// listeners are expected to handle their own errors; never let them break the pipeline
			log.error("[{}] listener failed for mail {}", event.getJob().getName(), event.getEmailName(), e);
		}
	}

	private void archive(final MailJob job, final MailFolder folder, final InboundMail mail,
			final ProcessingResult result, final ZonedDateTime processedAt, final RunSummary summary) {
		try {
			final Optional<String> target = archiveService.archive(job.getArchive(), folder, mail.getRawMessage(),
					result.getOutcome(), processedAt);
			target.ifPresent(name -> log.debug("[{}] mail uid={} moved to {}", job.getName(), mail.getUid(), name));
		} catch (Exception e) {
			if (ConnectionChecks.isConnectionLost(e, folder)) {
				throw new ConnectionLostException("connection lost while archiving mail uid=" + mail.getUid(), e);
			}
			// the mail stays in the source folder for manual handling; the checkpoint still moves on
			summary.archiveFailed();
			log.error("[{}] cannot archive mail {} ({}): it stays in {}", job.getName(), mail.describe(),
					result.getOutcome(), folder.getName(), e);
		}
	}
}
