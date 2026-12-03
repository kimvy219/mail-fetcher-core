package com.sgh.mailfetcher.scheduler;

import java.util.List;

import org.quartz.JobKey;
import org.quartz.TriggerKey;

/** Quartz identities: one fetch job and optionally one cleanup job per configured mail job. */
public final class JobKeys {

	public static final String FETCH_GROUP = "mail-fetch";
	public static final String CLEANUP_GROUP = "archive-cleanup";
	public static final List<String> GROUPS = List.of(FETCH_GROUP, CLEANUP_GROUP);

	/** the only entry of the Quartz job data: the configuration is read from the application, never stored */
	public static final String JOB_NAME = "jobName";

	private JobKeys() {
	}

	public static JobKey fetch(final String jobName) {
		return JobKey.jobKey(jobName, FETCH_GROUP);
	}

	public static TriggerKey fetchTrigger(final String jobName) {
		return TriggerKey.triggerKey(jobName, FETCH_GROUP);
	}

	public static JobKey cleanup(final String jobName) {
		return JobKey.jobKey(jobName, CLEANUP_GROUP);
	}

	public static TriggerKey cleanupTrigger(final String jobName) {
		return TriggerKey.triggerKey(jobName, CLEANUP_GROUP);
	}
}
