package com.sgh.mailfetcher.processor;

/** Result category of one mail; the core decides archive folder and notification from it. */
public enum ProcessingOutcome {
	/** processed; archived in the succeed folder */
	SUCCEEDED,
	/** business rejection with a reject code; bounce to the sender, archived in the business folder */
	REJECTED,
	/** error while processing; technical alert, archived in the technical folder */
	FAILED,
	/** intentionally not processed; the mail stays where it is */
	SKIPPED
}
