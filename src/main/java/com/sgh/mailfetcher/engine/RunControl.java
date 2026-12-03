package com.sgh.mailfetcher.engine;

/** Lets the caller stop a running job between two mails (Quartz interrupt, shutdown). */
@FunctionalInterface
public interface RunControl {

	RunControl NEVER_STOP = () -> false;

	boolean isStopRequested();
}
