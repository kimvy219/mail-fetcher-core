package com.sgh.mailfetcher.scheduler;

import java.util.concurrent.atomic.AtomicBoolean;

import org.quartz.DisallowConcurrentExecution;
import org.quartz.InterruptableJob;
import org.quartz.JobExecutionContext;
import org.springframework.scheduling.quartz.QuartzJobBean;

import com.sgh.mailfetcher.engine.JobNotFoundException;
import com.sgh.mailfetcher.engine.MailFetchJobRunner;

import lombok.extern.slf4j.Slf4j;

/**
 * Quartz entry point of a mail job. One run at a time per job, also across a cluster. An interrupt (shutdown,
 * management API) stops the run after the current mail.
 */
@Slf4j
@DisallowConcurrentExecution
public class MailFetchQuartzJob extends QuartzJobBean implements InterruptableJob {

	private final MailFetchJobRunner runner;
	private final AtomicBoolean interrupted = new AtomicBoolean();

	public MailFetchQuartzJob(final MailFetchJobRunner runner) {
		this.runner = runner;
	}

	@Override
	protected void executeInternal(final JobExecutionContext context) {
		final String jobName = context.getMergedJobDataMap().getString(JobKeys.JOB_NAME);
		try {
			runner.run(jobName, interrupted::get);
		} catch (JobNotFoundException e) {
			// another node with a newer/older configuration may still schedule it
			log.warn("{}; trigger {} ignored", e.getMessage(), context.getTrigger().getKey());
		}
	}

	@Override
	public void interrupt() {
		log.info("stop requested for {}", getClass().getSimpleName());
		interrupted.set(true);
	}
}
