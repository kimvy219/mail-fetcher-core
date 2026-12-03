package com.sgh.mailfetcher.support;

import java.nio.file.Path;
import java.util.Locale;

/** File name and path helpers that keep names coming from mails inside the intended directory. */
public final class SafePaths {

	private static final String FALLBACK_NAME = "attachment";

	private SafePaths() {
	}

	/**
	 * Removes whitespace, control characters, path separators and characters that are invalid on Windows, and
	 * leading dots. The result is never empty.
	 */
	public static String sanitizeFileName(final String name) {
		if (name == null) {
			return FALLBACK_NAME;
		}
		String cleaned = name.replaceAll("\\s+", "")
				.replaceAll("[\\p{Cntrl}<>:\"/\\\\|?*]", "")
				.replaceAll("^\\.+", "");
		if (cleaned.length() > 200) {
			cleaned = cleaned.substring(cleaned.length() - 200);
		}
		return cleaned.isEmpty() ? FALLBACK_NAME : cleaned;
	}

	public static String sanitizeLowerCase(final String name) {
		return sanitizeFileName(name).toLowerCase(Locale.ROOT);
	}

	/** resolves {@code fileName} in {@code directory} and rejects results outside of it */
	public static Path resolveInside(final Path directory, final String fileName) {
		final Path base = directory.toAbsolutePath().normalize();
		final Path resolved = base.resolve(fileName).normalize();
		if (!resolved.startsWith(base) || resolved.equals(base)) {
			throw new IllegalArgumentException("file name '" + fileName + "' leaves directory " + base);
		}
		return resolved;
	}
}
