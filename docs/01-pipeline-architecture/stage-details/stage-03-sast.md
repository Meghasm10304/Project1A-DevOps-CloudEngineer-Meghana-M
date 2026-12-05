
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

## SLA
Approximately 2 minutes, depending on project size and analysis server availability.

## Audit Evidence
Commit SHA, SonarQube analysis report, quality gate result, identified findings, and workflow run ID.
