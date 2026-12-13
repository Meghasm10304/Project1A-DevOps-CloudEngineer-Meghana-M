# Day 6 – Zero-Downtime Database Migration

## 1. Objective

Demonstrate an expand-and-contract database migration for the NovaPay
payments application.

The example changes the database column `failure_reason` to
`failure_details` while preserving compatibility with application
versions that still use the original column.

This is a locally tested migration demonstration, not a production
zero-downtime guarantee.

## 2. Migration documentation

- Strategy: `expand-contract-strategy.md`
- Compatibility matrix: `compatibility-matrix.md`
- Operational runbook: `migration-runbook.md`
- SQL examples: `sql/`

## 3. Existing schema

Before the migration, the payments table stored failure information in:

- `failure_reason VARCHAR(255)`

The Java entity originally mapped its `failureReason` property to
this column.

## 4. Expand phase – Implemented

Flyway migration:

`app/src/main/resources/db/migration/V3__expand_failure_details_column.sql`

The migration:

1. Adds nullable `failure_details`.
2. Backfills existing records from `failure_reason`.
3. Creates a PostgreSQL trigger to synchronize both columns.

The trigger supports both application write patterns:

- Legacy application writes to `failure_reason`.
- Updated application writes to `failure_details`.

Conflicting values supplied to both columns are rejected.

The original column is retained during the compatibility phase.

## 5. Application compatibility – Implemented

The JPA entity maps the existing Java property `failureReason` to
the new database column `failure_details`.

The Java property and external API contract remain unchanged.

The API continues to expose `failureReason`; no client-facing JSON
field rename is required.

## 6. Backfill strategy

The implemented V3 migration performs a single SQL UPDATE to backfill
existing records.

For large production tables, a batched and throttled backfill should
be evaluated separately. An illustrative PostgreSQL procedure is
provided in `sql/V002_backfill_example.sql`.

The example is not a claim that large-table performance has been tested.

## 7. Contract phase – Deferred

The contract phase is intentionally not part of V3.

A future, separately approved migration may:

1. Confirm all older application versions are retired.
2. Confirm no application reads or writes `failure_reason`.
3. Remove the compatibility trigger and function.
4. Drop the old `failure_reason` column.

The destructive example is in `sql/V003_contract_remove_old_column.sql`.
It has not been applied.

## 8. Validation evidence

Validation was performed using PostgreSQL 16 Testcontainers.

Integration tests verify:

- Fresh database migration through Flyway V1, V2 and V3.
- Migration of an existing V2 database containing payment data.
- Backfill of existing failure information into `failure_details`.
- Synchronization when legacy writes update `failure_reason`.
- Synchronization when updated writes change `failure_details`.
- API-level persistence of failure information in both columns.

Latest recorded local validation:

- Unit tests: 45 passed.
- Integration tests: 14 passed.
- Total: 59 passed.
- Maven command: `mvn clean verify`.
- Result: BUILD SUCCESS.

## 9. Governance, monitoring and rollback

The operational requirements are documented in `migration-runbook.md`.

Key controls include:

- DBA and change-management approval.
- Recoverable backup and restore planning.
- Query latency, database health and replication monitoring.
- Pause and alert the DBA if migration-related query latency increases
  by more than 20% against the agreed baseline.
- Separate rollback procedures for expand, migration and contract phases.

## 10. Tooling considerations

pgroll is identified as a candidate PostgreSQL migration tool for
future evaluation. It has not been implemented or validated.

gh-ost and pt-online-schema-change are primarily MySQL-oriented tools.

## 11. Scope and limitations

Implemented and locally tested:

- Expand migration.
- Existing-data backfill.
- Bidirectional column synchronization.
- Updated JPA mapping.
- Database integration tests.

Not yet demonstrated:

- Simultaneous deployment of two independent application versions.
- Production database rollout.
- Large-table batched migration performance and throttling.
- Measured latency-abort exercise.
- Production backup and restore.
- pgroll execution.
- Contract migration and old-column removal.
- Sustained-load validation or measured production availability.

## 12. Completion status

The expand phase is implemented and locally validated.

The migration strategy, compatibility matrix, SQL reference examples
and operational runbook are documented.

The contract phase remains deferred until legacy application
compatibility is no longer required and explicit approval is obtained.

## AI Assistance and Attribution

AI tools assisted with technical research, documentation drafting,
troubleshooting and review. The learner is responsible for the
design decisions, implementation, execution, validation and
understanding of the work presented here. All implementation
claims are subject to the evidence and limitations documented
in this repository.
