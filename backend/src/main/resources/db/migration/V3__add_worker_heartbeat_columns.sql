ALTER TABLE media_files
    ADD COLUMN processing_started_at TIMESTAMP,
    ADD COLUMN worker_last_heartbeat_at TIMESTAMP;