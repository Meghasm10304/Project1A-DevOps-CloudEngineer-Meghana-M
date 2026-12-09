# Compliance Gate Orchestration

The diagram shows the target release-control flow and evidence retention. It distinguishes the target architecture from controls currently implemented.

```mermaid
flowchart TD
    A[Developer commit / pull request] --> B[Build, unit and integration tests]
    B --> C[Generate application SBOM]
    C --> D[G1: SAST - SonarQube]
    D --> E[Build container and smoke test]
    E --> F[G2: DAST - OWASP ZAP]
    E --> G[Generate container SBOM - Syft]
    G --> H[G3: Dependency scan - Trivy]
    C --> I[G4: Licence classification]
    J[Kubernetes manifests] --> K[G5: OPA / Rego policy gate]
    L[Terraform / cloud / deployment config] --> M[G6: IaC security scan]
    F --> N{All mandatory gates pass?}
    H --> N
    I --> N
    K --> N
    M --> N
    D --> N
    N -->|No| O[Block release and retain reports]
    O --> P[Remediate and rerun]
    P --> B
    N -->|Yes| Q[Publish immutable image]
    Q --> R[Deployment approval and promotion]
    R --> S[Deploy to target environment]
    S --> T[Post-deployment verification and monitoring]

    U[Exception request] --> V[Independent security / service / legal approval]
    V --> W[Scoped, time-bound exception registry]
    W --> K
    W --> X[Audit record and expiry]
    X --> Y[Expiry invalidates waiver; gate blocks again]

    D --> Z[(Audit evidence store)]
    F --> Z
    H --> Z
    I --> Z
    K --> Z
    M --> Z
    V --> Z
    Q --> Z
```

## Current implementation boundary

- Implemented in CI: SAST job, ZAP API scan/report gate, SBOM generation, Trivy report gate, licence classification, OPA policy evaluation, Python policy tests, exception validation, and JSON audit evidence.
- Proposed or incomplete: exact SonarQube numeric profile verification, Medium thresholds, mandatory Legal approval, Checkov/Terraform scan, authenticated exception workflow, automated expiry notifications, Kubernetes admission enforcement of image signatures. Authenticated DAST has been added locally and awaits fresh CI validation.
- The current `publish-image` job depends on build/test, Docker smoke/security, policy gate, and SonarQube analysis. The six-gate diagram is the target architecture; G6 is not currently a CI job.
