package com.sgh.mailfetcher.engine;

/** No job with this name is configured. */
public class JobNotFoundException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public JobNotFoundException(final String jobName) {
		super("mail job '" + jobName + "' is not configured");
	}
}
