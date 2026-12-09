# NovaPay Compliance Control Mapping

## 1. Purpose and scope

This document cross-references NovaPay's proposed CI/CD security gates with relevant regulatory and industry control objectives.

This is an engineering control mapping, not a compliance assessment, certification, legal interpretation, or claim of regulatory compliance.

The project uses synthetic payment data and a local Kubernetes demonstration. Actual regulatory applicability depends on the institution, systems, data flows, environment, and assessment scope.

## 2. Reference frameworks

### RBI

Primary reference for the fictional commercial-bank scenario:

Reserve Bank of India (Commercial Banks – Cybersecurity, Technology: Risk, Resilience and Assurance Framework) Directions, 2026.

Official source:
https://www.rbi.org.in/scripts/BS_ViewMasDirections.aspx?id=13643

Relevant control themes include secure configuration, access control, change and patch management, capacity management, vulnerability management, resilience, and audit trails.

### PCI DSS

Reference: Payment Card Industry Data Security Standard, version 4.0.1.

Official document library:
https://www.pcisecuritystandards.org/document_library/

PCI DSS applicability depends on whether an entity stores, processes, or transmits cardholder or sensitive authentication data, or can affect the security of the cardholder data environment.

This fictional project does not establish PCI DSS applicability or compliance.

## 3. Control mapping

| Gate | NovaPay control | RBI control themes | PCI DSS relationship |
|---|---|---|---|
| G1 – Container security | Non-root execution, no privileged containers, no privilege escalation, drop all Linux capabilities | Secure configuration and protection of systems | Supports system hardening; assess Requirement 2 where applicable |
| G2 – Pod security | RuntimeDefault seccomp, prohibit host networking/PID/IPC and hostPath, disable automatic service-account token mounting | Secure configuration and access control | Supports hardening and access restriction; not a standalone PCI requirement |
| G3 – Resource governance | Minimum CPU/memory requests and maximum CPU/memory limits | Capacity management and operational resilience | No direct one-to-one PCI DSS requirement identified |
| G4 – Application reliability | Startup, readiness, and liveness probes | Resilience, availability, and recovery | Supports operational reliability; no direct one-to-one PCI DSS requirement identified |
| G5 – Image provenance | Approved production registries and immutable SHA-256 image digests | Secure configuration, change management, and vulnerability management | Supports secure software and change integrity; digest pinning alone does not establish PCI compliance |
| G6 – Deployment governance | Controlled production changes, independent approval, and auditable deployment evidence | Change governance, accountability, access control, and audit trails | Supports controlled changes and accountability; assess applicable Requirements 6, 7, and 10 |

## 4. Mapping interpretation

- These are control-theme cross-references, not claims that a particular technical gate satisfies an entire regulatory requirement.
- Container and Kubernetes hardening controls support broader security objectives.
- CPU/memory thresholds and health probes are project-defined engineering guardrails, not stated RBI or PCI DSS thresholds.
- Exact clause applicability must be confirmed against the authoritative framework and the actual assessment scope.
- A successful OPA evaluation does not prove regulatory compliance.

## 5. Implementation status

### Implemented and locally tested

- Rego policies for container security.
- Rego policies for Pod security.
- Numeric CPU and memory threshold checks.
- Application probe requirements.
- Production image registry and digest checks.
- Blue and Green Kubernetes manifest evaluation.
- JSON audit-evidence generation.
- JSON Schema validation of generated evidence.
- OPA policy unit tests.

### Implemented and validated in CI

- Cosign image signing and signature verification passed in GitHub Actions Run #45.
- SLSA provenance signing and verification passed in GitHub Actions Run #45.

### Not yet implemented

- Independent production deployment approval enforcement.
- Formal policy-exception request and approval workflow.
- Scheduled exception-expiry notifications and archival; expired entries are rejected during registry validation.
- Complete RBI or PCI DSS compliance assessment.

## 6. Review and maintenance

Review this mapping when the policies, deployment architecture, regulatory references, or project scope change.

Any future production implementation must validate the applicable regulatory requirements with the responsible compliance and security teams.
