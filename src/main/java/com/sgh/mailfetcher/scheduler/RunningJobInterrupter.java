package com.sgh.mailfetcher.scheduler;

import org.quartz.JobExecutionContext;
import org.quartz.Scheduler;
import org.quartz.SchedulerException;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * On shutdown, asks the mail jobs running on this node to stop after their current mail. The scheduler then
 * waits for them ({@code spring.quartz.wait-for-jobs-to-complete-on-shutdown}), so no mail is cut in half.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RunningJobInterrupter implements SmartLifecycle {

	private final Scheduler scheduler;
	private volatile boolean running;

	@Override
	public void start() {
		running = true;
	}

	@Override
	public void stop() {
		running = false;
		try {
			for (final JobExecutionContext execution : scheduler.getCurrentlyExecutingJobs()) {
				log.info("shutdown: asking {} to stop after the current mail", execution.getJobDetail().getKey());
				scheduler.interrupt(execution.getFireInstanceId());
			}
		} catch (SchedulerException e) {
			log.warn("cannot interrupt running jobs: {}", e.getMessage());
		}
	}

	@Override
	public boolean isRunning() {
		return running;
	}
}
