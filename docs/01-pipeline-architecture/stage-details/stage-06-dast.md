
# Stage 6: Dynamic Analysis & DAST

## Objective
Test the running NovaPay application for security vulnerabilities that may only appear during execution.

## Tools
| Tool | Purpose |
|---|---|
| OWASP ZAP | Automated dynamic application security testing |
| GitHub Actions | Automate scans and evaluate results |

**Why OWASP ZAP?** It supports automated web application scanning, API testing, and vulnerability reporting.

## Inputs
- Running NovaPay application in an isolated staging environment.
- Git commit SHA and application build identifier.
- OpenAPI specification and API endpoint definitions.
- Safe test credentials for authenticated scanning.
- OWASP ZAP scan configuration and security thresholds.

## Process
1. Deploy the application to an isolated staging environment.
2. Run passive and active scans using OWASP ZAP.
3. Import the OpenAPI specification to identify and test API endpoints.
4. Run authenticated scans where required.
5. Review findings and publish the scan report.

## Quality Gates
- Critical vulnerabilities: 0.
- High vulnerabilities: 0.
- Medium and Low findings must be recorded, assessed, and assigned remediation decisions.
- False positives must be manually verified and documented with approval before exclusion.
- Authenticated scan failures must be reported when authentication is required.
- Failed security gates block pipeline progression.

## Failure Handling
- Critical or High finding: block progression and fix the vulnerability.
- Suspected false positive: verify manually and document the decision.
- Scan failure: inspect configuration and logs, then rerun the scan.

## Retry and Skip Logic
- Retry transient staging-environment or scanner failures once.
- Do not retry confirmed security findings without remediation or an approved exception.
- Do not skip DAST for release candidates.
- If the application is unavailable or authentication fails, mark the scan as failed rather than reporting it as passed.
- Any approved exception must include justification, authorization, and an expiry or review date.

## Output
- OWASP ZAP scan report.
- Identified vulnerabilities and severity levels.
- Documented false-positive decisions.

## Implementation Status

- OWASP ZAP is selected in the target design but is not configured in the inspected GitHub Actions workflow.
- There is no automated isolated staging deployment, authenticated ZAP scan, OpenAPI-driven ZAP scan or Critical/High DAST gate in the current pipeline.
- The ten-minute value below is a design estimate, not an executed or enforced CI SLA.

## SLA
Design target: approximately 10 minutes, depending on application size and scan configuration. This is not a measured or enforced CI SLA.

## Audit Evidence
Git SHA, staging URL, scan configuration, ZAP report, vulnerability findings, approved exceptions, and workflow run ID.

## Implementation Status and Verified Configuration

**Status: Designed; not implemented in the inspected repository paths.**

### Verification performed
A repository search for OWASP ZAP, ZAP scan actions, ZAP baseline/API scan commands and DAST references in `.github`, `app`, `pipeline` and `k8s` did not identify an implemented DAST scanner or DAST workflow job.

### Not implemented or not verified
- No OWASP ZAP baseline or API scan is configured.
- No isolated staging deployment is provisioned by this stage.
- No authenticated DAST scan or OpenAPI-imported ZAP scan is configured.
- No automated Critical/High vulnerability acceptance gate or DAST report artifact is established.
- The documented ten-minute SLA is a design target, not an enforced or measured pipeline limit.

### Evidence and limitations
The application has unit tests, PostgreSQL integration tests and container vulnerability scanning, but these are not substitutes for dynamic application security testing. DAST remains a planned stage and must not be represented as completed security validation.
