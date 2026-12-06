# Stage 5: Integration & Contract Testing

## Objective
Verify that the application integrates correctly with its database and that API changes do not break dependent services.

## Tools
| Tool | Purpose |
|---|---|
| Maven + JUnit | Run unit and integration tests |
| Testcontainers + PostgreSQL | Provide an isolated PostgreSQL integration-test database |
| GitHub Actions | Run validation and retain test reports |
| Pact (planned) | Consumer-driven API contract testing; not currently implemented |

**Why these tools?** Maven, JUnit and Testcontainers are used by the current application test suite to validate the API and PostgreSQL migrations. Pact is retained as a planned extension for consumer-driven contract verification.

## Inputs
- Application source code and Git commit SHA.
- Application configuration and API specifications.
- PostgreSQL database configuration and migration scripts.
- Planned extension: consumer and provider Pact contract files, when contract testing is implemented.
- Agreed API performance baseline and test configuration.

## Process
1. Run `mvn -B -ntp clean verify` in the application build.
2. Execute unit tests and PostgreSQL Testcontainers integration tests.
3. Validate database migrations against the PostgreSQL test database.
4. Generate Surefire/Failsafe and JaCoCo reports.
5. Upload test and coverage reports as CI artifacts.

Planned extensions: Pact consumer/provider verification and an agreed API performance baseline; neither is currently implemented.


## Quality Gates
- All required integration tests must pass.
- Consumer and provider contracts must match.
- Database operations and migrations must succeed.
- API changes must remain backward-compatible.
- API response time and throughput must remain within the approved performance baseline.
- Any agreed latency or error-rate threshold breach must block pipeline progression.
- Performance thresholds must be documented before the test execution.

## Failure Handling
- Integration or database failure: inspect logs and correct the issue.
- Contract mismatch: resolve the API incompatibility.
- Transient environment failure: allow one retry.
- Persistent failure: block pipeline progression.

## Retry and Skip Logic
- Retry transient database or test-environment startup failures once.
- Do not retry confirmed integration or contract-test failures without correcting the cause.
- Do not skip mandatory database integration tests for application changes.
- Run Pact verification whenever a consumer or provider API contract changes.
- Block release progression if required contract evidence is unavailable.

## Output
- Unit and PostgreSQL integration-test results.
- Surefire and Failsafe JUnit reports.
- JaCoCo coverage report.
- Database migration integration-test results.
- Pact verification results only after Pact is implemented.

## Implementation Status

- Integration tests run inside Maven `clean verify` in the `build-test` job; they are not a separate post-scan GitHub Actions job.
- PostgreSQL Testcontainers 1.21.4 with PostgreSQL 16 is used for database-backed tests.
- The latest GitHub Actions Run #22 (`47675695792`) contains 45 unit tests and 15 PostgreSQL integration tests; all 60 passed. The additional integration coverage includes NULL synchronization and rejection of conflicting dual-column writes.
- Surefire/Failsafe reports and JaCoCo output are uploaded by the workflow.
- Pact consumer/provider verification and a performance-baseline gate are not implemented.

## SLA
Design target: approximately 5 minutes, depending on test and environment startup time. This is not a measured or enforced CI SLA.

## Audit Evidence
Git SHA, Surefire and Failsafe reports, JaCoCo report, database migration test results, workflow run ID, and timestamps. Pact verification evidence will be added if contract testing is implemented.
