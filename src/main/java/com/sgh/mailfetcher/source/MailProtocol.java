package com.sgh.mailfetcher.source;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Supported mailbox protocols; each one has a {@link MailSourceProvider}. */
@Getter
@RequiredArgsConstructor
public enum MailProtocol {
	IMAP("imap", "imaps", 143, 993),
	POP3("pop3", "pop3s", 110, 995);

	private final String plainName;
	private final String sslName;
	private final int plainPort;
	private final int sslPort;

	/** Jakarta Mail store protocol name, e.g. {@code imaps} */
	public String storeProtocol(final boolean ssl) {
		return ssl ? sslName : plainName;
	}

	public int defaultPort(final boolean ssl) {
		return ssl ? sslPort : plainPort;
	}
}
