package com.sgh.mailfetcher.source;

import com.sgh.mailfetcher.config.SourceSettings;

import jakarta.mail.Folder;
import jakarta.mail.FolderNotFoundException;
import jakarta.mail.MessagingException;
import jakarta.mail.Session;
import jakarta.mail.Store;
import lombok.extern.slf4j.Slf4j;

/**
 * Template Method for store based sources: connect / open / close are shared, the protocol specific part is
 * {@link #wrapFolder(Folder)}.
 */
@Slf4j
public abstract class AbstractMailSource implements MailSource {

	protected final String jobName;
	protected final SourceSettings settings;
	private final Session session;
	protected Store store;

	protected AbstractMailSource(final String jobName, final SourceSettings settings, final Session session) {
		this.jobName = jobName;
		this.settings = settings;
		this.session = session;
	}

	@Override
	public void connect() throws MessagingException {
		final String protocol = settings.getProtocol().storeProtocol(settings.isSsl());
		log.debug("[{}] connecting to {}://{}:{} as {}", jobName, protocol, settings.getHost(),
				MailSessionFactory.port(settings), settings.getUsername());
		store = session.getStore(protocol);
		store.connect(settings.getHost(), MailSessionFactory.port(settings), settings.getUsername(),
				settings.getPassword());
		log.info("[{}] connected to {}", jobName, settings.getHost());
	}

	@Override
	public boolean isConnected() {
		return store != null && store.isConnected();
	}

	@Override
	public MailFolder openFolder(final String folderName) throws MessagingException {
		return wrapFolder(getRawFolder(folderName));
	}

	@Override
	public Folder getRawFolder(final String folderName) throws MessagingException {
		if (!isConnected()) {
			throw new IllegalStateException("not connected");
		}
		final Folder folder = store.getFolder(folderName);
		if (!folder.exists()) {
			throw new FolderNotFoundException(folder, "folder " + folderName + " does not exist");
		}
		return folder;
	}

	/** opens the folder and adapts it to {@link MailFolder} */
	protected abstract MailFolder wrapFolder(Folder folder) throws MessagingException;

	@Override
	public void close() {
		if (store == null) {
			return;
		}
		try {
			if (store.isConnected()) {
				store.close();
				log.info("[{}] disconnected from {}", jobName, settings.getHost());
			}
		} catch (MessagingException e) {
			log.warn("[{}] cannot close connection to {}: {}", jobName, settings.getHost(), e.getMessage());
		}
	}
}
