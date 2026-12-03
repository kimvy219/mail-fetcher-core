package com.sgh.mailfetcher.source.imap;

import java.util.ArrayList;
import java.util.List;

import com.sgh.mailfetcher.source.MailFolder;
import com.sgh.mailfetcher.source.MailWindow;

import jakarta.mail.Folder;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.UIDFolder;
import lombok.extern.slf4j.Slf4j;

/**
 * IMAP folder addressed by UID.
 * <p>
 * UIDs inside a folder are sparse (archived mails leave gaps), so a window is built from the mails that really
 * exist after the checkpoint, not from a fixed UID range: a fixed range would come back partly empty and skip the
 * mails that follow.
 */
@Slf4j
public class ImapMailFolder implements MailFolder {

	private final Folder folder;
	private final UIDFolder uidFolder;

	public ImapMailFolder(final Folder folder) throws MessagingException {
		this.folder = folder;
		this.uidFolder = (UIDFolder) folder;
		folder.open(Folder.READ_WRITE);
	}

	@Override
	public String getName() {
		return folder.getFullName();
	}

	@Override
	public long getUidValidity() throws MessagingException {
		return uidFolder.getUIDValidity();
	}

	@Override
	public MailWindow nextWindow(final long afterUid, final int maxMessages) throws MessagingException {
		final long largestUid = uidFolder.getUIDNext() - 1;
		if (folder.getMessageCount() == 0 || afterUid >= largestUid) {
			return MailWindow.empty(Math.max(afterUid, largestUid));
		}
		final long startUid = afterUid + 1;
		// UID FETCH start:* only loads the UIDs, mail content stays lazy. "*" is the highest UID, so the
		// server also returns that mail when it is below start: drop anything lower than start.
		final Message[] candidates = uidFolder.getMessagesByUID(startUid, UIDFolder.LASTUID);
		final List<Message> messages = new ArrayList<>();
		long scanEnd = afterUid;
		for (final Message candidate : candidates) {
			if (candidate == null) {
				continue;
			}
			final long uid = uidFolder.getUID(candidate);
			if (uid < startUid) {
				continue;
			}
			messages.add(candidate);
			scanEnd = uid;
			if (messages.size() >= maxMessages) {
				break;
			}
		}
		final boolean full = messages.size() >= maxMessages;
		if (!full) {
			// nothing exists after the last mail, the whole range up to the largest UID has been read
			scanEnd = largestUid;
		}
		log.debug("{}: window after uid {} -> {} mails, scan end {}, largest {}", getName(), afterUid,
				messages.size(), scanEnd, largestUid);
		return MailWindow.of(messages, scanEnd, full);
	}

	@Override
	public long uidOf(final Message message) throws MessagingException {
		return uidFolder.getUID(message);
	}

	@Override
	public boolean isOpen() {
		return folder.isOpen();
	}

	@Override
	public boolean supportsArchive() {
		return true;
	}

	@Override
	public Folder getRawFolder() {
		return folder;
	}

	@Override
	public void close() {
		try {
			if (folder.isOpen()) {
				// no expunge: mails are only removed by explicit moves
				folder.close(false);
			}
		} catch (MessagingException | IllegalStateException e) {
			log.warn("{}: cannot close folder: {}", getName(), e.getMessage());
		}
	}
}
