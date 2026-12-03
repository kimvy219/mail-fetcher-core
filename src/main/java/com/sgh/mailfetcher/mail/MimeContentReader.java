package com.sgh.mailfetcher.mail;

import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.util.ArrayList;
import java.util.List;

import jakarta.mail.MessagingException;
import jakarta.mail.Multipart;
import jakarta.mail.Part;
import jakarta.mail.internet.MimeUtility;

/**
 * Walks the MIME tree of a mail and collects its attachments, including those inside nested multiparts.
 * A part is an attachment when its disposition is {@code attachment} or it carries a file name (inline images
 * with a name count too, rules can ignore them by extension). Attached mails are not opened.
 */
final class MimeContentReader {

	private static final int MAX_DEPTH = 20;

	private MimeContentReader() {
	}

	static List<MailAttachment> attachments(final Part root) throws MessagingException, IOException {
		final List<MailAttachment> result = new ArrayList<>();
		collect(root, result, 0);
		return result;
	}

	private static void collect(final Part part, final List<MailAttachment> result, final int depth)
			throws MessagingException, IOException {
		if (depth > MAX_DEPTH) {
			return;
		}
		if (part.isMimeType("multipart/*")) {
			final Multipart multipart = (Multipart) part.getContent();
			for (int i = 0; i < multipart.getCount(); i++) {
				collect(multipart.getBodyPart(i), result, depth + 1);
			}
			return;
		}
		String fileName = decode(part.getFileName());
		final boolean isAttachment = Part.ATTACHMENT.equalsIgnoreCase(part.getDisposition())
				|| (fileName != null && !fileName.isBlank());
		if (!isAttachment) {
			return;
		}
		if (fileName == null || fileName.isBlank()) {
			fileName = part.isMimeType("message/rfc822") ? "attached-mail.eml" : "attachment";
		}
		result.add(new MailAttachment(part, fileName.trim(), part.getContentType()));
	}

	static String decode(final String text) {
		if (text == null) {
			return null;
		}
		try {
			return MimeUtility.decodeText(text);
		} catch (UnsupportedEncodingException e) {
			return text;
		}
	}
}
