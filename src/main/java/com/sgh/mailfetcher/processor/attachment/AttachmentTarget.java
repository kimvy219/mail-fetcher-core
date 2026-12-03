package com.sgh.mailfetcher.processor.attachment;

import java.nio.file.Path;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.ToString;

/** Where a handler should write an attachment; the name is chosen by the processor. */
@Getter
@ToString
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public final class AttachmentTarget {

	private final Path directory;
	private final String fileName;

	public static AttachmentTarget of(final Path directory, final String fileName) {
		return new AttachmentTarget(directory, fileName);
	}
}
