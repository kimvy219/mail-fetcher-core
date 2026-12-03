package com.sgh.mailfetcher.management;

import java.time.Instant;
import java.util.List;

import lombok.Builder;
import lombok.Getter;

/** Job state returned by the management API. */
@Getter
@Builder
public class JobStatusView {

	private final String name;
	private final boolean enabled;
	private final String processorType;
	private final String protocol;
	private final String host;
	private final List<String> folders;
	private final String cron;
	private final String zone;
	/** Quartz trigger state (NORMAL, PAUSED, BLOCKED, ...) or NOT_SCHEDULED */
	private final String state;
	/** currently running on this node */
	private final boolean running;
	private final Instant previousRun;
	private final Instant nextRun;
	private final CleanupView cleanup;

	@Getter
	@Builder
	public static class CleanupView {
		private final boolean enabled;
		private final boolean dryRun;
		private final int retentionDays;
		private final String state;
		private final Instant nextRun;
	}
}
