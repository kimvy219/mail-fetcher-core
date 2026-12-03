--liquibase formatted sql

--changeset mail-fetcher-core:002-mail-checkpoint
--comment: Last processed mail per job and folder. IF NOT EXISTS because databases created by the former XML changelog already have this table.

CREATE TABLE IF NOT EXISTS mail_checkpoint (
    job_name VARCHAR(100) NOT NULL,
    folder VARCHAR(255) NOT NULL,
    -- IMAP UIDVALIDITY; when it changes the UIDs of the folder were reset
    uid_validity BIGINT NOT NULL DEFAULT 0,
    -- IMAP UID (POP3: message number) of the last processed mail
    last_uid BIGINT NOT NULL DEFAULT 0,
    updated_at DATETIME(3) NOT NULL,
    PRIMARY KEY (job_name, folder)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
