# Compliance Gate Orchestration

## 1. Purpose

This diagram distinguishes the CI/CD security controls currently implemented and validated from the proposed future-state controls.

G1–G6 refer to the compliance gates defined in `compliance-gate-specification.md`.

## 2. Current CI implementation

The following diagram represents the implemented CI release-validation flow. Security checks run as workflow jobs and required checks must succeed before the image publication job proceeds.

```mermaid
flowchart TD
    A[Developer commit or pull request]

    A --> B[Build, unit and integration tests]
    A --> C[G1: SAST - SonarQube]
    A --> D[G2: DAST - OWASP ZAP]
    A --> E[G3: SBOM and vulnerability checks]
    A --> F[G4: Licence classification]
    A --> G[G5: OPA and Rego policy gate]

    B --> B1[Pact verification and Maven test results]
    D --> D1[Baseline and authenticated API scan]
    D1 --> D2[High-risk report enforcement]
    E --> E1[CycloneDX and Syft SBOM generation]
    E1 --> E2[Trivy report enforcement]
    F --> F1[Prohibited licence identifier checks]
    G --> G1[Blue and Green demo Deployment evaluation]
    G1 --> G2[Exception registry validation]
    G2 --> G3[JSON audit evidence and schema validation]

    B1 --> H{Required CI checks pass?}
    C --> H
    D2 --> H
    E2 --> H
    F1 --> H
    G3 --> H

    H -->|No| I[Fail workflow; retain available evidence]
    I --> J[Remediate and rerun CI]

    H -->|Yes| K[Publish immutable container image]
    K --> L[Cosign image signing and verification]
    L --> M[SLSA provenance generation and verification]

    N[(CI reports, SBOMs and policy audit evidence)]
    C --> N
    D2 --> N
    E2 --> N
    F1 --> N
    G3 --> N
    L --> N
    M --> N
```

## 3. Proposed future-state controls

The following controls are specified as target capabilities. They are not represented as currently enforced CI release gates.

```mermaid
flowchart TD
    A[Proposed production release]

    A --> B[G6: Dedicated IaC and cloud configuration scanning]
    A --> C[Independent production deployment approval]
    A --> D[Authenticated policy exception request and approval]

    D --> E[Scoped and time-bound approved exception]
    E --> F[Auditable exception decision and expiry]
    F --> G[Scheduled expiry notification and archival]

    B --> H[Production deployment authorization]
    C --> H
    F --> H

    H --> I[Production deployment]
    I --> J[Kubernetes admission enforcement]
    J --> K[Image signature and workload policy verification]
    K --> L[Post-deployment monitoring and verification]
```

## 4. Current implementation boundary

| Capability | Current status |
|---|---|
| G1 - SonarQube SAST | Implemented in CI; numeric quality-profile thresholds require independent configuration verification |
| G2 - OWASP ZAP DAST | Baseline and authenticated API scanning and High-risk report enforcement validated in CI Run #55; Medium threshold enforcement is not demonstrated |
| G3 - SBOM and vulnerability scanning | CycloneDX/Syft SBOM generation and Trivy Critical/High report enforcement implemented |
| G4 - Licence classification | Prohibited identifiers are blocked; unknown and dual-licence REVIEW findings are not yet subject to mandatory Legal approval |
| G5 - OPA/Kubernetes policies | Three Rego modules, Python evaluation, exception validation, and JSON audit evidence implemented and tested |
| G5 - Demo workload evaluation | CI evaluates Blue and Green Deployments in `novapay-demo`; production image registry/digest checks are exempted for this namespace |
| G6 - IaC and cloud configuration | Dedicated Checkov/Terraform scanning is not integrated into CI |
| Exception approval | Registry validation exists; authenticated independent approval workflow is not implemented |
| Exception expiry | Expired entries are rejected during validation; scheduled expiry notifications are not implemented |
| Image signing | Cosign signing and signature verification passed in CI Run #45 |
| Provenance | SLSA provenance signing and verification passed in CI Run #45 |
| Kubernetes admission | Production admission enforcement of policy decisions and image signatures is not implemented |

## 5. Evidence retention

The workflow retains security reports and software supply-chain evidence as configured in the CI workflow.

- Security report artifacts have configured retention periods.
- SBOM artifacts have configured retention periods.
- Policy audit evidence is retained for 90 days.
- Generated policy evidence records repository, commit, workflow run, policy engine, evaluated workloads, violations, exception status, and evaluation results.

Artifact retention is workflow configuration, not a substitute for a complete enterprise audit-log management system.

## 6. Important limitations

- A successful CI policy evaluation proves only that the evaluated manifests passed the applicable policies.
- Current OPA CI evaluation covers the two demo Deployments, not every Kubernetes resource or a production cluster.
- Production image provenance rules require separate non-demo test inputs before their enforcement can be claimed as validated.
- The diagram's future-state approval, IaC, admission, and monitoring capabilities require additional implementation.
- This project demonstrates engineering controls and evidence generation. It does not establish RBI or PCI DSS compliance.

## AI Assistance and Attribution

AI tools assisted with technical research, documentation drafting,
troubleshooting and review. The learner is responsible for the
design decisions, implementation, execution, validation and
understanding of the work presented here. All implementation
claims are subject to the evidence and limitations documented
in this repository.
