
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

## Process
1. Checkout the source code and configure Java 21.
2. Run `mvn clean verify` to compile, test, and package the application.
3. Generate the JaCoCo coverage report.
4. Build the Docker image using a multi-stage Dockerfile.
5. Tag the image with the Git SHA and semantic version.
6. Push the image to GHCR and sign it using Cosign.

## Quality Gates
- Build and all required tests must pass.
- Minimum line coverage: 80%.
- Minimum branch coverage: 70%.
- Docker image must build and be published successfully.
- Release images must have valid Cosign signatures.
- Do not use `latest` for production releases.

## Failure Handling
- Build or test failure: inspect logs and correct the issue.
- Low coverage: add tests and rerun validation.
- Docker or registry failure: check build configuration and permissions.
- Signing failure: block release promotion until resolved.

## Output
- Compiled application JAR.
- Test results and JaCoCo report.
- Versioned Docker image in GHCR.
- Image digest and Cosign signature.

## Execution Target
Approximately 5 minutes, depending on runner and dependency availability.

## Audit Evidence
Git SHA, workflow run ID, build logs, test results, coverage report, image digest, signature, and timestamps.
