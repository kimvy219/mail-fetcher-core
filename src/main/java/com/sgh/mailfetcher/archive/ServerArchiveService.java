package com.sgh.mailfetcher.archive;

import java.time.ZonedDateTime;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.eclipse.angus.mail.imap.IMAPFolder;
import org.eclipse.angus.mail.imap.IMAPStore;
import org.springframework.stereotype.Service;

import com.sgh.mailfetcher.config.ArchiveSettings;
import com.sgh.mailfetcher.processor.ProcessingOutcome;
import com.sgh.mailfetcher.source.MailFolder;
import com.sgh.mailfetcher.support.FileNameGenerator;

import jakarta.mail.Flags;
import jakarta.mail.Folder;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Moves a processed mail to {@code <source folder>/<outcome folder>/<yyyyMMdd>} on the server. Uses IMAP MOVE when
 * the server supports it, otherwise copy + delete + expunge of that single mail.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ServerArchiveService {

	private static final int FOLDER_TYPE = Folder.HOLDS_MESSAGES | Folder.HOLDS_FOLDERS;

	private final ArchiveFolderResolver resolver;
	private final FileNameGenerator fileNames;
	/** archive folders known to exist (full names), saves two server round trips per mail */
	private final Set<String> knownFolders = ConcurrentHashMap.newKeySet();

	/**
	 * @return full name of the archive folder, empty when the mail is not archived
	 */
	public Optional<String> archive(final ArchiveSettings settings, final MailFolder folder, final Message message,
			final ProcessingOutcome outcome, final ZonedDateTime processedAt) throws MessagingException {
		if (!settings.isEnabled() || !folder.supportsArchive()) {
			return Optional.empty();
		}
		final Optional<String> statusFolder = resolver.statusFolder(settings, outcome);
		if (statusFolder.isEmpty()) {
			return Optional.empty();
		}
		final Folder source = folder.getRawFolder();
		final Folder target = ensureFolder(source, statusFolder.get(), fileNames.day(processedAt));
		move(source, message, target);
		return Optional.of(target.getFullName());
	}

	private Folder ensureFolder(final Folder parent, final String... names) throws MessagingException {
		Folder current = parent;
		for (final String name : names) {
			current = current.getFolder(name);
			final String key = current.getStore().getURLName() + "/" + current.getFullName();
			if (knownFolders.contains(key)) {
				continue;
			}
			if (!current.exists()) {
				if (!current.create(FOLDER_TYPE)) {
					throw new MessagingException("cannot create archive folder " + current.getFullName());
				}
				log.info("created archive folder {}", current.getFullName());
			}
			knownFolders.add(key);
		}
		return current;
	}

	private static void move(final Folder source, final Message message, final Folder target)
			throws MessagingException {
		final Message[] messages = { message };
		if (source instanceof IMAPFolder imapFolder && imapFolder.getStore() instanceof IMAPStore store) {
			if (store.hasCapability("MOVE")) {
				imapFolder.moveMessages(messages, target);
				return;
			}
			imapFolder.copyMessages(messages, target);
			message.setFlag(Flags.Flag.DELETED, true);
			if (store.hasCapability("UIDPLUS")) {
				// expunges only this mail
				imapFolder.expunge(messages);
			} else {
				imapFolder.expunge();
			}
			return;
		}
		source.copyMessages(messages, target);
		message.setFlag(Flags.Flag.DELETED, true);
		source.expunge();
	}

	/** forgets cached folders, e.g. after the cleanup job deleted some */
	public void forgetKnownFolders() {
		knownFolders.clear();
	}
}
