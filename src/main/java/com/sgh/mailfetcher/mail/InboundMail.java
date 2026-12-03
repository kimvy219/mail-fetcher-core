package com.sgh.mailfetcher.mail;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;

import jakarta.mail.Address;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;

/**
 * Adapter between a server message and the processors: read-only view of the headers and attachments, so
 * processors never depend on the protocol or on Jakarta Mail folder state. Values are read lazily and cached.
 */
public class InboundMail {

	private final MimeMessage message;
	private final long uid;
	private final String folder;

	private List<MailAttachment> attachments;

	public InboundMail(final MimeMessage message, final long uid, final String folder) {
		this.message = message;
		this.uid = uid;
		this.folder = folder;
	}

	public long getUid() {
		return uid;
	}

	public String getFolder() {
		return folder;
	}

	public Optional<String> getMessageId() {
		return read(() -> Optional.ofNullable(message.getMessageID()));
	}

	public String getSubject() {
		return read(() -> {
			final String subject = message.getSubject();
			return subject == null ? "" : subject;
		});
	}

	/** bare address of the first From, e.g. {@code someone@example.com} */
	public Optional<String> getFrom() {
		return read(() -> {
			final Address[] from = message.getFrom();
			return from == null || from.length == 0 ? Optional.empty() : Optional.of(bare(from[0]));
		});
	}

	public List<String> getTo() {
		return read(() -> addresses(message.getRecipients(Message.RecipientType.TO)));
	}

	public List<String> getCc() {
		return read(() -> addresses(message.getRecipients(Message.RecipientType.CC)));
	}

	public Optional<Instant> getSentDate() {
		return read(() -> Optional.ofNullable(message.getSentDate()).map(Date::toInstant));
	}

	public Optional<Instant> getReceivedDate() {
		return read(() -> Optional.ofNullable(message.getReceivedDate()).map(Date::toInstant));
	}

	public List<MailAttachment> getAttachments() {
		if (attachments == null) {
			try {
				attachments = List.copyOf(MimeContentReader.attachments(message));
			} catch (MessagingException | IOException e) {
				throw new MailContentException("cannot read attachments of mail uid=" + uid, e);
			}
		}
		return attachments;
	}

	public boolean hasAttachments() {
		return !getAttachments().isEmpty();
	}

	/** writes the complete original mail (RFC 822) to {@code target}; fails when the file exists */
	public void writeEml(final Path target) throws IOException {
		Files.createDirectories(target.toAbsolutePath().getParent());
		try (OutputStream out = Files.newOutputStream(target, java.nio.file.StandardOpenOption.CREATE_NEW)) {
			message.writeTo(out);
		} catch (MessagingException e) {
			throw new IOException("cannot write mail uid=" + uid + " to " + target, e);
		}
	}

	/** the underlying message, for core components that act on the server (archive) */
	public MimeMessage getRawMessage() {
		return message;
	}

	/** short description for logs */
	public String describe() {
		try {
			return String.format("[uid=%d, message-id=%s, from=%s, subject=%s]", uid,
					getMessageId().orElse("-"), getFrom().orElse("-"), getSubject());
		} catch (RuntimeException e) {
			return "[uid=" + uid + "]";
		}
	}

	private static List<String> addresses(final Address[] addresses) {
		final List<String> result = new ArrayList<>();
		if (addresses != null) {
			for (final Address address : addresses) {
				result.add(bare(address));
			}
		}
		return result;
	}

	private static String bare(final Address address) {
		return address instanceof InternetAddress internet ? internet.getAddress() : address.toString();
	}

	private <T> T read(final MailReader<T> reader) {
		try {
			return reader.read();
		} catch (MessagingException e) {
			throw new MailContentException("cannot read header of mail uid=" + uid, e);
		}
	}

	@FunctionalInterface
	private interface MailReader<T> {
		T read() throws MessagingException;
	}
}
