# Stage 4: Dependency & Container Scanning

## Objective

Identify vulnerable dependencies and container packages before an image is approved for release. Generate a Software Bill of Materials (SBOM) to support component inventory and vulnerability investigation.

## Tools

| Tool | Purpose |
|---|---|
| Trivy | Scan container packages and application libraries for known vulnerabilities |
| Syft | Generate a Software Bill of Materials (SBOM) |
| GitHub Actions | Automate scanning, policy evaluation and evidence retention |
| Python security report gate | Enforce the configured Trivy severity threshold |

Trivy provides vulnerability findings, while Syft generates an inventory of software components. A separate Python report gate evaluates the Trivy JSON report because the Trivy action itself is configured with `exit-code: '0'`.

## Inputs

- Application source code and dependency manifests.
- Dockerfile and base-image reference.
- Built Docker image.
- Trivy JSON scan report.
- Security threshold implemented in the report-gate script.

## Process

1. Build the application container image.
2. Generate an SPDX JSON SBOM using Syft.
3. Scan operating-system packages and application libraries with Trivy.
4. Upload the SBOM and Trivy report as workflow evidence.
5. Evaluate the Trivy JSON report using the Python security report gate.
6. Fail the Docker security job when a blocking finding or invalid report condition is detected.

## Implemented Security Enforcement

The current CI policy is:

| Trivy finding | Behaviour |
|---|---|
| CRITICAL | Blocks the security gate |
| HIGH | Blocks the security gate |
| MEDIUM | Report-only |
| LOW | Report-only |
| UNKNOWN | Report-only |

The gate blocks the job if the report is missing, invalid JSON, structurally malformed, empty, or contains an unrecognised severity value.

The implemented policy blocks all HIGH and CRITICAL findings. It does not apply a separate CVSS score threshold.

## Related Licence-Policy Controls

Dependency licence classification is implemented separately in the Build and Test CI job. It is not part of the Trivy container vulnerability scan.

Implemented separately:
- CycloneDX dependency SBOM generation.
- Automated licence metadata classification.
- Blocking of configured prohibited licence identifiers, including GPL-only, AGPL and SSPL.
- Separate reporting of review-required licence metadata.

Not implemented:
- Protected legal approval before image publishing.
- Automated approval and expiry tracking for licence exceptions.
- Independent authenticated approval of licence-review findings.

Four dependencies currently require manual licence assessment. These findings are not confirmed licence violations. Refer to [the licence policy decision record](../../03-compliance-gates/licence-policy-decision.md).

## Failure Handling

- HIGH or CRITICAL finding: fail the security gate; investigate and remediate before the pipeline can proceed.
- Missing or invalid report: fail the security gate because the scan evidence cannot be evaluated.
- Empty report: fail the security gate because the expected scan results are absent.
- Unknown severity value: fail the security gate rather than silently accepting an unrecognised result.
- Scanner or database download failure: inspect logs and resolve the underlying issue.
- SBOM generation failure: treat the release evidence as incomplete.
- A rerun does not remediate a confirmed vulnerability.

## Retry and Skip Logic

- Retry transient scanner, database-download or registry failures only after investigating the cause.
- Do not retry confirmed vulnerability findings as a substitute for remediation.
- Do not skip dependency or container scanning for release images.
- Do not treat an empty or missing report as a successful scan.
- Licence exceptions are not currently automated because protected approval and exception-expiry workflows are not implemented.

## SLA

Design target: complete dependency and container vulnerability scanning,
SBOM generation, report upload and severity-gate evaluation within
10 minutes per CI run.

This is a planning target, not a measured or enforced SLA. Actual duration
depends on image size, dependency count, registry availability and scanner
database updates. Record stage duration in GitHub Actions evidence and
review it against this target.

## Output

- Trivy JSON vulnerability report.
- SPDX JSON SBOM.
- GitHub Actions security artifact.
- Security gate result.

## Implementation Status

**Status: Vulnerability scanning, SBOM generation and severity-based report enforcement are implemented in the CI workflow. Dependency licence classification and prohibited-licence blocking are implemented separately in the Build and Test CI job. Protected licence-review approval remains deferred.**

### Verified configuration

| Component | Configuration |
|---|---|
| Vulnerability scanner | `aquasecurity/trivy-action@v0.36.0` |
| SBOM generator | `anchore/sbom-action@v0.24.3` |
| SBOM format | SPDX JSON |
| Scan coverage | Operating-system packages and application libraries |
| Trivy severity selection | UNKNOWN, LOW, MEDIUM, HIGH and CRITICAL |
| Trivy action exit behaviour | `exit-code: '0'` |
| Separate enforcement | `pipeline/security/scripts/report_gate.py` |
| Blocking Trivy severities | HIGH and CRITICAL |

### Implemented behaviour

- Trivy runs in GitHub Actions and generates a JSON vulnerability report.
- The Trivy action uses `exit-code: '0'` to allow report generation and evidence upload before separate policy evaluation.
- Syft generates an SPDX JSON SBOM.
- The Python report gate evaluates the Trivy JSON report and fails for HIGH or CRITICAL findings.
- LOW, MEDIUM and UNKNOWN findings are retained as report-only findings.
- Missing, malformed, empty or unrecognised report data causes the gate to fail.
- Security report-gate unit tests are included in the CI workflow.

### Artifact retention

- The workflow uploads the SBOM and security reports as `novapay-container-security-reports`.
- The artifact includes the SBOM, Trivy JSON report and ZAP JSON/HTML reports.
- The separate upload step retains the artifact for 30 days.
- The SBOM action has `upload-artifact: false`; the separate GitHub Actions upload step performs the artifact upload.
- The upload step runs before the report-gate steps so evidence can be retained even when a gate fails.
- The configured missing-file behaviour is `warn`; check artifact contents in each workflow run.

### Pipeline impact

The Trivy report gate runs in the `docker-smoke` job. The image-publishing job depends on `docker-smoke` as well as the other required CI jobs. A failed Docker security gate therefore prevents the dependent image-publishing job from proceeding.

This is CI enforcement and a prerequisite for GHCR publishing on the main branch. It is not an automated deployment or production admission-control gate.

### Enforcement limitations

The following are not implemented:

- Protected legal approval and automated licence-exception approval/expiry workflows; dependency licence classification and prohibited-licence blocking are implemented separately in the Build and Test CI job.
- Automated vulnerability exception approval.
- Production cluster admission enforcement.
- Automated deployment approval.

### Evidence

Retain the commit SHA, image reference and digest where available, Trivy report, SPDX SBOM, workflow run ID, artifact reference and gate result. Record report-only findings separately from blocking findings.

## AI Assistance and Attribution

AI tools assisted with technical research, documentation drafting,
troubleshooting and review. The learner is responsible for the
design decisions, implementation, execution, validation and
understanding of the work presented here. All implementation
claims are subject to the evidence and limitations documented
in this repository.
