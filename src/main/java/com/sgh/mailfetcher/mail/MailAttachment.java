package com.sgh.mailfetcher.mail;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

import jakarta.mail.MessagingException;
import jakarta.mail.Part;
import lombok.Getter;
import lombok.ToString;

/** One attachment of an {@link InboundMail}; the content is streamed from the server on demand. */
@Getter
@ToString(exclude = "part")
public class MailAttachment {

	private final Part part;
	/** decoded file name as sent; never null */
	private final String fileName;
	/** lower case extension without dot, empty when the name has none */
	private final String extension;
	private final String contentType;

	public MailAttachment(final Part part, final String fileName, final String contentType) {
		this.part = part;
		this.fileName = fileName;
		this.extension = extensionOf(fileName);
		this.contentType = contentType;
	}

	public InputStream openStream() throws IOException {
		try {
			return part.getInputStream();
		} catch (MessagingException e) {
			throw new IOException("cannot read attachment " + fileName, e);
		}
	}

	/** writes the content to {@code target}; fails when the file already exists */
	public void saveTo(final Path target) throws IOException {
		Files.createDirectories(target.toAbsolutePath().getParent());
		try (InputStream in = openStream()) {
			Files.copy(in, target);
		}
	}

	static String extensionOf(final String fileName) {
		final String trimmed = fileName.trim();
		final int dot = trimmed.lastIndexOf('.');
		if (dot < 0 || dot == trimmed.length() - 1) {
			return "";
		}
		return trimmed.substring(dot + 1).toLowerCase(Locale.ROOT);
	}
}
