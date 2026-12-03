package com.sgh.mailfetcher.scheduler;

import org.quartz.DisallowConcurrentExecution;
import org.quartz.JobExecutionContext;
import org.springframework.scheduling.quartz.QuartzJobBean;

import com.sgh.mailfetcher.archive.ArchiveCleanupService;
import com.sgh.mailfetcher.engine.JobNotFoundException;

import lombok.extern.slf4j.Slf4j;

/** Quartz entry point of the archive cleanup of a mail job. */
@Slf4j
@DisallowConcurrentExecution
public class ArchiveCleanupQuartzJob extends QuartzJobBean {

	private final ArchiveCleanupService cleanupService;

	public ArchiveCleanupQuartzJob(final ArchiveCleanupService cleanupService) {
		this.cleanupService = cleanupService;
	}

	@Override
	protected void executeInternal(final JobExecutionContext context) {
		final String jobName = context.getMergedJobDataMap().getString(JobKeys.JOB_NAME);
		try {
			cleanupService.clean(jobName);
		} catch (JobNotFoundException e) {
			log.warn("{}; trigger {} ignored", e.getMessage(), context.getTrigger().getKey());
		}
	}
}
