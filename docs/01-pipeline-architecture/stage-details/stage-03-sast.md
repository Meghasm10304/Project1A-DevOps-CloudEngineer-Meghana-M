# Stage 3: Static Analysis & SAST

## Objective
Analyze application source code for security vulnerabilities, coding defects, and maintainability issues before the pipeline accepts the build for subsequent stages.

## Tools

| Tool | Purpose |
|---|---|
| SonarQube Community Build | Static code analysis, security analysis, bug detection, and maintainability assessment |
| Sonar Maven Scanner | Submit Maven project analysis to SonarQube |
| GitHub Actions | Automate analysis during CI |

**Why SonarQube?** It integrates with the existing Java and Maven build, provides centralized analysis results, and supports quality-gate evaluation. Semgrep is an alternative but is not required by this implementation.

## Inputs
- Application source code and Git commit SHA.
- Maven project configuration and dependency definitions.
- SonarQube project key and server configuration.
- Build and test results from Stage 2.
- SonarQube authentication token supplied through GitHub Actions secrets.

## Process
1. Complete the required build and test job.
2. Configure the Sonar Maven Scanner.
3. Execute static analysis against the application source code.
4. Submit the analysis results to the configured SonarQube server.
5. Wait for the configured SonarQube quality gate result.
6. Publish and retain the analysis result for review.

## Quality Gates

Target architecture requirements:
- Critical vulnerabilities: 0.
- High vulnerabilities: maximum 2.
- Technical debt ratio on new code: maximum 5%.
- Failed configured quality gates must block pipeline progression.

Implementation qualification:
These numeric thresholds are design requirements. Their enforcement must be confirmed against the actual SonarQube quality-gate configuration. A successful scanner invocation with quality-gate waiting enabled confirms the result of the configured gate; it does not independently prove that every proposed threshold is configured.

## Failure Handling
- Critical or excessive high-severity findings: investigate and remediate the findings according to the configured quality gate.
- Quality-gate failure: inspect the SonarQube report, correct the identified issues, and submit a new analysis.
- Scanner or server failure: inspect runner connectivity, SonarQube availability, credentials, and scanner logs.
- Missing credentials or invalid configuration: correct the GitHub Actions secrets or project configuration before retrying.
- Do not treat an unavailable analysis result as a successful security check.

## Retry and Skip Logic
- Retry transient scanner, network, or server failures once after checking service availability.
- Do not retry quality-gate failures without correcting the identified issues.
- Do not skip analysis for application source-code changes when the workflow conditions require it.
- Analysis may be skipped only when the configured workflow conditions establish that the job is not applicable to the triggering event or changed files.
- A branch excluded by a job condition will not become eligible simply by rerunning the same workflow.

## Output
- SonarQube static-analysis report.
- Security vulnerability, bug, and maintainability findings.
- Analysis task and project identifiers.
- Configured quality-gate result.
- GitHub Actions job result and workflow run reference.

## Implementation Status and Verified Configuration

**Status:** SonarQube analysis is implemented in GitHub Actions and was successfully validated in CI Run #55 on commit `c37b434` on `main`.

### Verified configuration

| Component | Verified value |
|---|---|
| Analysis platform | SonarQube Community Build |
| Scanner | `sonar-maven-plugin:5.2.0.4988` |
| Java | 21 |
| Project key | `novapay-payments-api` |
| Quality-gate wait | `-Dsonar.qualitygate.wait=true` |
| CI invocation | Maven Sonar scanner goal from the `app` working directory |
| Workflow job | `sonar-analysis` |
| Job dependency | `build-test` |
| Authentication | `SONAR_TOKEN` and `SONAR_HOST_URL` supplied through GitHub Actions secrets |

Secret values must never be stored in this specification or committed to the repository.

### CI validation evidence
GitHub Actions Run #55 (`48624148071`) completed successfully on commit `c37b434`. All five workflow jobs passed, including the SonarQube analysis job.

This confirms that the configured SonarQube analysis and quality-gate wait completed successfully for that run. It does not establish that every target numeric threshold is configured or that all feature branches receive analysis.

### Workflow trigger limitation
SonarQube execution is subject to the branch, event, and job conditions in `.github/workflows/novapay-ci.yml`. Run #55 validates the `main` branch execution.

Do not claim that every feature branch receives SonarQube analysis without checking the current job-level `if` condition and workflow triggers. A successful run on `main` does not prove coverage of other branches.

### Quality gate interpretation
The architecture's proposed thresholds (zero critical findings, no more than two high findings, and a new-code technical-debt ratio no greater than 5%) remain target requirements until verified in the SonarQube project configuration.

The scanner invocation waits for the configured SonarQube quality gate. A successful Maven scanner command is evidence that the configured gate passed for that analysis; it is not proof that all proposed thresholds are enforced.

### Failure and retry behaviour
- Quality-gate failure: inspect findings and remediate the code before submitting another analysis.
- Scanner or server availability failure: inspect runner connectivity, service health, credentials, and logs; retry once if the cause is transient.
- Missing analysis caused by branch or event conditions: correct the workflow condition if analysis is required for that branch or event.
- Missing or invalid SonarQube credentials: correct the GitHub Actions secret configuration; never expose secret values in logs or documentation.

### SLA
Design target: approximately 2 minutes, depending on project size, runner availability, and SonarQube server performance. This is a planning target, not a measured or enforced CI SLA.

### Audit Evidence
Retain:
- Commit SHA and branch.
- GitHub Actions workflow run ID.
- SonarQube scanner version.
- SonarQube project key and analysis/task identifier.
- Analysis report and findings.
- Quality-gate result.
- Job logs and timestamps.

These records provide traceability between the source revision, analysis execution, and security-quality decision.

## AI Assistance and Attribution

AI tools assisted with technical research, documentation drafting,
troubleshooting and review. The learner is responsible for the
design decisions, implementation, execution, validation and
understanding of the work presented here. All implementation
claims are subject to the evidence and limitations documented
in this repository.
