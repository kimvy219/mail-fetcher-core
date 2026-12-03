package com.sgh.mailfetcher.support;

import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

import org.springframework.stereotype.Component;

/**
 * SGH naming scheme shared with the DPP mail-fetcher:
 * <ul>
 * <li>mail name {@code yyyyMMdd_HHmmssSSS}</li>
 * <li>attachment {@code yyyyMMdd_HHmmssSSS_NNN_<sanitized lower case name>}</li>
 * </ul>
 */
@Component
public class FileNameGenerator {

	public static final DateTimeFormatter NAME_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmssSSS");
	public static final DateTimeFormatter DAY_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");

	private ZonedDateTime lastEmailTime;

	/**
	 * unique mail name for {@code time}. Two mails processed in the same millisecond would get the same name, so
	 * the time is moved forward by one millisecond when needed (per JVM; a job runs on one node at a time).
	 */
	public synchronized String emailName(final ZonedDateTime time) {
		ZonedDateTime candidate = time.truncatedTo(ChronoUnit.MILLIS);
		if (lastEmailTime != null && !candidate.isAfter(lastEmailTime)) {
			candidate = lastEmailTime.plus(1, ChronoUnit.MILLIS).withZoneSameInstant(time.getZone());
		}
		lastEmailTime = candidate;
		return NAME_FORMAT.format(candidate);
	}

	public String attachmentFileName(final ZonedDateTime time, final String originalName, final int index) {
		return NAME_FORMAT.format(time) + "_" + String.format("%03d", index) + "_"
				+ SafePaths.sanitizeLowerCase(originalName);
	}

	public String day(final ZonedDateTime time) {
		return DAY_FORMAT.format(time);
	}
}
