package com.sgh.mailfetcher.engine;

import com.sgh.mailfetcher.source.MailFolder;

import jakarta.mail.FolderClosedException;
import jakarta.mail.StoreClosedException;

/** Tells a broken connection apart from an error caused by the mail itself. */
final class ConnectionChecks {

	private ConnectionChecks() {
	}

	static boolean isConnectionLost(final Throwable error, final MailFolder folder) {
		for (Throwable cause = error; cause != null; cause = cause.getCause()) {
			if (cause instanceof FolderClosedException || cause instanceof StoreClosedException
					|| cause instanceof ConnectionLostException) {
				return true;
			}
		}
		return !folder.isOpen();
	}
}
