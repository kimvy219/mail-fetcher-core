package com.sgh.mailfetcher.engine;

import java.time.Duration;
import java.time.Instant;
import java.util.EnumMap;
import java.util.Map;

import com.sgh.mailfetcher.processor.ProcessingOutcome;

import lombok.Getter;

/** Counters of one job run, logged at the end. */
@Getter
public class RunSummary {

	private final String jobName;
	private final Instant startedAt = Instant.now();
	private final Map<ProcessingOutcome, Integer> outcomes = new EnumMap<>(ProcessingOutcome.class);
	private int mails;
	private int failedFolders;
	private int archiveErrors;
	private String abortReason;
	private boolean stopped;

	public RunSummary(final String jobName) {
		this.jobName = jobName;
	}

	void count(final ProcessingOutcome outcome) {
		mails++;
		outcomes.merge(outcome, 1, Integer::sum);
	}

	void folderFailed() {
		failedFolders++;
	}

	void archiveFailed() {
		archiveErrors++;
	}

	void abort(final String reason) {
		this.abortReason = reason;
	}

	void stopped() {
		this.stopped = true;
	}

	public boolean isAborted() {
		return abortReason != null;
	}

	public int countOf(final ProcessingOutcome outcome) {
		return outcomes.getOrDefault(outcome, 0);
	}

	boolean limitReached(final int maxMails) {
		return maxMails > 0 && mails >= maxMails;
	}

	@Override
	public String toString() {
		return String.format("[%s] run finished in %d ms: %d mail(s) %s, failed folders=%d, archive errors=%d%s%s",
				jobName, Duration.between(startedAt, Instant.now()).toMillis(), mails, outcomes, failedFolders,
				archiveErrors, stopped ? ", stopped on request" : "", isAborted() ? ", ABORTED: " + abortReason : "");
	}
}
