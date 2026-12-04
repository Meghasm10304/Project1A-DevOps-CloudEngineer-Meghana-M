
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
- GPL-restricted licenses must be flagged for review.
- Scan results and SBOM must be generated successfully.

## Failure Handling
- Critical or policy-blocking vulnerability: block pipeline progression.
- High-risk dependency: upgrade, replace, or document an approved exception.
- Restricted license: review and obtain approval before proceeding.
- Scanner failure: inspect logs and retry after resolving the issue.

## Output
- Dependency and container scan reports.
- CycloneDX or SPDX SBOM.
- Vulnerability and license findings.

## Execution Target
Approximately 3–5 minutes, depending on image size and dependency count.

## Audit Evidence
Git SHA, image digest, Trivy report, SBOM, vulnerability findings, license results, and workflow run ID.
