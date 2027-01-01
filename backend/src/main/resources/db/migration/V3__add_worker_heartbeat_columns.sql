ALTER TABLE media_files
    ADD COLUMN IF NOT EXISTS processing_started_at TIMESTAMP,
    ADD COLUMN IF NOT EXISTS worker_last_heartbeat_at TIMESTAMP;