package com.sgh.mailfetcher.checkpoint;

import java.util.List;
import java.util.Optional;

/** Persists the position of each job folder, so a run continues after the last processed mail. */
public interface CheckpointStore {

	Optional<MailCheckpoint> find(String jobName, String folder);

	List<MailCheckpoint> findByJob(String jobName);

	void save(MailCheckpoint checkpoint);
}
