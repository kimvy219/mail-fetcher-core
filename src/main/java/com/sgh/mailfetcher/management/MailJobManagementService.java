package com.sgh.mailfetcher.management;

import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.quartz.JobExecutionContext;
import org.quartz.JobKey;
import org.quartz.Scheduler;
import org.quartz.SchedulerException;
import org.quartz.Trigger;
import org.quartz.TriggerKey;
import org.springframework.stereotype.Service;

import com.sgh.mailfetcher.checkpoint.CheckpointStore;
import com.sgh.mailfetcher.engine.JobCatalog;
import com.sgh.mailfetcher.engine.MailJob;
import com.sgh.mailfetcher.scheduler.JobKeys;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Facade over the job catalog, the Quartz scheduler and the checkpoints for the management API. Pause and resume
 * act on the Quartz trigger, so they are shared by all nodes and survive a restart.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MailJobManagementService {

	private static final String NOT_SCHEDULED = "NOT_SCHEDULED";

	private final JobCatalog catalog;
	private final Scheduler scheduler;
	private final CheckpointStore checkpoints;

	public List<JobStatusView> list() throws SchedulerException {
		final Set<JobKey> running = runningJobs();
		return catalog.all().stream().map(job -> view(job, running)).toList();
	}

	public JobStatusView get(final String name) throws SchedulerException {
		return view(catalog.require(name), runningJobs());
	}

	public JobStatusView pause(final String name) throws SchedulerException {
		final MailJob job = requireScheduled(name);
		scheduler.pauseTrigger(JobKeys.fetchTrigger(job.getName()));
		log.info("[{}] paused through management API", name);
		return get(name);
	}

	public JobStatusView resume(final String name) throws SchedulerException {
		final MailJob job = requireScheduled(name);
		scheduler.resumeTrigger(JobKeys.fetchTrigger(job.getName()));
		log.info("[{}] resumed through management API", name);
		return get(name);
	}

	/** runs the job now (asynchronously, through Quartz, so it never overlaps with a scheduled run) */
	public void trigger(final String name) throws SchedulerException {
		final MailJob job = requireScheduled(name);
		scheduler.triggerJob(JobKeys.fetch(job.getName()));
		log.info("[{}] run triggered through management API", name);
	}

	public List<CheckpointView> checkpoints(final String name) {
		final MailJob job = catalog.require(name);
		return checkpoints.findByJob(job.getName()).stream().map(CheckpointView::of).toList();
	}

	private MailJob requireScheduled(final String name) throws SchedulerException {
		final MailJob job = catalog.require(name);
		if (!scheduler.checkExists(JobKeys.fetch(job.getName()))) {
			throw new IllegalStateException("job '" + name + "' is not scheduled (disabled?)");
		}
		return job;
	}

	private JobStatusView view(final MailJob job, final Set<JobKey> running) {
		try {
			final TriggerKey fetchTrigger = JobKeys.fetchTrigger(job.getName());
			final Trigger trigger = scheduler.getTrigger(fetchTrigger);
			final Trigger cleanupTrigger = scheduler.getTrigger(JobKeys.cleanupTrigger(job.getName()));
			return JobStatusView.builder()
					.name(job.getName())
					.enabled(job.isEnabled())
					.processorType(job.getProcessorType())
					.protocol(job.getSource().getProtocol().name())
					.host(job.getSource().getHost())
					.folders(job.getSource().getFolders())
					.cron(job.getDefinition().getCron())
					.zone(job.getZone().getId())
					.state(trigger == null ? NOT_SCHEDULED : scheduler.getTriggerState(fetchTrigger).name())
					.running(running.contains(JobKeys.fetch(job.getName())))
					.previousRun(trigger == null ? null : instant(trigger.getPreviousFireTime()))
					.nextRun(trigger == null ? null : instant(trigger.getNextFireTime()))
					.cleanup(JobStatusView.CleanupView.builder()
							.enabled(job.getCleanup().isEnabled())
							.dryRun(job.getCleanup().isDryRun())
							.retentionDays(job.getCleanup().getRetentionDays())
							.state(cleanupTrigger == null ? NOT_SCHEDULED
									: scheduler.getTriggerState(cleanupTrigger.getKey()).name())
							.nextRun(cleanupTrigger == null ? null : instant(cleanupTrigger.getNextFireTime()))
							.build())
					.build();
		} catch (SchedulerException e) {
			throw new IllegalStateException("cannot read scheduler state of job " + job.getName(), e);
		}
	}

	private Set<JobKey> runningJobs() throws SchedulerException {
		return scheduler.getCurrentlyExecutingJobs().stream()
				.map(JobExecutionContext::getJobDetail)
				.map(detail -> detail.getKey())
				.collect(Collectors.toSet());
	}

	private static Instant instant(final Date date) {
		return date == null ? null : date.toInstant();
	}
}
