package com.sgh.mailfetcher.checkpoint;

import java.time.Instant;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.ToString;

/** Last processed mail of a job folder. Immutable; use {@link #advanceTo(long, Instant)} for the next value. */
@Getter
@ToString
@Builder(toBuilder = true)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public final class MailCheckpoint {

	private final String jobName;
	private final String folder;
	private final long uidValidity;
	private final long lastUid;
	private final Instant updatedAt;

	public static MailCheckpoint initial(final String jobName, final String folder, final long uidValidity,
			final Instant now) {
		return new MailCheckpoint(jobName, folder, uidValidity, 0, now);
	}

	public MailCheckpoint advanceTo(final long uid, final Instant now) {
		return toBuilder().lastUid(uid).updatedAt(now).build();
	}
}
