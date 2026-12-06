-- ILLUSTRATIVE PostgreSQL batch-backfill procedure.
--
-- Preconditions:
-- 1. The nullable failure_details column already exists.
-- 2. The compatibility trigger is installed and verified.
-- 3. The migration has been approved and a recovery plan exists.
--
-- Run this using psql with CALL executed outside an explicit transaction.
-- Tune batch size and pause duration only after measuring database behaviour.
-- This is NOT the production Flyway V3 migration and has NOT been run at 100M rows.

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
        -- Select a bounded, deterministic batch. This example is intentionally
        -- single-worker: UPDATE acquires row locks and waits rather than silently
        -- skipping locked rows and reporting a false "complete" result.
        UPDATE payments AS p
        SET failure_details = p.failure_reason
        WHERE p.ctid IN (
            SELECT candidate.ctid
            FROM payments AS candidate
            WHERE candidate.failure_details
                  IS DISTINCT FROM candidate.failure_reason
            ORDER BY candidate.id
            LIMIT p_batch_size
            FOR UPDATE
        );

        GET DIAGNOSTICS v_rows = ROW_COUNT;

        RAISE NOTICE 'Backfill batch updated % rows', v_rows;

        -- A procedure may commit between batches when CALL is top-level.
        -- Each batch is its own transaction; do not wrap CALL in BEGIN/COMMIT.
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

-- Validate before removing the temporary procedure:
-- SELECT count(*) FROM payments
-- WHERE failure_details IS DISTINCT FROM failure_reason;

DROP PROCEDURE backfill_payment_failure_details(INTEGER, DOUBLE PRECISION);
