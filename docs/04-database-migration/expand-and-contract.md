# Day 6 – Zero-Downtime Database Migration

## 1. Objective

Demonstrate an expand-and-contract database migration for the NovaPay
payments application.

The example renames the database column `failure_reason` to
`failure_details` while preserving compatibility with application
versions that still use the original column.

This is a locally tested migration demonstration, not a claim of
production zero-downtime availability.

## 2. Existing Schema

Before this migration, the payments table stored failure information
in:

- `failure_reason VARCHAR(255)`

The Java entity mapped its `failureReason` property to this column.

## 3. Expand Phase – Implemented

Flyway migration:

`V3__expand_failure_details_column.sql`

The migration performs three operations:

1. Adds a nullable `failure_details` column.
2. Backfills existing records from `failure_reason`.
3. Creates a PostgreSQL trigger to synchronize both columns.

The trigger supports both application write patterns:

- Legacy application writes to `failure_reason`.
- Updated application writes to `failure_details`.

Conflicting values supplied to both columns are rejected.

The original column is retained during this compatibility phase.

## 4. Application Compatibility – Implemented

The JPA entity now maps the existing Java property `failureReason`
to the new database column `failure_details`.

The Java property and external API contract remain unchanged.

The API continues to expose `failureReason`; no client-facing
JSON field rename is required.

## 5. Validation Evidence

Validation was performed using PostgreSQL 16 Testcontainers.

The integration tests verify:

- Fresh database migration through Flyway V1, V2 and V3.
- Migration of an existing V2 database containing payment data.
- Backfill of existing failure information into `failure_details`.
- Synchronization when legacy writes update `failure_reason`.
- Synchronization when updated writes change `failure_details`.
- API-level persistence of failure information in both columns.

Latest local validation:

- Unit tests: 45 passed.
- Integration tests: 14 passed.
- Total: 59 passed.
- Maven command: `mvn clean verify`.
- Result: BUILD SUCCESS.

## 6. Contract Phase – Deferred

The contract phase is intentionally not part of V3.

A future migration may:

1. Confirm that all older application versions are retired.
2. Confirm that no application reads or writes `failure_reason`.
3. Remove the compatibility trigger and trigger function.
4. Drop the old `failure_reason` column.

The old column must not be removed while legacy application versions
may still depend on it.

No V4 contract migration has been applied.

## 7. Rollback and Recovery Considerations

During the expand phase, the original column remains available.

An application rollback to a version that uses `failure_reason`
can therefore remain compatible with the expanded schema, provided
the compatibility trigger remains installed.

Do not manually drop either column or remove the trigger as part
of an application rollback.

Database schema rollback and application rollback must be planned
separately.

## 8. Scope and Limitations

Implemented and tested locally:

- Expand migration.
- Existing-data backfill.
- Bidirectional column synchronization.
- Updated JPA mapping.
- Database integration tests.

Not yet demonstrated:

- Simultaneous deployment of two real application versions.
- Production database rollout.
- Large-table migration lock and performance testing.
- Sustained-load validation during deployment.
- Contract migration and old-column removal.
- Measured production availability or zero-downtime guarantees.

## 9. Completion Status

The expand phase is implemented and locally validated.

The contract phase is deferred until legacy application compatibility
is no longer required.
