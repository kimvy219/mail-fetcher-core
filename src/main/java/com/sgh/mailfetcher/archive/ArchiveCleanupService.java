package com.sgh.mailfetcher.archive;

import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import org.eclipse.angus.mail.imap.IMAPStore;
import org.springframework.stereotype.Service;

import com.sgh.mailfetcher.config.CleanupSettings;
import com.sgh.mailfetcher.engine.JobCatalog;
import com.sgh.mailfetcher.engine.MailJob;
import com.sgh.mailfetcher.source.MailSource;
import com.sgh.mailfetcher.source.MailSourceFactory;

import jakarta.mail.Folder;
import jakarta.mail.MessagingException;
import jakarta.mail.Quota;
import jakarta.mail.Store;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Deletes {@code <source folder>/<succeed folder>/<yyyyMMdd>} archive folders older than the retention (ported
 * from DPP-2457). Failed mail archives are never touched. In dry-run mode it only logs what it would delete.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ArchiveCleanupService {

	private static final DateTimeFormatter ARCHIVE_DATE = DateTimeFormatter.ofPattern("uuuuMMdd")
			.withResolverStyle(ResolverStyle.STRICT);

	private final JobCatalog catalog;
	private final MailSourceFactory sources;
	private final ServerArchiveService archiveService;
	private final Clock clock;

	public void clean(final String jobName) {
		final MailJob job = catalog.require(jobName);
		final CleanupSettings settings = job.getCleanup();
		final LocalDate cutoff = LocalDate.now(clock.withZone(job.getZone())).minusDays(settings.getRetentionDays());
		log.info("[{}] archive cleanup started (retention {} days, deleting folders before {}, dryRun {}, max {})",
				jobName, settings.getRetentionDays(), cutoff, settings.isDryRun(),
				settings.getMaxFoldersPerRun() > 0 ? settings.getMaxFoldersPerRun() : "unlimited");
		try (MailSource source = sources.create(jobName, job.getSource())) {
			source.connect();
			for (final String folderName : job.getSource().getFolders()) {
				final Folder archiveRoot = source.getRawFolder(folderName).getFolder(job.getArchive().getSucceedFolder());
				cleanArchiveRoot(jobName, archiveRoot, cutoff, settings);
			}
		} catch (MessagingException | RuntimeException e) {
			log.error("[{}] archive cleanup failed", jobName, e);
		} finally {
			archiveService.forgetKnownFolders();
		}
	}

	private void cleanArchiveRoot(final String jobName, final Folder archiveRoot, final LocalDate cutoff,
			final CleanupSettings settings) throws MessagingException {
		if (!archiveRoot.exists()) {
			log.info("[{}] archive folder {} does not exist, nothing to clean", jobName, archiveRoot.getFullName());
			return;
		}
		final List<Folder> expired = findExpiredDateFolders(archiveRoot, cutoff);
		log.info("[{}] {} date folder(s) in {} are older than {}", jobName, expired.size(), archiveRoot.getFullName(),
				cutoff);
		if (expired.isEmpty()) {
			return;
		}
		logQuota(jobName, archiveRoot.getStore(), "before");
		final int limit = settings.getMaxFoldersPerRun() > 0
				? Math.min(settings.getMaxFoldersPerRun(), expired.size())
				: expired.size();
		int deleted = 0;
		int failed = 0;
		for (int i = 0; i < limit; i++) {
			final Folder dateFolder = expired.get(i);
			if (settings.isDryRun()) {
				log.info("[{}] [DRY-RUN] would delete {}", jobName, dateFolder.getFullName());
				continue;
			}
			try {
				final long start = System.currentTimeMillis();
				if (dateFolder.delete(true)) {
					deleted++;
					log.info("[{}] deleted {} in {} ms", jobName, dateFolder.getFullName(),
							System.currentTimeMillis() - start);
				} else {
					failed++;
					log.warn("[{}] server did not delete {}", jobName, dateFolder.getFullName());
				}
			} catch (MessagingException e) {
				failed++;
				log.error("[{}] cannot delete {}", jobName, dateFolder.getFullName(), e);
			}
		}
		if (limit < expired.size()) {
			log.info("[{}] run limit reached, {} expired folder(s) left for the next run", jobName,
					expired.size() - limit);
		}
		if (!settings.isDryRun()) {
			log.info("[{}] deleted {} folder(s), {} failed", jobName, deleted, failed);
			logQuota(jobName, archiveRoot.getStore(), "after");
		}
	}

	/** direct children named yyyyMMdd dated before {@code cutoff}, oldest first */
	static List<Folder> findExpiredDateFolders(final Folder archiveRoot, final LocalDate cutoff)
			throws MessagingException {
		final List<Folder> expired = new ArrayList<>();
		for (final Folder child : archiveRoot.list("%")) {
			parseArchiveDate(child.getName())
					.filter(date -> date.isBefore(cutoff))
					.ifPresent(date -> expired.add(child));
		}
		expired.sort(Comparator.comparing(Folder::getName));
		return expired;
	}

	static Optional<LocalDate> parseArchiveDate(final String folderName) {
		if (folderName == null || !folderName.matches("\\d{8}")) {
			return Optional.empty();
		}
		try {
			return Optional.of(LocalDate.parse(folderName, ARCHIVE_DATE));
		} catch (DateTimeParseException e) {
			return Optional.empty();
		}
	}

	private static void logQuota(final String jobName, final Store store, final String when) {
		try {
			if (!(store instanceof IMAPStore imapStore) || !imapStore.hasCapability("QUOTA")) {
				return;
			}
			for (final Quota quota : imapStore.getQuota("INBOX")) {
				for (final Quota.Resource resource : quota.resources) {
					log.info("[{}] mailbox quota {} cleaning: root '{}' {} {}/{}", jobName, when, quota.quotaRoot,
							resource.name, resource.usage, resource.limit);
				}
			}
		} catch (MessagingException e) {
			log.warn("[{}] cannot read mailbox quota {} cleaning: {}", jobName, when, e.getMessage());
		}
	}
}
