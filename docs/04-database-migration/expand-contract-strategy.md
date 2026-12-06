# NovaPay Expand-and-Contract Migration Strategy

## 1. Objective

Safely evolve the NovaPay PostgreSQL payments schema while allowing
compatible application versions to coexist during a migration.

This strategy uses the example change:

`failure_reason` → `failure_details`

The project demonstrates the expand phase locally. It does not claim
a production zero-downtime rollout.

## 2. Migration phases

### Phase A — EXPAND

Purpose: Add the new schema structure without breaking the old application.

Actions:

- Add nullable `failure_details`.
- Retain `failure_reason`.
- Install a compatibility trigger to synchronize both columns.
- Verify legacy and updated write patterns.
- Keep the existing application contract unchanged until the new schema
  is ready.

Implemented in this project:

`app/src/main/resources/db/migration/V3__expand_failure_details_column.sql`

### Phase B — MIGRATE

Purpose: Move existing data into the new structure and verify consistency.

Actions:

- Backfill existing records from `failure_reason` to `failure_details`.
- For large tables, use small repeatable batches.
- Make the backfill idempotent.
- Tune batch size and throttling based on observed database load.
- Record progress and affected-row counts.
- Validate row counts and old/new values.
- Monitor query latency, locks and replication lag.

The current V3 migration uses a single SQL UPDATE for the local
demonstration. The separate SQL example illustrates a batched approach.
Large-table batch performance has not been tested.

### Phase C — CONTRACT

Purpose: Remove the old schema only after it is no longer required.

Prerequisites:

- All application instances use `failure_details`.
- No service reads or writes `failure_reason`.
- Legacy application versions cannot be reintroduced through rollback.
- Data consistency checks pass.
- Database recovery arrangements are confirmed.
- Explicit DBA and change-management approval is recorded.

Actions:

- Remove the compatibility trigger and function.
- Drop `failure_reason` in a separate reviewed migration.
- Verify application and database health after the change.

The contract phase is deferred and has not been applied in this project.

## 3. Application compatibility

App V(N-1) uses `failure_reason`.

App V(N) uses `failure_details`.

Both versions are intended to coexist against the expanded and backfilled
schema while the compatibility trigger is active.

Refer to `compatibility-matrix.md` for the schema compatibility matrix.

The current integration tests simulate legacy and updated SQL writes.
They do not represent two independently deployed application binaries.

## 4. Backfill safety

A production-oriented backfill should:

- Process a limited number of rows per batch.
- Commit batches independently.
- Avoid repeatedly updating already-migrated rows.
- Support safe retries.
- Pause between batches when database load requires it.
- Record progress and validate the final result.

Batch size and pause duration must be selected through measurement,
not assumed to be universally safe.

See `sql/V002_backfill_example.sql` for an illustrative PostgreSQL example.

## 5. Governance and rollback

The migration requires a reviewed change plan, a recoverable backup
or approved recovery mechanism, monitoring and a named DBA.

If migration-related query latency increases by more than 20% against
the agreed baseline, pause the backfill and alert the DBA.

Application rollback is safest before the contract phase, while the
old column and compatibility trigger remain available.

After contract, a legacy application rollback is not safe without
a separate database recovery plan.

See `migration-runbook.md` for operational procedures.

## 6. PostgreSQL tooling

pgroll is a candidate for evaluating PostgreSQL online schema changes.
It has not been implemented or validated in this project.

gh-ost and pt-online-schema-change are primarily MySQL-oriented tools
and should not be presented as PostgreSQL migration tools.

## 7. Implementation status

| Capability | Status |
|---|---|
| Add nullable replacement column | Implemented in V3 |
| Existing-data backfill | Implemented in V3 |
| Bidirectional compatibility trigger | Implemented in V3 |
| Updated JPA column mapping | Implemented |
| Existing-schema migration test | Implemented |
| SQL compatibility tests | Implemented |
| Standalone compatibility matrix | Documented |
| Illustrative batched backfill | Documented as SQL example |
| DBA governance and rollback runbook | Documented |
| Large-table performance validation | Not demonstrated |
| Two independent application versions running together | Not demonstrated |
| pgroll execution | Not implemented |
| Contract migration execution | Deferred |

## 8. Acceptance criteria

- Expand, migrate and contract are separate phases.
- The old column remains available during compatibility.
- Existing data is copied and validated.
- Backfill guidance includes idempotency, batching and throttling.
- App V(N-1) and App V(N) compatibility is documented.
- Contract is a separate approval-gated operation.
- Rollback and recovery differ by migration phase.
- The latency abort threshold is documented.
- Implemented capabilities are distinguished from planned or untested work.
