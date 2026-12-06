
# Stage 3: Static Analysis & SAST

## Objective
Analyze source code for security vulnerabilities, coding defects, and maintainability issues before it proceeds through the pipeline.

## Tools
| Tool | Purpose |
|---|---|
| SonarQube Community Build | Static code analysis and security checks |
| GitHub Actions | Automate analysis during CI |

**Why SonarQube?** It combines code-quality metrics, security analysis, and configurable quality gates in one platform. Semgrep is an alternative, but is not required in this pipeline.

## Inputs
- Application source code and Git commit SHA.
- Maven project configuration and dependency definitions.
- SonarQube project configuration and quality gate settings.
- Build and test results from Stage 2.

## Process
1. Run SonarQube analysis on the application source code.
2. Identify security vulnerabilities, bugs, and code-quality issues.
3. Evaluate results against the configured quality gate.
4. Publish the analysis report for review.

## Quality Gates
- Critical vulnerabilities: 0.
- High vulnerabilities: Maximum 2.
- Technical debt ratio for new code: Maximum 5%.
- Failed quality gates block pipeline progression.

## Failure Handling
- Critical or excessive high-severity findings: block the pipeline.
- Quality gate failure: review findings, fix the code, and rerun analysis.
- Scanner or server failure: inspect logs and retry after resolving the issue.

## Retry and Skip Logic
- Retry transient scanner or server failures once after checking service availability.
- Do not retry quality gate failures without correcting the identified issues.
- Do not skip analysis for application source-code changes.
- Skip analysis only when changes are confirmed to be unrelated to application code, subject to the configured workflow conditions.

## Output
- Static analysis and security report.
- Vulnerability and code-quality findings.
- Quality gate result.

## Implementation Status

- SonarQube analysis is implemented through the `sonar-analysis` job, using the self-hosted runner labelled `sonarqube` and Maven scanner plugin 5.2.0.4988.
- The job depends on `build-test` and runs on pushes to `main`, `fix/spring-boot-4-security-upgrade` and `feature/zero-downtime-db-migration`.
- The feature-branch condition was added so the active database-migration work receives the same SonarQube analysis; it still requires the configured self-hosted runner and SonarQube secrets to be available.
- The documented Critical/High/debt thresholds are design requirements; do not assume each is enforced unless the SonarQube quality-gate configuration is verified.

## SLA
Design target: approximately 2 minutes, depending on project size and analysis server availability. This is not a measured or enforced CI SLA.

## Audit Evidence
Commit SHA, SonarQube analysis report, quality gate result, identified findings, and workflow run ID.
