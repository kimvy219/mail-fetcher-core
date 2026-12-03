package com.sgh.mailfetcher.checkpoint;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import lombok.RequiredArgsConstructor;

/**
 * Checkpoints in table {@code mail_checkpoint}. Update-then-insert keeps the SQL portable (MySQL, H2); a job runs
 * on one node at a time ({@code @DisallowConcurrentExecution} + Quartz cluster lock), so there is no race.
 */
@Repository
@RequiredArgsConstructor
public class JdbcCheckpointStore implements CheckpointStore {

	private static final String COLUMNS = "job_name, folder, uid_validity, last_uid, updated_at";

	private final JdbcClient jdbc;

	@Override
	public Optional<MailCheckpoint> find(final String jobName, final String folder) {
		return jdbc.sql("SELECT " + COLUMNS + " FROM mail_checkpoint WHERE job_name = :job AND folder = :folder")
				.param("job", jobName)
				.param("folder", folder)
				.query(JdbcCheckpointStore::map)
				.optional();
	}

	@Override
	public List<MailCheckpoint> findByJob(final String jobName) {
		return jdbc.sql("SELECT " + COLUMNS + " FROM mail_checkpoint WHERE job_name = :job ORDER BY folder")
				.param("job", jobName)
				.query(JdbcCheckpointStore::map)
				.list();
	}

	@Override
	public void save(final MailCheckpoint checkpoint) {
		final int updated = jdbc.sql("UPDATE mail_checkpoint SET uid_validity = :validity, last_uid = :uid, "
						+ "updated_at = :updatedAt WHERE job_name = :job AND folder = :folder")
				.param("validity", checkpoint.getUidValidity())
				.param("uid", checkpoint.getLastUid())
				.param("updatedAt", Timestamp.from(checkpoint.getUpdatedAt()))
				.param("job", checkpoint.getJobName())
				.param("folder", checkpoint.getFolder())
				.update();
		if (updated == 0) {
			jdbc.sql("INSERT INTO mail_checkpoint (" + COLUMNS + ") "
							+ "VALUES (:job, :folder, :validity, :uid, :updatedAt)")
					.param("job", checkpoint.getJobName())
					.param("folder", checkpoint.getFolder())
					.param("validity", checkpoint.getUidValidity())
					.param("uid", checkpoint.getLastUid())
					.param("updatedAt", Timestamp.from(checkpoint.getUpdatedAt()))
					.update();
		}
	}

	private static MailCheckpoint map(final ResultSet rs, final int row) throws SQLException {
		return MailCheckpoint.builder()
				.jobName(rs.getString("job_name"))
				.folder(rs.getString("folder"))
				.uidValidity(rs.getLong("uid_validity"))
				.lastUid(rs.getLong("last_uid"))
				.updatedAt(rs.getTimestamp("updated_at").toInstant())
				.build();
	}
}
