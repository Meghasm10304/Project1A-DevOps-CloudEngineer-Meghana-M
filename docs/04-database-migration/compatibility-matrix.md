# NovaPay Database Migration Compatibility Matrix

## Application and schema versions

- App V(N-1): legacy application using `failure_reason`.
- App V(N): updated application using `failure_details`.
- Old schema: only `failure_reason` exists.
- Expanded schema: both columns exist, with compatibility synchronization.
- Backfilled schema: both columns exist, existing data has been copied, and synchronization remains active.
- Contracted schema: only `failure_details` remains.

## Compatibility matrix

| Application version | Old schema | Expanded schema | Backfilled schema | Contracted schema |
|---|---|---|---|---|
| App V(N-1) | Compatible | Compatible | Compatible | Incompatible |
| App V(N) | Incompatible | Conditionally compatible | Compatible | Compatible |

### Explanation

1. App V(N-1) works with the old schema because it reads and writes `failure_reason`.
2. App V(N-1) remains compatible with the expanded and backfilled schemas while the synchronization trigger is installed.
3. App V(N) cannot use the old schema because `failure_details` does not exist.
4. App V(N) may technically start against the expanded schema, but existing records must be backfilled and verified before it is relied upon for normal reads.
5. Both versions can coexist against the backfilled schema while synchronization remains active.
6. App V(N-1) cannot work after the old column is removed.

## Safe promotion sequence

1. Confirm a recoverable database backup and migration approval.
2. Apply the additive schema change.
3. Backfill existing rows and verify data consistency.
4. Enable and verify compatibility synchronization.
5. Deploy App V(N) while retaining compatibility for App V(N-1).
6. Confirm all application instances use the new column.
7. Monitor errors, query latency and database health.
8. Obtain explicit DBA/change approval before the contract phase.
9. Remove the old column only after legacy application usage has ended.

## Important safeguards

- Do not perform the contract phase while any legacy application may access `failure_reason`.
- Do not treat a successful schema migration as proof that every application version is compatible.
- Keep application rollback and database recovery as separate procedures.
- The matrix describes the intended compatibility model; simultaneous deployment of two independent application versions has not yet been demonstrated in the local project.

## AI Assistance and Attribution

AI tools assisted with technical research, documentation drafting,
troubleshooting and review. The learner is responsible for the
design decisions, implementation, execution, validation and
understanding of the work presented here. All implementation
claims are subject to the evidence and limitations documented
in this repository.
