-- Spring Batch 6 renames BATCH_JOB_SEQ to BATCH_JOB_INSTANCE_SEQ.
-- Safe for environments already on the new name (e.g. fresh Batch 6 schema init).
DO $$
BEGIN
  IF EXISTS (
    SELECT 1 FROM pg_class c
    JOIN pg_namespace n ON n.oid = c.relnamespace
    WHERE c.relkind = 'S' AND c.relname = 'batch_job_seq'
  ) AND NOT EXISTS (
    SELECT 1 FROM pg_class c
    JOIN pg_namespace n ON n.oid = c.relnamespace
    WHERE c.relkind = 'S' AND c.relname = 'batch_job_instance_seq'
  ) THEN
    ALTER SEQUENCE BATCH_JOB_SEQ RENAME TO BATCH_JOB_INSTANCE_SEQ;
  END IF;
END $$;
