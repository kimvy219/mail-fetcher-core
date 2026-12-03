package com.sgh.mailfetcher.engine;

import java.time.Clock;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.sgh.mailfetcher.checkpoint.CheckpointStore;
import com.sgh.mailfetcher.checkpoint.MailCheckpoint;
import com.sgh.mailfetcher.source.MailFolder;
import com.sgh.mailfetcher.source.MailSource;
import com.sgh.mailfetcher.source.MailSourceFactory;
import com.sgh.mailfetcher.source.MailWindow;

import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class MailFetchJobRunner {

	private final JobCatalog catalog;
	private final MailSourceFactory sources;
	private final CheckpointStore checkpoints;
	private final MailHandlingService mailHandling;
	private final Clock clock;

	public RunSummary run(final String jobName, final RunControl control) {
		final MailJob job = catalog.require(jobName);
		final RunSummary summary = new RunSummary(jobName);
		log.info("[{}] run started", jobName);
		try (MailSource source = sources.create(jobName, job.getSource())) {
			source.connect();
			for (final String folderName : job.getSource().getFolders()) {
				if (shouldStop(job, control, summary)) {
					break;
				}
				try {
					processFolder(job, source, folderName, control, summary);
				} catch (ConnectionLostException e) {
					summary.abort(e.getMessage());
					log.error("[{}] {}", jobName, e.getMessage(), e);
					break;
				} catch (MessagingException | RuntimeException e) {
					summary.folderFailed();
					log.error("[{}] reading folder {} failed", jobName, folderName, e);
					if (!source.isConnected()) {
						summary.abort("connection closed");
						break;
					}
				}
			}
		} catch (MessagingException e) {
			summary.abort("cannot connect: " + e.getMessage());
			log.error("[{}] cannot connect to {}", jobName, job.getSource().getHost(), e);
		}
		log.info("{}", summary);
		return summary;
	}

	private void processFolder(final MailJob job, final MailSource source, final String folderName,
			final RunControl control, final RunSummary summary) throws MessagingException {
		try (MailFolder folder = source.openFolder(folderName)) {
			MailCheckpoint checkpoint = startingPoint(job, folder);
			while (true) {
				final MailWindow window = folder.nextWindow(checkpoint.getLastUid(), job.getSource().getBatchSize());
				for (final Message message : window.getMessages()) {
					if (shouldStop(job, control, summary)) {
						return;
					}
					// read before processing: archiving moves the mail away
					final long uid = folder.uidOf(message);
					mailHandling.handle(job, folder, message, uid, summary);
					checkpoint = save(checkpoint.advanceTo(uid, clock.instant()));
				}
				if (window.getScanEndUid() > checkpoint.getLastUid()) {
					// mails between the last processed one and the end of the window no longer exist
					checkpoint = save(checkpoint.advanceTo(window.getScanEndUid(), clock.instant()));
				}
				if (!window.isHasMore()) {
					return;
				}
			}
		}
	}

	private MailCheckpoint startingPoint(final MailJob job, final MailFolder folder) throws MessagingException {
		final long uidValidity = folder.getUidValidity();
		final Optional<MailCheckpoint> stored = checkpoints.find(job.getName(), folder.getName());
		if (stored.isEmpty()) {
			log.info("[{}] no checkpoint for folder {}, reading it from the start", job.getName(), folder.getName());
			return MailCheckpoint.initial(job.getName(), folder.getName(), uidValidity, clock.instant());
		}
		if (stored.get().getUidValidity() != uidValidity) {
			log.warn("[{}] UIDVALIDITY of {} changed from {} to {}: the server renumbered the folder, reading it from "
					+ "the start", job.getName(), folder.getName(), stored.get().getUidValidity(), uidValidity);
			return MailCheckpoint.initial(job.getName(), folder.getName(), uidValidity, clock.instant());
		}
		log.debug("[{}] folder {} continues after uid {}", job.getName(), folder.getName(), stored.get().getLastUid());
		return stored.get();
	}

	private MailCheckpoint save(final MailCheckpoint checkpoint) {
		checkpoints.save(checkpoint);
		return checkpoint;
	}

	private static boolean shouldStop(final MailJob job, final RunControl control, final RunSummary summary) {
		if (control.isStopRequested()) {
			summary.stopped();
			return true;
		}
		if (summary.limitReached(job.getSource().getMaxMailsPerRun())) {
			log.info("[{}] limit of {} mails per run reached", job.getName(), job.getSource().getMaxMailsPerRun());
			return true;
		}
		return false;
	}
}
