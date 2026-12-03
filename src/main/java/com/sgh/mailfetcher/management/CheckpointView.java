package com.sgh.mailfetcher.management;

import java.time.Instant;

import com.sgh.mailfetcher.checkpoint.MailCheckpoint;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class CheckpointView {

	private final String folder;
	private final long uidValidity;
	private final long lastUid;
	private final Instant updatedAt;

	static CheckpointView of(final MailCheckpoint checkpoint) {
		return new CheckpointView(checkpoint.getFolder(), checkpoint.getUidValidity(), checkpoint.getLastUid(),
				checkpoint.getUpdatedAt());
	}
}
