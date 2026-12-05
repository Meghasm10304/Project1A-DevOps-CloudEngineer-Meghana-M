# NovaPay Digital Bank: CI/CD Pipeline Architecture

## 1. Purpose and Scope

This document defines the eight-stage CI/CD architecture for NovaPay, including pipeline controls, selected tools, quality gates, artifact management, deployment strategies, rollback conditions and audit evidence.

The architecture describes the intended system design and operational requirements.

## 2. Architecture Overview

The pipeline moves a change from a reviewed source revision to a verified deployment candidate. Every stage produces evidence, and a failed mandatory gate prevents promotion.

### 2.1 Eight-stage flow

1. **Source Control & Trigger** — GitHub branch and pull-request controls, signed commits, protected branches and webhook/workflow triggers.
2. **Build & Compilation** — GitHub Actions builds the Java application, runs unit tests and coverage checks, creates a versioned container image and records build provenance.
3. **Static Analysis & SAST** — SonarQube Community Build evaluates maintainability and configured security rules.
4. **Dependency & Container Scanning** — Trivy scans dependencies and the built image; Syft generates a software bill of materials (SBOM). Stages 3 and 4 can run in parallel after the build.
5. **Integration & Contract Testing** — Pact verifies consumer/provider contracts; integration tests use an isolated application and database test environment.
6. **Dynamic Analysis & DAST** — OWASP ZAP scans a running test/staging deployment, including authenticated and OpenAPI-driven scans.
7. **Policy & Compliance Gates** — Open Policy Agent (OPA) evaluates deployment policy; Cosign verifies image signatures and provenance before promotion.
8. **Deployment & Verification** — Argo CD reconciles Kubernetes manifests; Istio manages blue-green or canary traffic; smoke tests and service-level indicators determine success or rollback.

### 2.2 Pipeline flow

```text
GitHub push / pull request / release tag
                  |
        1. Source control
                  |
        2. Build, unit tests,
        coverage and image
                  |
          +-------+-------+
          |               |
  3. SonarQube       4. Trivy + Syft
      SAST             image/deps + SBOM
          |               |
          +-------+-------+
                  |
       5. Integration + Pact
                  |
          Test deployment
                  |
          6. OWASP ZAP
                  |
       7. OPA + Cosign gate
                  |
       8. Argo CD + Istio
                  |
      Smoke / synthetic tests
                  |
        Production monitoring
             |         |
           Pass      Failure
             |         |
        Continue     Rollback
```

### 2.3 Key design principles

- **Fail closed:** mandatory security, test and policy gates block promotion when they fail or cannot produce required evidence.
- **Parallel where safe:** SAST and image/dependency scanning start after the build and can execute concurrently.
- **Immutable promotion:** build once; promote the same image digest through environments. Do not rebuild separately for production.
- **Traceability:** every artifact is associated with the Git commit SHA, semantic version, build timestamp and CI run identifier.
- **Least privilege and separation of duties:** CI build permissions, policy approval and production deployment permissions are separated. Production approval is not granted to the same untrusted pull-request context that builds code.
- **Recoverability:** deployment health and SLO breaches trigger automated traffic rollback where the failure class supports it.
- **Evidence by default:** retain test reports, coverage, SAST/DAST reports, SBOM, vulnerability results, signature/provenance verification and deployment history.

## 3. Stage Quality Gates

| Stage | Required gate |
|---|---|
| 1. Source control | Signed commits (GPG or SSH); protected main branch; no direct pushes; pull-request review; required checks; controlled push, PR and tag triggers. |
| 2. Build | Build and unit tests pass; line coverage at least 80%; branch coverage at least 70%; dependency lock/version control; SemVer plus build metadata; image tagged with immutable Git SHA. |
| 3. SAST | 0 Critical findings; no more than 2 High findings; new-code technical debt ratio at most 5%; configured banking-focused rules for sensitive data, encryption and injection risks. |
| 4. Dependency/container | 0 Critical CVEs; block High findings when CVSS is greater than 8.0; produce CycloneDX or SPDX SBOM; enforce prohibited GPL-family licence policy; record base-image provenance. |
| 5. Integration/contract | All required tests pass; Pact contracts match; API backward compatibility is maintained; database integration uses controlled test data; compare performance against an agreed baseline. |
| 6. DAST | No unresolved Critical or High findings under the assessment's OWASP Top 10 gate; run passive and active scans, authenticated scans and OpenAPI/API scans; document false-positive review and approval. |
| 7. Policy/compliance | OPA policy passes; image signature and provenance verify; deployment configuration is checked against mapped RBI and PCI-DSS controls; enforce separation of duties. |
| 8. Deployment/verification | Blue-green or canary procedure completes; smoke and synthetic transactions pass; SLOs remain within thresholds; automated rollback is available and tested. |

A false-positive exception must include the finding, affected component, justification, owner, approver, expiry/review date and retained evidence. Exceptions must not silently turn off a gate.

## 4. Tool Selection and Alternatives

The selections below prioritise assessment alignment, security capability, maintainability and operational practicality.

| Area | Selected tool(s) | Alternatives considered | Reason for selection and limitation |
|---|---|---|---|
| Source control | Git + GitHub | GitLab, Bitbucket | Already hosts the project and integrates directly with GitHub Actions. Signed commits and branch protection depend on repository settings and plan capabilities. |
| CI orchestration | GitHub Actions | Jenkins, GitLab CI | The project already has a working Actions workflow; no separate CI server is needed for the demonstrator. |
| Build | Java 21 + Maven + Docker BuildKit | Gradle; other container builders | Matches the existing Spring Boot application and supports repeatable builds, tests and image creation. |
| SAST | SonarQube Community Build | Semgrep Community Edition | SonarQube is selected because the assessment asks for quality profiles, quality gates and technical-debt tracking. Semgrep is strong for focused pattern-based security rules but is not the primary choice for the required maintainability/debt gate. Community Build has feature limitations, including no native pull-request analysis/decoration; do not describe paid-edition features as available. |
| Dependency/image scan + SBOM | Trivy + Syft | Grype; Trivy SBOM generation | Trivy provides vulnerability scanning for dependencies and container images; Syft is a dedicated SBOM generator. Grype is a viable alternative scanner, but using both scanners initially would add duplicate findings and configuration without a demonstrated need. |
| Contract/integration tests | Pact + Docker Compose for local demonstrator | Spring Cloud Contract; ephemeral Kubernetes namespace | Pact directly addresses consumer-driven contract testing in the assessment. Docker Compose makes a repeatable database-backed test environment practical without claiming a Kubernetes test cluster exists. In a production implementation, run the tests in an ephemeral namespace. |
| DAST | OWASP ZAP | Burp Suite Enterprise | ZAP is open-source and automatable in CI. Authenticated and OpenAPI scans require deliberate test-account and API-spec configuration; scanning must target a controlled test environment. |
| Policy | OPA | Kyverno | OPA is selected for expressive Rego policy evaluation and reusable policy tests. Kyverno is a strong Kubernetes-native alternative; using both at the start would duplicate policy enforcement. |
| Image signing | Cosign | Notary | Cosign provides a practical image-signing and verification workflow for OCI images. Signing keys/identity and trust policy must be managed securely. |
| GitOps deployment | Argo CD | Flux | Argo CD provides visible Git-to-cluster reconciliation and deployment history; it requires a Kubernetes environment and is a target design until a cluster is configured. |
| Traffic management | Istio | NGINX Ingress, Gateway API implementations | Istio supports traffic splitting and controlled blue-green/canary rollout. It adds operational complexity and is only justified where those traffic controls are available and tested. |
| Observability | Prometheus + Grafana | Cloud-native monitoring stacks | Provides metrics collection and dashboards for deployment verification and SLO monitoring. Alerting and rollback automation still require explicit rules and integration. |

### 4.1 SonarQube Community Build decision

SonarQube Community Build is the primary SAST/quality-analysis choice for this design because the assessment specifically requires quality profiles, quality gates and technical-debt measurement. Semgrep Community Edition remains a reasonable supplementary option for custom security-pattern rules, but it does not replace the required maintainability and debt reporting in this design.

The Community Build limitation must be stated accurately: it does not provide native pull-request analysis/decoration. The demonstrator can run analysis from GitHub Actions and enforce the available project quality gate, but it must not claim paid-edition branch/PR features. If a required metric or security rule is unavailable in the chosen edition, record the gap and implement a transparent supplementary check rather than pretending the gate is covered.

## 5. Artifact Identity and Promotion

- Use semantic versioning for release identity (for example, `1.2.0`).
- Add build metadata such as the CI run number or timestamp where appropriate.
- Tag the container image with the full Git commit SHA; use the immutable image digest for promotion and deployment verification.
- Generate an SBOM for the image and retain it with the build evidence.
- Sign the image with Cosign after the build and verify the signature before deployment.
- Do not use the mutable `latest` tag as a production deployment reference.
- Promote the same image digest from development to staging and production.

## 6. Deployment and Verification Model

The production target is Kubernetes with Argo CD and Istio. Both blue-green and canary strategies are supported by the design; their detailed topology, traffic progression, draining and rollback procedures are documented separately under `docs/02-deployment-strategies/`.

The assessment's blue-green topology uses `novapay-prod-blue` and `novapay-prod-green` application namespaces with a shared `novapay-shared` data namespace. Istio changes traffic routing to the verified colour. Redis-backed distributed sessions support continuity across application instances. In-flight HTTP requests should be drained for approximately 30–60 seconds; settlement jobs may require up to five minutes.

Canary progression is controlled by measured health, not elapsed time alone. The assessment specifies progressive traffic exposure (1–2%, 5–10%, 25–50%, then 100%) with observation windows and error-rate/latency criteria. Statistical comparison uses the rolling seven-day baseline, 95% confidence intervals, Welch's t-test for latency and chi-square analysis for error-rate proportions. If traffic volume is too low for meaningful inference, the rollout must pause for additional evidence rather than treating an underpowered sample as a pass.

### 6.1 Rollback signals

Category A signals require immediate automated rollback (target under 60 seconds): HTTP 5xx above 5% for 60 seconds, three consecutive health-check failures, OOM, CrashLoopBackOff or database connection-pool exhaustion.

Category B signals require rollback within 15 minutes: p99 latency above twice baseline for five minutes, error-budget burn above 10x for 10 minutes, transaction success dropping by more than 2%, or CPU above 90% / memory above 85% sustained for five minutes.

Category C issues require manual assessment. Rollback restores traffic to the previous stable version; it does not automatically reverse a database schema change. Database changes must use an expand-migrate-contract approach and remain backward-compatible during rollout.

## 7. Failure and Notification Strategy

- **Source/build/test/SAST/scan/integration/DAST failure:** stop promotion, retain reports and notify the code owner. A failed gate must identify the failing check and remediation evidence.
- **Policy/signature/compliance failure:** reject the deployment; retain policy decision and signature-verification evidence; route any exception through an authorised compliance process.
- **Deployment health/SLO failure:** pause or reverse traffic according to the rollback category; alert the SRE/on-call owner and preserve rollout metrics and events.
- **External service unavailable:** fail closed for mandatory controls. A retry is allowed only for transient infrastructure errors and must be bounded; do not retry a genuine security finding into a pass.

## 8. Evidence and Audit Outputs

Each pipeline run should retain, as applicable:

- Git commit SHA, PR/release reference, workflow run ID and build metadata.
- Build logs, unit/integration test reports and line/branch coverage reports.
- SonarQube analysis result and quality-gate status.
- Trivy vulnerability report and Syft SBOM (CycloneDX or SPDX).
- Pact verification results and API compatibility report.
- OWASP ZAP report, scan configuration and documented false-positive decisions.
- OPA policy decision output and Cosign signature-verification result.
- Deployment revision, image digest, traffic-shift events, smoke/synthetic test results, SLO metrics and rollback events.

Evidence must be attributable to the exact artifact digest and deployment revision. Retention periods should be set by the organisation's compliance and audit policy.

## 9. Diagram Reference

The architecture diagram is maintained as an editable Draw.io file:

`docs/01-pipeline-architecture/diagrams/architecture.drawio`

Export a PNG from Draw.io only when a static image is required for submission. The editable `.drawio` file remains the source of truth for diagram changes.

## 10. Implementation Validation Record

**Validation date:** 5 December 2026

This section records implementation evidence collected during the NovaPay project execution. It distinguishes locally validated functionality from the remaining target architecture.

### 10.1 Validated implementation

| Area | Validation performed | Result |
|---|---|---|
| Spring Boot migration | Migrated application to Spring Boot 4.0.10 and Spring Framework 7.0.11 | Passed |
| Maven build | Executed `mvn clean verify` | Passed |
| Unit tests | 45 tests executed | 45 passed |
| Integration tests | 12 tests executed using PostgreSQL Testcontainers | 12 passed |
| Database migrations | Flyway validated and applied two migrations | Passed |
| Code coverage | JaCoCo coverage checks | Passed |
| Docker image | Built and started the migrated application image | Passed |
| Readiness check | Called `/actuator/health/readiness` against the running container | HTTP 200; database and readiness UP |
| GitHub Actions | CI Run #16 on the migration branch | Build/test and Docker/security jobs passed |
| Local Trivy scan | Scanned Alpine OS packages and the application JAR for Critical, High and Medium vulnerabilities | 0 findings in the selected severity levels |

### 10.2 CI execution evidence

- Repository: `Meghasm10304/Project1A-DevOps-CloudEngineer-Meghana-M`
- Branch: `fix/spring-boot-4-security-upgrade`
- Previous branch commit: `28b9267`
- Workflow trigger and ignore-rule commit: `0543c7a`
- GitHub Actions run: [NovaPay CI Pipeline - Run #16](https://github.com/Meghasm10304/Project1A-DevOps-CloudEngineer-Meghana-M/actions/runs/47534793307)
- Build and test job: Passed.
- Docker build and smoke test: Passed. The CI security job completed and uploaded security evidence; its Trivy scan is in baseline collection mode (exit-code 0), so this does not establish that the CI image passed vulnerability thresholds.
- SonarQube analysis: Skipped by the existing main-branch-only job condition. This is not evidence of a successful SonarQube analysis on the migration branch.

### 10.3 Remaining implementation work

The following capabilities remain part of the target architecture and must not be represented as completed production deployments until separately implemented and verified:

- SonarQube analysis and quality-gate validation on an eligible run.
- Pact consumer/provider contract verification.
- OWASP ZAP dynamic application security testing.
- Open Policy Agent policy evaluation.
- Cosign image signing and signature verification.
- Kubernetes deployment using Argo CD.
- Istio blue-green and canary traffic management.
- Production monitoring, SLO verification and automated rollback.

### 10.4 Evidence and limitations

Build logs, test reports, Docker smoke-test output, Trivy reports and any generated SBOM artifacts should be retained with their corresponding workflow run.

The local Trivy result above applies only to the selected Critical, High and Medium severities. It does not establish that the image has zero vulnerabilities at every severity level.

The current implementation is a validated project demonstrator. The remaining target architecture is documented separately and is not claimed to be a live production banking environment.
