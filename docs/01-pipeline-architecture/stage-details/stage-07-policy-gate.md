# Stage 7: Policy & Compliance Gates

## Purpose
To enforce Kubernetes security policies and regulatory compliance (RBI/PCI-DSS) before deployment.

## Tool
*   **OPA (Open Policy Agent)** / **Kyverno**
*   **Cosign** (Image Signing Verification)

## Why This Tool?
Policy-as-code ensures that no non-compliant manifest can be deployed. It provides an audit trail for regulators.

## Specification
*   **Input:** Kubernetes Manifests, Signed Docker Image.
*   **Output:** Compliance Evidence Log.
*   **Quality Gates:**
    *   All OPA Rego policies pass (e.g., no privileged containers).
    *   Image signature is verified.
    *   RBI/PCI-DSS mapping is complete.
*   **Failure Path:** Deployment rejected. CISO alerted.
*   **Duration:** ~1 minute.