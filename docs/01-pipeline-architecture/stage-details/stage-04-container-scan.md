# Stage 4: Dependency & Container Scanning

## Purpose
To ensure the Docker image and its dependencies do not contain known vulnerabilities (CVEs) or prohibited licenses.

## Tool
*   **Trivy** (Vulnerability Scanner)
*   **Syft** (SBOM Generator)

## Why This Tool?
Trivy is comprehensive and fast. SBOM (Software Bill of Materials) generation in CycloneDX format is required for PCI-DSS compliance.

## Specification
*   **Input:** Docker Image from Stage 2.
*   **Output:** SBOM (CycloneDX), Vulnerability Report.
*   **Quality Gates:**
    *   0 Critical CVEs.
    *   0 High CVEs (CVSS > 8.0).
    *   No GPL/AGPL license violations.
*   **Failure Path:** Pipeline blocked. Security team alerted.
*   **Duration:** ~3 minutes.