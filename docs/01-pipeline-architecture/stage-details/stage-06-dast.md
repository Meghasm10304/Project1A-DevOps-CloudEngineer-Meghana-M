# Stage 6: Dynamic Analysis & DAST

## Objective

Test the running NovaPay application for security weaknesses that may only become visible during execution.

## Tools

| Tool | Purpose |
|---|---|
| OWASP ZAP | Automated API baseline security scanning |
| GitHub Actions | Run the scan, evaluate findings and retain reports |
| Python security report gate | Enforce the configured ZAP risk threshold |

## Inputs

- Running NovaPay application in the CI Docker Compose environment.
- Application OpenAPI specification exposed at `/v3/api-docs`.
- OWASP ZAP JSON and HTML reports.
- Security threshold implemented in the report-gate script.

## Process

1. Start the application and its dependencies using Docker Compose in CI.
2. Run the OWASP ZAP API baseline scan against the application's OpenAPI endpoint.
3. Generate JSON and HTML reports.
4. Upload the reports as workflow evidence.
5. Evaluate the JSON report using the Python security report gate.
6. Fail the security job if a High-risk finding or invalid report condition is detected.

## Implemented Security Enforcement

The current ZAP policy is:

| ZAP risk code | Risk level | Behaviour |
|---|---|---|
| 3 | High | Blocks the security gate |
| 2 | Medium | Report-only |
| 1 | Low | Report-only |
| 0 | Informational | Report-only |

The gate blocks the job if the report is missing, invalid JSON, structurally malformed, empty, or contains an invalid risk code.

The ZAP scanner command uses `-I`, which affects the scanner's own warning exit behaviour. The separate Python report gate is the implemented enforcement mechanism for High-risk findings.

ZAP scan or report-generation failure is also explicitly enforced after the evidence-upload step.

## Design Targets Not Yet Implemented

- Authenticated API security scanning.
- A separate isolated staging deployment for DAST.
- A full active penetration-testing programme.
- An integrated false-positive approval and exception workflow.
- Automated security remediation and retesting.

## Failure Handling

- High-risk finding: fail the security gate and investigate/remediate the finding.
- Missing or invalid report: fail the security gate because the evidence cannot be evaluated.
- Empty report: fail the security gate because expected scan results are absent.
- Invalid risk code: fail the security gate rather than silently accepting an unrecognised result.
- ZAP scanner or report-generation failure: fail the job after the evidence-upload step.
- A rerun does not remediate a confirmed vulnerability.

## Retry and Skip Logic

- Investigate transient application startup, scanner or network failures before retrying.
- Do not retry confirmed security findings as a substitute for remediation.
- Do not treat a missing report as a successful scan.
- Do not describe an unauthenticated API baseline scan as authenticated security testing.

## Output

- OWASP ZAP JSON report.
- OWASP ZAP HTML report.
- Security gate result.
- GitHub Actions security artifact.

## Implementation Status

**Status: Unauthenticated OpenAPI-driven API baseline scanning and High-risk report enforcement are implemented in GitHub Actions. Full authenticated DAST is not implemented.**

### Implemented

- OWASP ZAP API baseline scanning runs in the `docker-smoke` job against the running Docker Compose application.
- The scan imports the application's OpenAPI specification from `/v3/api-docs`.
- JSON and HTML reports are generated.
- Reports are uploaded in the `novapay-container-security-reports` artifact with 30-day retention.
- A separate Python report gate blocks ZAP High-risk findings (`riskcode=3`).
- Informational, Low and Medium findings are report-only.
- Missing, malformed, empty or invalid-risk-code reports cause the report gate to fail.
- ZAP scan or report-generation failures are explicitly enforced after the evidence-upload step.
- Security report-gate unit tests are included in CI.

### Verified behaviour and limitations

- The scan is unauthenticated.
- No separate isolated staging deployment is provisioned for DAST.
- The ZAP command uses `-I`; this does not replace the separate High-risk report gate.
- No integrated false-positive exception approval workflow exists.
- The ten-minute SLA is a design target, not a measured or enforced CI limit.
- The scan is an API baseline, not a complete authenticated penetration test.

### Pipeline impact

The ZAP report gate runs in the `docker-smoke` job. A failed security gate prevents that job from succeeding. Since image publishing depends on `docker-smoke`, a failed gate prevents the dependent image-publishing job from proceeding.

This is CI enforcement. It does not represent automated deployment approval or production admission control.

## SLA

Design target: approximately 10 minutes. This is not a measured or enforced CI SLA.

## Audit Evidence

Retain the Git commit SHA, workflow run ID, scan target, OpenAPI specification endpoint, ZAP JSON and HTML reports, scan configuration, artifact reference and gate result. Record report-only findings separately from blocking findings.