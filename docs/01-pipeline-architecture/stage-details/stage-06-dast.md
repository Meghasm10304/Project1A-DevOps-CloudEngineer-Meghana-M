
# Stage 6: Dynamic Analysis & DAST

## Objective
Test the running NovaPay application for security vulnerabilities that may only appear during execution.

## Tools
| Tool | Purpose |
|---|---|
| OWASP ZAP | Automated dynamic application security testing |
| GitHub Actions | Automate scans and evaluate results |

**Why OWASP ZAP?** It supports automated web application scanning, API testing, and vulnerability reporting.

## Process
1. Deploy the application to an isolated staging environment.
2. Run passive and active scans using OWASP ZAP.
3. Import the OpenAPI specification to identify and test API endpoints.
4. Run authenticated scans where required.
5. Review findings and publish the scan report.

## Quality Gates
- Zero Critical or High vulnerabilities.
- Medium and Low findings must be recorded and reviewed.
- False positives must be documented and approved before being excluded.
- Failed security gates block pipeline progression.

## Failure Handling
- Critical or High finding: block progression and fix the vulnerability.
- Suspected false positive: verify manually and document the decision.
- Scan failure: inspect configuration and logs, then rerun the scan.

## Output
- OWASP ZAP scan report.
- Identified vulnerabilities and severity levels.
- Documented false-positive decisions.

## Execution Target
Approximately 10 minutes, depending on application size and scan configuration.

## Audit Evidence
Git SHA, staging URL, scan configuration, ZAP report, vulnerability findings, approved exceptions, and workflow run ID.
