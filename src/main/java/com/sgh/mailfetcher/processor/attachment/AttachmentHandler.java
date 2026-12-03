package com.sgh.mailfetcher.processor.attachment;

import java.io.IOException;
import java.nio.file.Path;

import com.sgh.mailfetcher.mail.MailAttachment;

/**
 * Handles one attachment (Strategy per file type), e.g. save it, validate a PDF first, convert. A job maps
 * extensions to handler types in {@code processor.handlers}.
 */
public interface AttachmentHandler {

	/** value used in {@code processor.handlers}, e.g. {@code save-to-directory} */
	String type();

	/**
	 * @return the file written for downstream systems
	 * @throws AttachmentRejectedException when the attachment is not acceptable (business rejection)
	 */
	Path handle(MailAttachment attachment, AttachmentTarget target) throws IOException;
}
