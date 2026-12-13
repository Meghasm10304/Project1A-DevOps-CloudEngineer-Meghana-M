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

### Illustrative starting profile (not a production tuning claim)

The example procedure defaults to 500 rows per batch and a 100 ms pause.
These are demonstration defaults only. Start with a small batch in a
representative non-production environment, record rows/second, transaction
duration, lock waits, CPU, I/O, query latency and replication lag, then
increase gradually only while the agreed service guardrails remain healthy.
Reduce the batch or increase the pause when latency or lock pressure rises.
The example is single-worker and deliberately does not use `SKIP LOCKED`;
a worker that skips temporarily locked rows could otherwise report no work
while mismatches remain. A separate final consistency query is mandatory.

The example uses a bounded update, an `IS DISTINCT FROM` predicate and
independent batch commits. The predicate makes retries idempotent: completed
rows are not rewritten. `IS DISTINCT FROM` also handles NULL transitions.
The procedure must be invoked by a top-level `CALL`, not inside a caller
transaction, because it commits between batches. The sample's `ctid` is
used only to identify rows within one statement; it is not a durable cursor
or a progress checkpoint. For resumable production work, persist a stable
key-range/checkpoint and record batch outcomes.

See `sql/V002_backfill_example.sql` for the illustrative PostgreSQL example.

## 5. ACID and data-integrity considerations

- **Atomicity:** Each backfill batch commits independently. A failed batch
  rolls back as a unit; previously committed batches remain complete and
  can be safely revisited by the idempotent predicate.
- **Consistency:** The compatibility trigger keeps both columns aligned
  for supported legacy and updated writes. Conflicting dual writes are
  rejected rather than silently choosing a value.
- **Isolation:** PostgreSQL row locks protect rows being updated. Keep
  batches bounded, monitor lock waits and avoid holding one transaction
  open for the entire table.
- **Durability:** A successful batch commit is durable under the database's
  configured durability and recovery settings. Backup/PITR readiness and
  restore verification remain operational prerequisites, not properties
  provided by the migration SQL itself.

Do not disable constraints or triggers as a shortcut during the migration.
The backfill and application writes must preserve the same data invariants.

## 6. Governance and rollback

The migration requires a reviewed change plan, a recoverable backup
or approved recovery mechanism, monitoring and a named DBA.

If migration-related query latency increases by more than 20% against
the agreed baseline, pause the backfill and alert the DBA.

Application rollback is safest before the contract phase, while the
old column and compatibility trigger remain available.

After contract, a legacy application rollback is not safe without
a separate database recovery plan.

See `migration-runbook.md` for operational procedures.

## 7. Online migration tool selection

| Tool | Database fit | Decision for NovaPay |
|---|---|---|
| pgroll | PostgreSQL online schema migration | Candidate for a controlled proof of concept; not installed, configured or validated in this repository |
| gh-ost | MySQL online schema migration | Not selected; it is not a PostgreSQL migration tool |
| pt-online-schema-change | MySQL online schema change | Not selected; it is not a PostgreSQL migration tool |
| Native PostgreSQL DDL + expand-contract | PostgreSQL | Current demonstration approach; operational impact still depends on the exact DDL, table size, indexes, locks and PostgreSQL version |

Before adopting pgroll, the DBA must verify the supported PostgreSQL version,
DDL operation compatibility, migration lifecycle, application compatibility,
permissions, observability, failure recovery and rollback behaviour against
the exact production schema. Run a disposable-database proof of concept and
measure lock duration and query impact. Do not treat tool selection or a
configuration example as evidence of a successful production migration.

## 8. PostgreSQL tooling

pgroll is a candidate for evaluating PostgreSQL online schema changes.
It has not been implemented or validated in this project.

gh-ost and pt-online-schema-change are primarily MySQL-oriented tools
and should not be presented as PostgreSQL migration tools.

## 9. Implementation status

| Capability | Status |
|---|---|
| Add nullable replacement column | Implemented in V3 |
| Existing-data backfill | Implemented in V3 |
| Bidirectional compatibility trigger | Implemented in V3 |
| Updated JPA column mapping | Implemented |
| Existing-schema migration test | Implemented |
| SQL compatibility tests | Implemented |
| Standalone compatibility matrix | Documented |
| Illustrative batched backfill | Documented as SQL example; not load-tested |
| DBA governance and rollback runbook | Documented |
| Large-table performance validation | Not demonstrated |
| Two independent application versions running together | Not demonstrated |
| pgroll execution | Not implemented |
| Contract migration execution | Deferred |

## 10. Acceptance criteria

- Expand, migrate and contract are separate phases.
- The old column remains available during compatibility.
- Existing data is copied and validated.
- Backfill guidance includes idempotency, batching and throttling.
- App V(N-1) and App V(N) compatibility is documented.
- Contract is a separate approval-gated operation.
- Rollback and recovery differ by migration phase.
- The latency abort threshold is documented.
- Implemented capabilities are distinguished from planned or untested work.

## AI Assistance and Attribution

AI tools assisted with technical research, documentation drafting,
troubleshooting and review. The learner is responsible for the
design decisions, implementation, execution, validation and
understanding of the work presented here. All implementation
claims are subject to the evidence and limitations documented
in this repository.
