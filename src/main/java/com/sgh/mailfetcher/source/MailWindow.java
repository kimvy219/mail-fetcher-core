package com.sgh.mailfetcher.source;

import java.util.List;

import jakarta.mail.Message;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Next slice of mails of a folder, in ascending UID order.
 */
@Getter
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public final class MailWindow {

	private final List<Message> messages;

	/**
	 * highest UID covered by this window. When the window is not full it is the folder's highest UID, so the
	 * checkpoint can move past gaps (expunged or moved mails) without reading them again.
	 */
	private final long scanEndUid;

	/** true when the window is full, so more mails may follow */
	private final boolean hasMore;

	public static MailWindow of(final List<Message> messages, final long scanEndUid, final boolean hasMore) {
		return new MailWindow(List.copyOf(messages), scanEndUid, hasMore);
	}

	public static MailWindow empty(final long scanEndUid) {
		return new MailWindow(List.of(), scanEndUid, false);
	}

	public boolean isEmpty() {
		return messages.isEmpty();
	}
}
