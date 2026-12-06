-- Day 6: Expand phase of the failure_reason -> failure_details migration.
-- Keep the original column for compatibility with older application versions.

ALTER TABLE payments
    ADD COLUMN failure_details VARCHAR(255);

-- Backfill existing records before enabling the compatibility trigger.
UPDATE payments
SET failure_details = failure_reason
WHERE failure_details IS DISTINCT FROM failure_reason;

-- Synchronize the old and new columns for both application versions.
CREATE OR REPLACE FUNCTION sync_payment_failure_reason_columns()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    old_column_changed BOOLEAN;
    new_column_changed BOOLEAN;
BEGIN
    IF TG_OP = 'INSERT' THEN
        IF NEW.failure_reason IS NOT NULL
           AND NEW.failure_details IS NOT NULL
           AND NEW.failure_reason IS DISTINCT FROM NEW.failure_details THEN
            RAISE EXCEPTION
                'Conflicting values for failure_reason and failure_details';
        END IF;

        IF NEW.failure_details IS NULL THEN
            NEW.failure_details := NEW.failure_reason;
        ELSE
            NEW.failure_reason := NEW.failure_details;
        END IF;

        RETURN NEW;
    END IF;

    old_column_changed :=
        NEW.failure_reason IS DISTINCT FROM OLD.failure_reason;

    new_column_changed :=
        NEW.failure_details IS DISTINCT FROM OLD.failure_details;

    IF old_column_changed AND new_column_changed THEN
        IF NEW.failure_reason IS DISTINCT FROM NEW.failure_details THEN
            RAISE EXCEPTION
                'Conflicting updates to failure_reason and failure_details';
        END IF;
    ELSIF old_column_changed THEN
        NEW.failure_details := NEW.failure_reason;
    ELSIF new_column_changed THEN
        NEW.failure_reason := NEW.failure_details;
    END IF;

    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_sync_payment_failure_reason_columns
BEFORE INSERT OR UPDATE OF failure_reason, failure_details
ON payments
FOR EACH ROW
EXECUTE FUNCTION sync_payment_failure_reason_columns();
