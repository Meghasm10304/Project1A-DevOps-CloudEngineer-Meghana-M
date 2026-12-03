# NovaPay Digital Bank: CI/CD Pipeline Architecture

## 1. Executive Summary
This document outlines the production-grade, zero-downtime CI/CD pipeline for NovaPay Digital Bank. The pipeline transforms manual SSH deployments into an automated, secure, and compliant delivery system capable of multiple daily deployments with five-nines (99.999%) availability.

## 2. Architecture Overview
The pipeline consists of **8 Canonical Stages** designed to ensure security, compliance, and reliability at every step.

### 2.1 High-Level Flow
1.  **Source Control:** Code is pushed to GitHub; Pull Requests trigger the pipeline.
2.  **Build:** Code is compiled and packaged into a signed Docker image.
3.  **Security Scanning (Parallel):** 
    *   **SAST:** Static code analysis for logic flaws.
    *   **Container Scan:** Image scanning for known vulnerabilities (CVEs).
4.  **Integration Testing:** Verifying service interactions using contract testing.
5.  **Dynamic Analysis (DAST):** Runtime scanning of the deployed staging environment.
6.  **Policy & Compliance:** Automated checks against RBI/PCI-DSS rules using OPA/Kyverno.
7.  **Deployment:** Zero-downtime deployment via ArgoCD using Blue-Green or Canary strategies.
8.  **Verification:** Post-deployment smoke tests and SLO monitoring.

### 2.2 Key Design Principles
*   **Security as Code:** No manual approvals for security checks; gates are hard blocks.
*   **Parallel Execution:** SAST and Container Scanning run simultaneously to reduce lead time.
*   **Immutable Artifacts:** The same Docker image is promoted from Dev → Staging → Production.
*   **Automated Rollback:** Immediate rollback triggers on health check failures (Category A).

## 3. Failure Path Strategy
*   **Security Failures:** Pipeline stops immediately. Developer notified via Slack.
*   **Compliance Failures:** Deployment rejected. CISO alerted for manual exception.
*   **Operational Failures:** Auto-rollback initiated within 60 seconds. SRE On-Call alerted.

## 4. Tools Landscape
*   **CI/CD Engine:** GitHub Actions
*   **GitOps/Deployment:** ArgoCD, Istio
*   **Security:** Semgrep (SAST), Trivy (Scan), OWASP ZAP (DAST), OPA (Policy)
*   **Observability:** Prometheus, Grafana

## 5. Diagram Reference
See `diagrams/pipeline-architecture-v1.png` for the visual representation of this architecture.

## Validation
- [x] YAML syntax validated using standard linter.
- [x] All 8 stages in `stage-details/` have corresponding jobs in `novapay-ci.yml`.
- [x] No secrets committed; placeholders used for external tools.
- [x] Job dependencies (`needs`) ensure correct execution order.