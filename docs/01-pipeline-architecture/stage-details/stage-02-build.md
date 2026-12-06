
# Stage 2: Build & Compilation

## Objective
Compile the NovaPay application, run automated tests, and generate a versioned Docker image ready for security checks.

## Tools
| Tool | Purpose |
|---|---|
| Java 21 + Maven | Compile, test, and package the application |
| JaCoCo | Measure code coverage |
| Docker | Build a multi-stage container image |
| GitHub Actions | Automate the build process |
| GHCR | Store container images |
| Cosign | Sign container images |

**Why these tools?** They integrate with the existing Java Spring Boot application and GitHub repository without introducing unnecessary build tools.

## Inputs
- Application source code and Git commit SHA.
- Maven project configuration (`pom.xml`) and dependency definitions.
- Java 21 build environment.
- Dockerfile and required build configuration.
- Unit and integration test source code.

## Process
1. Checkout the source code and configure Java 21.
2. Run `mvn clean verify` to compile, test, and package the application.
3. Generate the JaCoCo coverage report.
4. Build the Docker image using a multi-stage Dockerfile.
5. Tag the image with the Git SHA and semantic version.
6. Planned release integration: publish the versioned image to GHCR and sign it using Cosign. These steps remain pending implementation and validation.

## Quality Gates
- Build and all required tests must pass.
- Minimum line coverage: 80%.
- Minimum branch coverage: 70%.
- Docker image must build successfully.
- Planned release gate: image publication and valid Cosign signature must be verified before release promotion.
- Do not use `latest` for production releases.

## Failure Handling
- Build or test failure: inspect logs and correct the issue.
- Low coverage: add tests and rerun validation.
- Docker or registry failure: check build configuration and permissions.
- Signing failure: block release promotion until resolved.

## Retry and Skip Logic
- Retry transient dependency download or runner failures once.
- Do not retry compilation, test, or coverage failures without correcting the cause.
- Skip image publication and signing when the build or required tests fail.
- Do not skip mandatory build, test, or coverage checks for release candidates.

## Output
- Compiled application JAR.
- Test results and JaCoCo report.
- Locally built, versioned Docker image.
- Planned release outputs: GHCR image, image digest, and Cosign signature.

## Implementation Status

- The application build uses Java 21 and Maven; the application baseline is Spring Boot 4.0.10 / Spring Framework 7.0.11.
- `mvn clean verify` passed with 59 tests: 45 unit tests and 14 PostgreSQL Testcontainers integration tests.
- JaCoCo is configured with 80% line-coverage and 70% branch-coverage minimums.
- The Docker image build and smoke-test workflow is implemented. The CI image is tagged with the Git commit SHA and its revision label is inspected.
- GHCR publication and Cosign image signing are planned, not implemented as release steps.

## SLA
Design target: approximately 5 minutes, depending on runner and dependency availability. This is not a measured or enforced CI SLA.

## Audit Evidence
Git SHA, workflow run ID, build logs, test results, coverage report, image digest, signature, and timestamps.
