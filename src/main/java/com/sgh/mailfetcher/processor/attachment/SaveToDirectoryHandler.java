package com.sgh.mailfetcher.processor.attachment;

import java.io.IOException;
import java.nio.file.Path;

import org.springframework.stereotype.Component;

import com.sgh.mailfetcher.mail.MailAttachment;
import com.sgh.mailfetcher.support.SafePaths;

/** {@code save-to-directory}: writes the attachment unchanged; never overwrites an existing file. */
@Component
public class SaveToDirectoryHandler implements AttachmentHandler {

	public static final String TYPE = "save-to-directory";

	@Override
	public String type() {
		return TYPE;
	}

	@Override
	public Path handle(final MailAttachment attachment, final AttachmentTarget target) throws IOException {
		final Path file = SafePaths.resolveInside(target.getDirectory(), SafePaths.sanitizeFileName(target.getFileName()));
		attachment.saveTo(file);
		return file;
	}
}
