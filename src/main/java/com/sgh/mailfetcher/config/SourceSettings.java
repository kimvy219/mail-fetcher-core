package com.sgh.mailfetcher.config;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.sgh.mailfetcher.source.MailProtocol;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/** Mailbox connection of a job. */
@Getter
@Setter
@ToString
public class SourceSettings {

	@NotNull
	private MailProtocol protocol = MailProtocol.IMAP;

	@NotBlank
	private String host;

	@Min(0)
	@Max(65535)
	private int port;

	private boolean ssl = true;

	private String sslTrust;

	@NotBlank
	private String username;

	@NotBlank
	@ToString.Exclude
	private String password;

	@NotEmpty
	private List<@NotBlank String> folders = new ArrayList<>(List.of("INBOX"));

	@Min(1)
	@Max(1000)
	private int batchSize = 50;

	@Min(0)
	private int maxMailsPerRun;

	@Min(1000)
	private int connectionTimeoutMs = 10_000;

	@Min(1000)
	private int readTimeoutMs = 60_000;

	private boolean debug;

	private Map<String, String> properties = new LinkedHashMap<>();
}
