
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
