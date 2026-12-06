-- ILLUSTRATIVE REFERENCE ONLY.
-- The actual implemented Flyway migration is V3__expand_failure_details_column.sql.
-- Additive change: retain the old column for legacy application compatibility.

ALTER TABLE payments
    ADD COLUMN IF NOT EXISTS failure_details VARCHAR(255);
