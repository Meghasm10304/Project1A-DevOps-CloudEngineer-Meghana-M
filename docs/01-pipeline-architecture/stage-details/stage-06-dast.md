# Stage 6: Dynamic Analysis & DAST

## Objective

Test the running NovaPay application for security weaknesses that may only become visible during execution. The CI pipeline performs both unauthenticated and authenticated OpenAPI-driven API scans against a disposable Docker Compose environment.

## Tools

| Tool | Purpose |
|---|---|
| OWASP ZAP | Unauthenticated and authenticated API baseline security scanning |
| Keycloak | Issue a client-credentials JWT for authenticated scanning |
| GitHub Actions | Start the test environment, run scans, retain reports and enforce gates |
| Python security report gate | Enforce the configured ZAP risk threshold |

## Inputs

- Running NovaPay application and PostgreSQL in the CI Docker Compose environment.
- Keycloak service and generated NovaPay realm configuration.
- CI client secret stored as the `NOVAPAY_DAST_CLIENT_SECRET` GitHub Actions secret.
- Application OpenAPI specification exposed at `/v3/api-docs`.
- JWT issued through the Keycloak client-credentials flow.
- OWASP ZAP JSON and HTML reports.
- Security thresholds implemented in `pipeline/security/scripts/report_gate.py`.

## Process

1. Generate the CI Keycloak realm configuration using the configured client secret.
2. Start the disposable application, PostgreSQL and Keycloak environment.
3. Wait for Keycloak readiness and verify application readiness.
4. Obtain a JWT using the `novapay-dast` client and client-credentials grant.
5. Verify that the JWT can authenticate a payment API request.
6. Run the unauthenticated OWASP ZAP API baseline scan against `/v3/api-docs`.
7. Run the authenticated OWASP ZAP API baseline scan using the JWT Authorization header.
8. Generate JSON and HTML reports for both scans.
9. Upload the reports as GitHub Actions evidence.
10. Evaluate both JSON reports using the Python security report gate.
11. Fail the security job if a blocking finding, invalid report or scan-generation failure is detected.
12. Stop the disposable Docker Compose environment.

## Implemented Security Enforcement

The current ZAP policy is:

| ZAP risk code | Risk level | Behaviour |
|---|---|---|
| 3 | High | Blocks the security gate |
| 2 | Medium | Report-only |
| 1 | Low | Report-only |
| 0 | Informational | Report-only |

The report gate rejects missing reports, invalid JSON, malformed or empty reports, and invalid risk codes.

The ZAP commands use `-I`, which affects the scanner's own warning exit behaviour. The separate Python report gate is the enforcement mechanism for High-risk findings.

The workflow also explicitly fails if either ZAP scan or its report generation fails. Report upload is attempted before the report gates so that available evidence is retained when a gate fails.

## Failure Handling

- High-risk finding: fail the security gate and investigate/remediate the finding.
- Missing or invalid report: fail the security gate because the evidence cannot be evaluated.
- Empty report: fail the security gate because expected scan results are absent.
- Invalid risk code: fail the security gate rather than silently accepting an unrecognised result.
- JWT acquisition failure: fail the authenticated scan path.
- ZAP scanner or report-generation failure: fail the job after the evidence-upload step.
- Application or Keycloak readiness failure: fail the environment setup and investigate service logs.
- A rerun does not remediate a confirmed vulnerability.

## Retry and Skip Logic

- Investigate transient application startup, Keycloak, scanner or network failures before retrying.
- Do not retry confirmed security findings as a substitute for remediation.
- Do not treat a missing report as a successful scan.
- Do not treat the authenticated scan as successful unless the JWT acquisition and authenticated scan steps complete.
- The workflow does not silently skip either configured ZAP report gate.

## Output

- Unauthenticated ZAP JSON and HTML reports.
- Authenticated ZAP JSON and HTML reports.
- Security report-gate results.
- GitHub Actions security artifact.
- Workflow logs showing scan and gate outcomes.

## Implementation Status

**Status: Authenticated and unauthenticated OpenAPI-driven API baseline scanning and High-risk report enforcement are implemented in GitHub Actions.**

### Implemented

- The `docker-smoke` job starts the disposable application and PostgreSQL environment using Docker Compose.
- Keycloak is configured for CI using `NOVAPAY_DAST_CLIENT_SECRET`.
- The workflow waits for Keycloak readiness.
- The workflow obtains a JWT using the `novapay-dast` client and client-credentials grant.
- An authenticated payment API request is checked before the DAST scans.
- An unauthenticated OWASP ZAP API baseline scan runs against `/v3/api-docs`.
- An authenticated OWASP ZAP API baseline scan runs against the same OpenAPI endpoint using the JWT Authorization header.
- JSON and HTML reports are generated for both scans.
- Reports are uploaded in the `novapay-container-security-reports` artifact with 30-day retention.
- Separate Python report-gate invocations enforce the High-risk threshold for both reports.
- Missing, malformed, empty or invalid-risk-code reports cause the report gate to fail.
- ZAP scan or report-generation failures are explicitly enforced after the evidence-upload step.
- Security report-gate unit tests are included in CI.

### Verified behaviour and limitations

- The scans run against a disposable CI Docker Compose environment, not a separate persistent staging deployment.
- Authenticated scanning uses a CI client-credentials JWT; it does not represent testing of every user role or authorization scenario.
- The ZAP command uses `-I`; this does not replace the separate High-risk report gate.
- Medium, Low and Informational findings are report-only under the current configured policy.
- No integrated false-positive exception approval workflow exists.
- The scan is automated API baseline DAST, not a complete manual penetration test.
- The ten-minute SLA is a design target, not a measured or enforced CI limit.

### Pipeline impact

Both ZAP report gates and the scan-generation enforcement step run in the `docker-smoke` job. A failed security gate prevents that job from succeeding. Since image publishing depends on `docker-smoke`, a failed gate prevents the dependent image-publishing job from proceeding.

This is CI security enforcement. It does not represent automated deployment approval or production admission control.

## SLA

Design target: approximately 10 minutes. This is not a measured or enforced CI SLA.

## Audit Evidence

Retain the Git commit SHA, workflow run ID, scan target, OpenAPI specification endpoint, authentication method, ZAP JSON and HTML reports, scan configuration, artifact reference and gate results. Record report-only findings separately from blocking findings. Do not store JWTs or client secrets in audit artifacts.

## AI Assistance and Attribution

AI tools assisted with technical research, documentation drafting,
troubleshooting and review. The learner is responsible for the
design decisions, implementation, execution, validation and
understanding of the work presented here. All implementation
claims are subject to the evidence and limitations documented
in this repository.
