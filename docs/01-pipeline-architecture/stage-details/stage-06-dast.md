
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

**Status: Partially implemented and validated in GitHub Actions.**

### Implemented

- OWASP ZAP API baseline scanning runs in the `docker-smoke` job against the running Docker Compose application.
- The scan imports the application's OpenAPI specification from `/v3/api-docs`.
- JSON and HTML reports are generated and retained in the `novapay-container-security-reports` artifact for 30 days.
- Scan execution and report-generation failures are explicitly enforced after the evidence-upload step.

### Not implemented or not enforced

- The current scan is unauthenticated.
- No separate isolated staging deployment is provisioned for DAST.
- Critical and High vulnerability finding thresholds are not currently enforced.
- The ZAP command uses `-I`, so warning alerts are ignored by the scan's exit-code behavior. This is not a Critical/High acceptance gate.
- No approved false-positive exception workflow is integrated into the scan.
- The ten-minute SLA is a design target, not a measured or enforced CI limit.

### Evidence and limitations

The GitHub Actions workflow run and its `novapay-container-security-reports` artifact provide evidence of scan execution and report generation. The scan is an API baseline, not a complete authenticated penetration test or proof that the application is free of vulnerabilities.

## SLA

Design target: approximately 10 minutes. This is not a measured or enforced CI SLA.

## Audit Evidence

Retain the Git commit SHA, workflow run ID, scan target, OpenAPI specification URL, ZAP JSON and HTML reports, scan configuration, and documented finding assessments.
