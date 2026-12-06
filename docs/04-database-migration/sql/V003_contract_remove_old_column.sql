-- FUTURE CONTRACT MIGRATION — DO NOT APPLY DURING THE EXPAND PHASE.
--
-- Requires explicit DBA and change-management approval.
-- Preconditions:
-- 1. All legacy application versions are retired.
-- 2. No service reads or writes failure_reason.
-- 3. Backfill and data consistency checks have passed.
-- 4. A recoverable backup and rollback/recovery plan are confirmed.
-- 5. The application release using failure_details is stable.
--
-- This operation is destructive. Restoring the old column may require
-- a separately planned recovery and data restoration procedure.

DROP TRIGGER IF EXISTS trg_sync_payment_failure_reason_columns
    ON payments;

DROP FUNCTION IF EXISTS sync_payment_failure_reason_columns();

ALTER TABLE payments
    DROP COLUMN failure_reason;
