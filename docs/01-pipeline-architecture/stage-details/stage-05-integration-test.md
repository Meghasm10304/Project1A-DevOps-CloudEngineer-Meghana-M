
# Stage 5: Integration & Contract Testing

## Objective
Verify that the application integrates correctly with its database and that API changes do not break dependent services.

## Tools
| Tool | Purpose |
|---|---|
| Pact | Consumer-driven API contract testing |
| Docker Compose | Isolated application and database test environment |
| GitHub Actions | Automate integration tests |

**Why these tools?** Pact verifies API compatibility, while Docker Compose provides a repeatable test environment without requiring a Kubernetes cluster.

## Process
1. Start the application and PostgreSQL using Docker Compose.
2. Run database integration tests.
3. Execute Pact consumer and provider contract tests.
4. Validate API compatibility and expected responses.
5. Publish test reports.

## Quality Gates
- All required integration tests must pass.
- Consumer and provider contracts must match.
- Database operations and migrations must succeed.
- API changes must remain backward-compatible.
- Performance must not exceed the agreed baseline.

## Failure Handling
- Integration or database failure: inspect logs and correct the issue.
- Contract mismatch: resolve the API incompatibility.
- Transient environment failure: allow one retry.
- Persistent failure: block pipeline progression.

## Output
- Integration and contract test results.
- JUnit test reports.
- Pact verification results.

## Execution Target
Approximately 5 minutes, depending on test and environment startup time.

## Audit Evidence
Git SHA, test reports, Pact results, database migration results, workflow run ID, and timestamps.
