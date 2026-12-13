# Stage 2: Build & Compilation

## Objective
Compile the NovaPay application, run automated tests, generate a versioned Docker image, and publish a verified image artifact for downstream security and deployment stages.

## Tools
| Tool | Purpose |
|---|---|
| Java 21 + Maven | Compile, test, and package the application |
| JaCoCo | Measure and enforce code coverage |
| Docker | Build a multi-stage container image |
| GitHub Actions | Automate the build and release workflow |
| GHCR | Store published container images |
| Cosign | Sign container images and verify signatures |
| SLSA provenance | Generate and verify signed build provenance |

**Why these tools?** They integrate with the existing Java Spring Boot application and GitHub repository while providing traceability and verifiable build artifacts.

## Inputs
- Application source code and Git commit SHA.
- Maven project configuration (`pom.xml`) and dependency definitions.
- Java 21 build environment.
- Dockerfile and required build configuration.
- Unit and integration test source code.
- GHCR authentication and signing configuration provided to the CI workflow.

## Process
1. Checkout the source code and configure Java 21.
2. Run `mvn -B -ntp clean verify` to compile, test, package the application, and enforce coverage requirements.
3. Generate the JaCoCo coverage report.
4. Build the Docker image using the multi-stage Dockerfile.
5. Tag the image with commit-related metadata.
6. Publish the verified image to GHCR when the workflow's publication conditions are met.
7. Record the published image digest.
8. Sign the image using Cosign and verify its signature.
9. Generate, sign, and verify SLSA provenance for the published build artifact.

## Quality Gates
- Build and all required tests must pass.
- Minimum line coverage: 80%.
- Minimum branch coverage: 70%.
- Docker image must build successfully.
- The published image must have a recorded immutable digest.
- Image signature verification must succeed.
- SLSA provenance signing and verification must succeed for the verified release artifact.
- Do not use a mutable tag as the sole production release reference.

## Failure Handling
- Build or test failure: inspect logs and correct the issue.
- Low coverage: add tests and rerun validation.
- Docker or registry failure: check build configuration, registry availability, and permissions.
- Signing or signature-verification failure: block release promotion until resolved.
- Provenance generation or verification failure: investigate the attestation and signing workflow before accepting the artifact.

## Retry and Skip Logic
- Retry transient dependency download or runner failures once, where appropriate.
- Do not retry compilation, test, or coverage failures without correcting the cause.
- Skip image publication and signing when the build or required tests fail.
- Do not bypass mandatory build, test, coverage, signature, or provenance checks for a release candidate.
- Publication is subject to the workflow's branch and event conditions.

## Output
- Compiled application JAR.
- Test results and JaCoCo report.
- Docker image.
- Published GHCR image and immutable digest.
- Cosign image signature and successful signature-verification evidence.
- Signed SLSA provenance and verification evidence.

## SLA
Design target: approximately 5 minutes, depending on runner and dependency availability. This duration has not been established as an enforced or consistently measured CI limit.

## Audit Evidence
Git SHA, workflow run ID, build logs, test results, coverage report, image tag and digest, Cosign signature-verification result, SLSA provenance and verification result, and timestamps.

## Implementation Status and Verified Configuration

**Status:** Application build, test, coverage enforcement, Docker image build, GHCR publication, Cosign image signing and signature verification, and SLSA provenance signing and verification are implemented and validated in CI.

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
- Docker smoke validation is performed in CI.
- The verified commit image is published to GHCR under the workflow's publication conditions.
- Cosign signs the published image, and CI verifies the signature.
- CI generates, signs, and verifies SLSA provenance.

### Release and deployment boundary
Image publication, signing, and provenance verification are implemented and validated. This does not mean that automated deployment or promotion between production environments is implemented. Deployment and environment-promotion controls are tracked separately in Stage 8.

### Failure and retry behaviour
- Maven compilation, tests or coverage failure: fail the build and correct the cause before rerunning.
- Transient dependency or runner failure: a controlled retry may be attempted.
- Docker build or readiness failure: inspect build output, container logs and health-check results before retrying.
- Registry publication failure: inspect GHCR permissions, authentication and availability.
- Signing or provenance verification failure: block acceptance of the release artifact.
- Do not bypass Maven verification, coverage, signature, or provenance checks for a release candidate.

### Evidence
Retain the commit SHA, workflow run ID, Maven test reports, JaCoCo XML/HTML reports, packaged JAR, Docker build output, published image reference and digest, signature-verification result, SLSA provenance and verification result, and smoke-test results.

### Latest CI validation

GitHub Actions Run #55 (`48624148071`) completed successfully on commit `c37b434`. All five workflow jobs passed, including build and test, Docker build and smoke/security checks, OPA policy gate, SonarQube analysis, and GHCR image publication.

The run successfully published the verified commit image, recorded its immutable digest, generated and verified the Cosign image signature, and generated, signed, and verified SLSA provenance.

Earlier Run #22 (`47675695792`) is historical evidence for the build-and-test stage and reported 60 passing tests: 45 unit tests and 15 PostgreSQL integration tests. It is not the latest CI validation.

## AI Assistance and Attribution

AI tools assisted with technical research, documentation drafting,
troubleshooting and review. The learner is responsible for the
design decisions, implementation, execution, validation and
understanding of the work presented here. All implementation
claims are subject to the evidence and limitations documented
in this repository.
