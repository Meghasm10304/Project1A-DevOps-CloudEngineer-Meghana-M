
# Stage 4: Dependency & Container Scanning

## Objective
Identify vulnerable dependencies, container packages, and license risks before an image is approved for release.

## Tools
| Tool | Purpose |
|---|---|
| Trivy | Scan dependencies, filesystems, and container images |
| Syft | Generate Software Bill of Materials (SBOM) |
| GitHub Actions | Automate scanning and reporting |

**Why these tools?** Trivy provides vulnerability and license scanning, while Syft generates a detailed inventory of software components.

## Inputs
- Application source code and dependency manifests.
- Maven dependency tree and resolved dependency versions.
- Dockerfile and base-image reference.
- Built Docker image and image digest.
- Approved vulnerability and software license policies.

## Process
1. Scan application dependencies using Trivy.
2. Generate an SBOM in CycloneDX or SPDX format using Syft.
3. Build and scan the Docker image.
4. Evaluate vulnerabilities and licenses against security policies.
5. Publish scan reports and the SBOM as pipeline artifacts.

## Quality Gates
- Critical vulnerabilities: 0.
- High vulnerabilities with CVSS greater than 8.0: 0.
- Dependencies must comply with the approved license policy.
- GPL, AGPL, and SSPL licenses must be flagged for review and approval.
- Unknown or unapproved licenses must block release until reviewed.
- Base images must use approved sources and traceable version references.
- Scan results and SBOM must be generated successfully.
- Security findings must not be silently ignored or suppressed.

## Failure Handling
- Critical or policy-blocking vulnerability: block pipeline progression.
- High-risk dependency: upgrade, replace, or document an approved exception.
- Restricted license: review and obtain approval before proceeding.
- Scanner failure: inspect logs and retry after resolving the issue.

## Retry and Skip Logic
- Retry transient scanner, database download, or registry failures once.
- Do not retry confirmed vulnerability or license-policy violations without remediation.
- Do not skip dependency or container scanning for release images.
- If SBOM generation fails, block release progression.
- Any approved exception must include documented justification and authorization.

## Output
- Dependency and container scan reports.
- CycloneDX or SPDX SBOM.
- Vulnerability and license findings.

## Implementation Status

- CI generates an SPDX JSON SBOM with Syft and scans the Docker image with Trivy.
- Trivy is configured with `exit-code: '0'` across UNKNOWN, LOW, MEDIUM, HIGH and CRITICAL severities. This is baseline collection, not a blocking vulnerability gate.
- The SBOM and Trivy JSON report are uploaded as `novapay-container-security-reports` with 30-day retention.
- The documented Critical/High CVSS and licence thresholds are target controls; the current Trivy step does not enforce them.

## SLA
Design target: approximately 3–5 minutes, depending on image size and dependency count. This is not a measured or enforced CI SLA.

## Audit Evidence
Git SHA, image digest, Trivy report, SBOM, vulnerability findings, license results, and workflow run ID.

## Implementation Status and Verified Configuration

**Status:** SBOM generation and non-blocking Trivy scanning are implemented in CI. The proposed blocking vulnerability and licence gates are not currently enforced.

### Verified configuration

| Component | Verified configuration |
|---|---|
| Vulnerability scanner | `aquasecurity/trivy-action@v0.36.0` |
| SBOM generator | `anchore/sbom-action@v0.24.3` |
| SBOM format | SPDX JSON |
| Scan coverage | Operating-system packages and application libraries |
| Trivy severity selection | UNKNOWN, LOW, MEDIUM, HIGH and CRITICAL |
| Trivy exit behaviour | `exit-code: '0'` |

### Implemented behaviour
- Trivy runs in GitHub Actions and collects vulnerability findings.
- Syft, through the Anchore SBOM action, generates an SPDX JSON software bill of materials.
- Scan outputs and SBOM evidence are available for workflow review and artifact retention.

### Artifact retention

- The workflow uploads the SBOM and Trivy report as the `novapay-container-security-reports` artifact.
- The separate upload step retains this artifact for 30 days.
- The SBOM action has `upload-artifact: false`; the separate GitHub Actions upload step performs the artifact upload.
- The configured missing-file behaviour is `warn`, so artifact availability should be checked in each workflow run.

### Enforcement limitations
The current Trivy `exit-code: '0'` setting makes the scan non-blocking for vulnerability findings. Therefore, the proposed gates below must not be described as enforced by the current workflow:
- Zero critical vulnerabilities.
- Zero high vulnerabilities above CVSS 8.0.
- Blocking licence policy for GPL, AGPL, SSPL or unknown licences.
- Mandatory approval of restricted licences.

The architecture's target thresholds remain valid design requirements, but enforcement requires explicit scanner configuration and a failing exit behaviour or a separate policy evaluation step.

### Failure and retry behaviour
- Trivy database download, registry access or runner failure: inspect the error and retry once if the failure is transient.
- Confirmed vulnerability finding: assess severity, exploitability and remediation; do not treat a rerun as remediation.
- SBOM generation failure: investigate the generator and input image/source; release evidence is incomplete until a valid SBOM is produced.
- A non-blocking scan result must not be interpreted as a security approval.

### Evidence
Retain the commit SHA, image reference and digest where available, Trivy version/action reference, scan report, SPDX SBOM, workflow run ID and timestamps. Record separately whether a scan was informational or configured as a blocking gate.
