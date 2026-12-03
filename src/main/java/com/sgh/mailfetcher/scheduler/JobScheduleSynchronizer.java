package com.sgh.mailfetcher.scheduler;

import java.time.ZoneId;
import java.util.HashSet;
import java.util.Set;
import java.util.TimeZone;

import org.quartz.CronScheduleBuilder;
import org.quartz.CronTrigger;
import org.quartz.Job;
import org.quartz.JobBuilder;
import org.quartz.JobDetail;
import org.quartz.JobKey;
import org.quartz.Scheduler;
import org.quartz.SchedulerException;
import org.quartz.Trigger;
import org.quartz.Trigger.TriggerState;
import org.quartz.TriggerBuilder;
import org.quartz.TriggerKey;
import org.quartz.impl.matchers.GroupMatcher;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import com.sgh.mailfetcher.engine.JobCatalog;
import com.sgh.mailfetcher.engine.MailJob;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class JobScheduleSynchronizer implements ApplicationRunner {

	private final Scheduler scheduler;
	private final JobCatalog catalog;

	@Override
	public void run(final ApplicationArguments args) throws SchedulerException {
		synchronize();
	}

	public synchronized void synchronize() throws SchedulerException {
		final Set<JobKey> desired = new HashSet<>();
		for (final MailJob job : catalog.all()) {
			if (!job.isEnabled()) {
				log.info("[{}] disabled, not scheduled", job.getName());
				continue;
			}
			upsert(job.getName(), JobKeys.fetch(job.getName()), JobKeys.fetchTrigger(job.getName()),
					MailFetchQuartzJob.class, job.getDefinition().getCron(), job.getZone(), "mail fetch");
			desired.add(JobKeys.fetch(job.getName()));
			if (job.getCleanup().isEnabled()) {
				upsert(job.getName(), JobKeys.cleanup(job.getName()), JobKeys.cleanupTrigger(job.getName()),
						ArchiveCleanupQuartzJob.class, job.getCleanup().getCron(), job.getZone(), "archive cleanup");
				desired.add(JobKeys.cleanup(job.getName()));
			}
		}
		for (final String group : JobKeys.GROUPS) {
			for (final JobKey existing : scheduler.getJobKeys(GroupMatcher.jobGroupEquals(group))) {
				if (!desired.contains(existing)) {
					scheduler.deleteJob(existing);
					log.warn("removed scheduled job {}: no longer configured or disabled", existing);
				}
			}
		}
	}

	private void upsert(final String jobName, final JobKey jobKey, final TriggerKey triggerKey,
			final Class<? extends Job> jobClass, final String cron, final ZoneId zone, final String description)
			throws SchedulerException {
		final JobDetail detail = JobBuilder.newJob(jobClass)
				.withIdentity(jobKey)
				.withDescription(description + " " + jobName)
				.usingJobData(JobKeys.JOB_NAME, jobName)
				.storeDurably()
				.build();
		scheduler.addJob(detail, true);

		final CronTrigger trigger = TriggerBuilder.newTrigger()
				.withIdentity(triggerKey)
				.forJob(jobKey)
				.withDescription(description + " " + jobName)
				.withSchedule(CronScheduleBuilder.cronSchedule(cron)
						.inTimeZone(TimeZone.getTimeZone(zone))
						// a missed run is not caught up: the next regular run reads the mails anyway
						.withMisfireHandlingInstructionDoNothing())
				.build();

		final Trigger existing = scheduler.getTrigger(triggerKey);
		if (existing == null) {
			scheduler.scheduleJob(trigger);
			log.info("[{}] {} scheduled with cron '{}' ({})", jobName, description, cron, zone);
			return;
		}
		if (existing instanceof CronTrigger current && current.getCronExpression().equals(cron)
				&& current.getTimeZone().getID().equals(zone.getId())) {
			return;
		}
		final boolean paused = scheduler.getTriggerState(triggerKey) == TriggerState.PAUSED;
		scheduler.rescheduleJob(triggerKey, trigger);
		if (paused) {
			scheduler.pauseTrigger(triggerKey);
		}
		log.info("[{}] {} rescheduled with cron '{}' ({}){}", jobName, description, cron, zone,
				paused ? ", still paused" : "");
	}
}
