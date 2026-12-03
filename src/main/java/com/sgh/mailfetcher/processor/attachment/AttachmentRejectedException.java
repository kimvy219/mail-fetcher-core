package com.sgh.mailfetcher.processor.attachment;

import lombok.Getter;

/**
 * Thrown by an {@link AttachmentHandler} when an attachment is not acceptable (e.g. encrypted PDF). Processors
 * turn it into a {@code REJECTED} result with {@link #getCode()}.
 */
@Getter
public class AttachmentRejectedException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	private final String code;

	public AttachmentRejectedException(final String code, final String message) {
		super(message);
		this.code = code;
	}
}
