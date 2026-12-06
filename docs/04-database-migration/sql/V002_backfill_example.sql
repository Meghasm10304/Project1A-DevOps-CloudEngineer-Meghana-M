-- ILLUSTRATIVE PostgreSQL batch-backfill procedure.
--
-- Preconditions:
-- 1. The nullable failure_details column already exists.
-- 2. The migration has been approved.
-- 3. A baseline backup/recovery plan exists.
--
-- Run this using psql with CALL executed outside an explicit transaction.
-- Tune batch size and pause duration after measuring database behaviour.
-- This example is not the production Flyway V3 migration.

CREATE OR REPLACE PROCEDURE backfill_payment_failure_details(
    p_batch_size INTEGER DEFAULT 500,
    p_pause_seconds DOUBLE PRECISION DEFAULT 0.1
)
LANGUAGE plpgsql
AS $$
DECLARE
    v_rows INTEGER;
BEGIN
    IF p_batch_size <= 0 OR p_pause_seconds < 0 THEN
        RAISE EXCEPTION 'Invalid batch size or pause duration';
    END IF;

    LOOP
        UPDATE payments AS p
        SET failure_details = p.failure_reason
        WHERE p.ctid IN (
            SELECT candidate.ctid
            FROM payments AS candidate
            WHERE candidate.failure_details
                  IS DISTINCT FROM candidate.failure_reason
            LIMIT p_batch_size
        );

        GET DIAGNOSTICS v_rows = ROW_COUNT;

        RAISE NOTICE 'Backfill batch updated % rows', v_rows;

        -- Commit each batch so locks are not held for the entire backfill.
        COMMIT;

        EXIT WHEN v_rows = 0;

        -- Throttle between batches to reduce database pressure.
        PERFORM pg_sleep(p_pause_seconds);
    END LOOP;

    RAISE NOTICE 'Backfill completed';
END;
$$;

-- Execute as a top-level CALL, not inside BEGIN/COMMIT:
CALL backfill_payment_failure_details(500, 0.1);

-- Remove the temporary procedure after successful validation.
DROP PROCEDURE backfill_payment_failure_details(INTEGER, DOUBLE PRECISION);
