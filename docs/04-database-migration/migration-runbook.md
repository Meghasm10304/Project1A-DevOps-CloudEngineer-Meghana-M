# NovaPay PostgreSQL Migration Runbook

## 1. Purpose and scope

This runbook describes the operational controls for an expand-and-contract
migration of the `payments.failure_reason` column to
`payments.failure_details`.

The current project demonstrates the expand phase locally with PostgreSQL 16
and Testcontainers. This runbook is an operational reference, not evidence
of a production rollout.

## 2. Roles and governance

| Role | Responsibility |
|---|---|
| Application engineer | Prepare application changes, tests and deployment plan |
| DBA | Review SQL, database health, backup and recovery readiness |
| Change approver | Approve the migration window and contract phase |
| Operations team | Monitor service and database health during rollout |

The contract phase requires explicit DBA and change-management approval.
A code review or successful CI run alone is not authorization to remove data
structures.

## 3. Pre-migration checklist

- [ ] Confirm the target database and schema.
- [ ] Review the migration SQL and application compatibility matrix.
- [ ] Confirm a recent recoverable backup or an approved recovery mechanism.
- [ ] Confirm restore procedures and responsible personnel.
- [ ] Record the current application versions and database schema version.
- [ ] Check available disk space, database connections and replication health.
- [ ] Record baseline query latency and error rates.
- [ ] Confirm the migration window and escalation contacts.
- [ ] Obtain required DBA and change approval.
- [ ] Confirm that no credentials or real customer data are included in evidence.

## 4. Expand phase

1. Add the new nullable `failure_details` column.
2. Retain `failure_reason`; do not rename or drop it.
3. Install and verify the compatibility synchronization mechanism.
4. Confirm that legacy writes to `failure_reason` are reflected in
   `failure_details`.
5. Confirm that updated writes to `failure_details` are reflected in
   `failure_reason`.
6. Verify schema state and representative records before application rollout.

The expand phase must preserve compatibility with the legacy application.

## 5. Backfill phase

For large tables, use small, repeatable batches rather than one
unbounded update.

Operational controls:

- Make each batch idempotent so rerunning it does not corrupt completed work.
- Tune batch size based on measured database behaviour.
- Add a pause between batches when necessary to reduce database pressure.
- Keep transactions short and observe lock contention.
- Record batch progress and affected-row counts.
- Monitor replication lag where replication is used.
- Validate row counts and compare old/new column values.
- Stop and investigate unexpected data mismatches or rising database errors.

The example batch size in `sql/V002_backfill_example.sql` is illustrative.
It is a single-worker procedure: it locks each selected batch with
`FOR UPDATE`, commits each batch independently, and waits rather than
silently skipping locked rows. Invoke it with a top-level `CALL` outside
an explicit transaction; PostgreSQL procedure transaction control cannot
commit when the call is wrapped in a caller transaction.

The `IS DISTINCT FROM` predicate makes completed rows safe to revisit and
handles NULL values. The example uses `ctid` only within each update
statement, not as a persistent checkpoint. A production implementation
should persist progress using a stable key/checkpoint, capture per-batch
metrics and errors, and perform a final mismatch query. The example is
not multi-worker and has not been load-tested.

Start with a small batch in a representative non-production environment.
Record rows per second, transaction duration, lock waits, CPU, I/O, query
latency and replication lag. Increase batch size gradually only while
service guardrails remain healthy; otherwise reduce the batch or increase
the pause. The 500-row/100 ms defaults are demonstration values, not
production recommendations.

## 6. ACID and transaction boundaries

- **Atomicity:** Each batch is one transaction. A failed batch rolls back,
  while earlier committed batches remain complete and can be revisited safely.
- **Consistency:** The trigger synchronizes both columns for supported
  legacy/new writes and rejects conflicting dual writes.
- **Isolation:** Row locks protect the selected batch. Keep transactions
  short and monitor lock waits; do not disable the compatibility trigger
  during the backfill.
- **Durability:** Batch commits rely on the database's configured durability
  and recovery settings. Backup/PITR and restore verification must be
  established separately.

## 7. Monitoring and abort criteria

Monitor throughout the migration:

- Query latency and transaction duration.
- Database CPU, memory and storage pressure.
- Lock waits and long-running transactions.
- Application error rate and failed requests.
- Connection pool saturation.
- Replication lag, if applicable.
- Backfill progress and data consistency.

**Abort threshold:** If migration-related query latency increases by more
than 20% against the agreed baseline, pause the backfill and alert the DBA.

Also pause if there is unexpected data inconsistency, sustained database
errors, severe lock contention, resource exhaustion or unacceptable
replication lag.

Resume only after the DBA reviews the cause and approves continuation.

## 8. Application compatibility and promotion

1. Keep the old column and compatibility trigger during the transition.
2. Deploy the application version that uses `failure_details`.
3. Verify application health and database operations.
4. Confirm that all application instances and dependent services have moved
   away from the old column.
5. Retain compatibility until the legacy version is no longer able to run.
6. Verify data consistency before considering contract.

The compatibility matrix is in `compatibility-matrix.md`.

The current local project tests SQL write compatibility. It does not yet
demonstrate a live rolling deployment of two independent application versions.

## 9. Contract phase — approval required

The contract phase is destructive and must be a separate, explicitly
approved change.

Before proceeding:

- [ ] Confirm no application or service reads `failure_reason`.
- [ ] Confirm no legacy application instance can be rolled back into service.
- [ ] Verify all required data exists in `failure_details`.
- [ ] Review application and database monitoring results.
- [ ] Confirm a recoverable backup and recovery plan.
- [ ] Obtain recorded DBA and change-management approval.
- [ ] Schedule and communicate the contract change.

Only then may a separately reviewed contract migration remove the old
trigger, function and column.

The example in `sql/V003_contract_remove_old_column.sql` is not an
approved or applied migration.

## 10. Rollback and recovery by phase

### Before expand

No schema change has been applied. Stop the change and retain the existing
application and database state.

### After expand, before application rollout

The old column remains available. Stop further rollout, investigate the
issue and retain the expanded schema unless the DBA approves a separate
recovery action.

### During application rollout or backfill

Pause the backfill and stop further application promotion. If necessary,
roll the application back to the legacy version while the old column and
compatibility trigger remain intact. Verify database consistency and
application health before resuming normal operations.

Do not manually remove the trigger or either column during rollback.

### After contract

The old column has been removed. A simple application rollback to a version
that requires `failure_reason` is no longer safe.

Recovery may require restoring from backup or executing a separately
reviewed forward-recovery migration. The DBA must lead this recovery.

## 11. PostgreSQL migration tooling

pgroll is a candidate tool to evaluate for PostgreSQL online schema
migrations. Its suitability must be assessed against the exact schema change,
PostgreSQL version, operational requirements and recovery plan.

gh-ost and pt-online-schema-change are primarily MySQL-oriented tools;
they are not interchangeable PostgreSQL migration tools.

The NovaPay project has not implemented or validated pgroll.

## 12. Post-migration verification

- [ ] Confirm the expected schema version.
- [ ] Verify old/new column consistency during the compatibility phase.
- [ ] Verify representative payment records.
- [ ] Confirm application health and successful database operations.
- [ ] Review latency, error rates, locks and replication lag.
- [ ] Record migration results, approvals and outstanding risks.
- [ ] Retain sanitized audit evidence.

## 13. Current project evidence and limitations

Implemented and locally tested:

- Additive V3 migration.
- Existing-data backfill.
- Bidirectional compatibility trigger.
- Updated application entity mapping.
- PostgreSQL Testcontainers integration tests.

Not yet demonstrated:

- Production database backup and restore.
- Production DBA approval workflow.
- Large-table throttled backfill under load.
- Measured latency-abort exercise.
- pgroll execution.
- Two independent application versions deployed simultaneously.
- Contract migration execution.
- Production availability or zero-downtime guarantees.

## AI Assistance and Attribution

AI tools assisted with technical research, documentation drafting,
troubleshooting and review. The learner is responsible for the
design decisions, implementation, execution, validation and
understanding of the work presented here. All implementation
claims are subject to the evidence and limitations documented
in this repository.
