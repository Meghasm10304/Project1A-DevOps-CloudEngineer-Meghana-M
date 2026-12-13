# Stage 5: Integration & Contract Testing

## Objective

Verify that the application integrates correctly with its database and that API changes do not break dependent services.

## Tools

| Tool | Purpose |
|---|---|
| Maven + JUnit | Run unit and integration tests |
| Testcontainers + PostgreSQL | Provide an isolated PostgreSQL integration-test database |
| Pact 4.7.7 | Consumer-driven API contract testing |
| GitHub Actions | Automate validation and retain test reports |

**Why these tools?** Maven, JUnit and Testcontainers validate application behaviour and PostgreSQL migrations. Pact verifies consumer/provider API contract compatibility.

## Inputs

- Application source code and Git commit SHA.
- Application configuration and API specifications.
- PostgreSQL database configuration and migration scripts.
- Pact consumer and provider contract files.
- Test and coverage configuration.

## Process

1. Run `mvn -B -ntp clean verify` in the application build.
2. Execute unit tests and PostgreSQL Testcontainers integration tests.
3. Validate database migrations against the PostgreSQL test database.
4. Execute Pact consumer/provider contract verification.
5. Generate Surefire/Failsafe and JaCoCo reports.
6. Upload test and coverage reports as CI artifacts.

## Quality Gates

- All required unit and integration tests must pass.
- Consumer and provider contracts must match.
- Database operations and migrations must succeed.
- API changes must remain backward-compatible.
- Performance thresholds must be documented before any performance gate is enforced.

An agreed API performance-baseline gate is not currently implemented.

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
- Pact consumer/provider verification results.

## Implementation Status

- Integration tests run inside Maven `clean verify` in the `build-test` job; they are not a separate post-scan GitHub Actions job.
- PostgreSQL Testcontainers 1.21.4 with PostgreSQL 16 is used for database-backed tests.
- Pact 4.7.7 consumer/provider contract verification is implemented and passed CI validation.
- A recorded local targeted Maven verification completed successfully: 54 unit tests and 18 integration tests passed, with no failures or errors. The latest GitHub Actions Run #55 separately passed 58 unit tests and 19 integration tests.
- GitHub Actions Run #55 (`48624148071`) passed all five jobs, including Build and Test.
- Surefire/Failsafe reports and JaCoCo output are generated as part of validation.
- An agreed API performance-baseline gate is not implemented.

## SLA

Design target: approximately 5 minutes, depending on test and environment startup time. This is not a measured or enforced CI SLA.

## Audit Evidence

Retain the Git SHA, Surefire and Failsafe reports, JaCoCo report, database migration test results, Pact consumer/provider verification results, workflow run ID, and timestamps.

## AI Assistance and Attribution

AI tools assisted with technical research, documentation drafting,
troubleshooting and review. The learner is responsible for the
design decisions, implementation, execution, validation and
understanding of the work presented here. All implementation
claims are subject to the evidence and limitations documented
in this repository.
