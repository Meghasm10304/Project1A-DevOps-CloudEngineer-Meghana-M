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
- Locally built Docker image tagged `novapay/payments-api:local`, with Git revision metadata where configured.
- Planned release outputs: GHCR image, image digest, and Cosign signature.

## SLA
Design target: approximately 5 minutes, depending on runner and dependency availability. This duration has not been established as an enforced or consistently measured CI limit.

## Audit Evidence
Git SHA, workflow run ID, build logs, test results, coverage report, image digest, signature, and timestamps.

## Implementation Status and Verified Configuration

**Status:** Application build, test and local container build are implemented. Registry publication and image signing remain planned.

### Verified configuration

| Component | Verified value |
|---|---|
| Application runtime | Java 21 |
| Application framework | Spring Boot 4.0.10 |
| Coverage plugin | JaCoCo 0.8.13 |
| CI build command | `mvn -B -ntp clean verify` |
| Coverage minimum | 80% line coverage and 70% branch coverage |
| Docker build image | `maven:3.9.9-eclipse-temurin-21` |
| Docker runtime image | `eclipse-temurin:21-jre-alpine-3.24` |
| Runtime user | Unprivileged `novapay` user |
| Container port | 8080 by default |
| Image revision metadata | `org.opencontainers.image.revision` label populated from `GIT_SHA` |

### Implemented process
- GitHub Actions configures Temurin Java 21 and executes Maven verification.
- JaCoCo generates a coverage report and enforces the configured bundle-level minimums during `verify`.
- The Dockerfile builds the packaged application in a Maven build stage and copies the JAR into a separate Java runtime stage.
- The image includes a readiness health check against `/actuator/health/readiness`.
- The container runs as the unprivileged `novapay` user and uses JVM container-memory options.
- Docker Compose smoke validation has been used with the application and PostgreSQL.

### Planned release integration
The following are not established as implemented by the current build configuration:
- Publishing the release image to GHCR.
- Promoting the same immutable registry digest between environments.
- Cosign signing and signature verification.
- Mandatory signature verification before deployment.

A locally built image is not evidence of registry publication or signed-image provenance.

### Failure and retry behaviour
- Maven compilation, tests or coverage failure: fail the build and correct the cause before rerunning.
- Transient dependency or runner failure: a controlled retry may be attempted.
- Docker build or readiness failure: inspect build output, container logs and health-check results before retrying.
- Do not bypass the Maven verification or coverage gate for a release candidate.

### Evidence
Retain the commit SHA, workflow run ID, Maven test reports, JaCoCo XML/HTML reports, packaged JAR, Docker build output, image tag and digest where available, and smoke-test results.

### Latest CI validation

GitHub Actions Run #22 (`47675695792`) completed successfully. Its build-and-test job reported 60 passing tests: 45 unit tests and 15 PostgreSQL integration tests. This is the latest CI evidence; it should not be confused with the earlier local Maven report, which contained 59 tests.
