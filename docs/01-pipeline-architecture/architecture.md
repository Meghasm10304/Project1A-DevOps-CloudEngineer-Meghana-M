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

### 2.2 Target-state pipeline flow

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

### 2.3 Current GitHub Actions execution model

The target-state flow above is not the same as the workflow currently implemented. The checked-in `.github/workflows/novapay-ci.yml` currently executes as follows:

1. **`build-test`** runs `mvn -B -ntp clean verify`. Unit tests, PostgreSQL Testcontainers integration tests, database migration tests and JaCoCo checks all run inside this job. It uploads test/coverage inputs and the application JAR.
2. **`docker-smoke`** starts only after `build-test` succeeds. It builds and starts the Docker Compose application, checks readiness and application info, submits a synthetic payment, generates an SPDX JSON SBOM with Syft, and runs Trivy. The Trivy action generates its report with `exit-code: '0'`; a separate Python report gate blocks HIGH and CRITICAL findings. LOW, MEDIUM and UNKNOWN findings are report-only. The SBOM and security reports are retained for 30 days.
3. **`sonar-analysis`** also depends on `build-test`, so it can run alongside `docker-smoke`. Its condition permits push events to `main`, `fix/spring-boot-4-security-upgrade` and `feature/zero-downtime-db-migration`. The active database-migration feature branch is included so its changes receive SAST analysis; the job still depends on the self-hosted SonarQube runner and repository secrets.
4. **`policy-gate`** has no `needs` dependency and therefore runs independently. It validates policy code/manifests and produces schema-validated JSON audit evidence, retained for 90 days. It does not wait for the Docker or Sonar job.
5. The `docker-smoke` job runs two OWASP ZAP API scans against the running CI application using its OpenAPI specification. The unauthenticated baseline scan and the authenticated scan are both executed. For authenticated scanning, the workflow obtains a Keycloak JWT through the client-credentials flow and supplies it through the `Authorization` header. JSON and HTML reports from both scans are uploaded with the SBOM and Trivy report. Separate Python report gates block High-risk findings (`riskcode=3`); Informational, Low and Medium findings are report-only. Missing, malformed, empty or invalid reports fail the applicable report gate. ZAP scan execution and report-generation failures also fail the job after the evidence-upload step. There is no automated deployment job, and the policy result is not consumed by a deployment job.

Consequently, Stage 5 integration tests execute during the build job, before the Docker smoke/security job; they do not execute after the container scan as the target-state diagram suggests. Stages 3 and 4 can run in parallel on pushes to the three branches allowed by the Sonar job's condition. The diagram remains a target-state architecture, not a literal rendering of the current workflow DAG.

### 2.4 Key design principles

- **Fail closed:** mandatory security, test and policy gates block promotion when they fail or cannot produce required evidence.
- **Parallel where safe:** SAST and image/dependency scanning start after the build and can execute concurrently.
- **Immutable promotion:** build once; promote the same image digest through environments. Do not rebuild separately for production.
- **Traceability:** every artifact is associated with the Git commit SHA, semantic version, build timestamp and CI run identifier.
- **Least privilege and separation of duties:** CI build permissions, policy approval and production deployment permissions are separated. Production approval is not granted to the same untrusted pull-request context that builds code.
- **Recoverability:** deployment health and SLO breaches trigger automated traffic rollback where the failure class supports it.
- **Evidence by default:** retain test reports, coverage, SAST/DAST reports, SBOM, vulnerability results, signature/provenance verification and deployment history.

## 3. Stage Quality Gates

The following table defines the target-state quality gates. It is not a claim that every listed control is currently implemented. Current implementation and enforcement status are recorded in Sections 10.2–10.5 and the individual stage specifications.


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

**Validation date:** 6 December 2026

This record separates verified project-demonstrator functionality from the target architecture. A successful local test or workflow job is not evidence of production deployment or regulatory compliance.

### 10.1 Application and test validation

| Area | Verified state |
|---|---|
| Runtime | Java 21; Spring Boot 4.0.10; Spring Framework 7.0.11 |
| Build | Maven `clean verify` passed |
| Unit tests | 45 passed |
| Integration tests | 15 passed using PostgreSQL Testcontainers 1.21.4 and PostgreSQL 16 |
| Total tests | 60 passed in GitHub Actions Run #22 (`47675695792`): 45 unit and 15 integration tests; 0 failures |
| Database | Flyway migrations V1, V2 and V3 are present; database-backed integration tests passed |
| Coverage | JaCoCo configured with minimum 80% line and 70% branch coverage |
| Container | Docker image build and application smoke checks passed in the validated workflow |
| Health | Readiness and application-info endpoints returned successful responses in the smoke test |

### 10.2 Current CI workflow

- The `build-test` job runs `mvn -B -ntp clean verify` and uploads Surefire/Failsafe reports, JaCoCo outputs and the application JAR. Local Maven verification and GitHub Actions test results are recorded separately as validation evidence.
- `docker-smoke` depends on `build-test`; it starts the Compose application, checks readiness and application info, submits a synthetic payment, generates an SPDX JSON SBOM using Syft and runs Trivy.
- The Trivy action is configured with `exit-code: '0'` to allow report generation and evidence upload. A separate Python report gate blocks HIGH and CRITICAL findings. LOW, MEDIUM and UNKNOWN findings are report-only. Missing, malformed, empty or invalid reports fail the gate.
- OWASP ZAP runs unauthenticated and authenticated API scans against the running Docker Compose application using `/v3/api-docs`. The authenticated scan obtains a Keycloak JWT through the client-credentials flow and supplies it through the `Authorization` header. JSON and HTML reports are generated for both scans and uploaded with the SBOM and Trivy report. Separate Python report gates block High-risk findings (`riskcode=3`); Informational, Low and Medium findings are report-only. Missing, malformed, empty or invalid reports fail the applicable gate. ZAP scan execution and report-generation failures also fail the job after evidence upload.
- The SBOM and Trivy/ZAP reports are uploaded as `novapay-container-security-reports` with 30-day retention. Evidence upload runs before the report-gate steps.
- The `docker-smoke` job is a required dependency of the image-publishing job. A failed Trivy or ZAP report gate therefore prevents the dependent image-publishing job from proceeding. GHCR publishing is restricted to pushes to `main`; this is not an automated deployment.
- `sonar-analysis` depends on `build-test`, uses the self-hosted SonarQube runner and is enabled for pushes to `main`, `fix/spring-boot-4-security-upgrade` and `feature/zero-downtime-db-migration`, subject to the workflow condition and runner/secrets being available. It does not run for every feature branch.
- `policy-gate` runs independently of the other jobs, executes the security report-gate unit tests and policy validation, and retains JSON audit evidence for 90 days. It is not connected to an automated deployment job.

### 10.3 Policy-gate implementation and limits

OPA 1.23.0 is used with Python 3.13, PyYAML 6.0.3 and jsonschema 4.25.1. The workflow runs Python tests, validates the two NovaPay Deployment manifests, checks and tests Rego policies, generates JSON audit evidence and validates it against JSON Schema Draft 2020-12.

The implemented policies cover workload security settings, pod hardening, resource requests/limits, health probes and image registry/digest requirements. `validate_manifests.py` prepares the Blue and Green Deployment manifests as JSON inputs; `policy_evaluator.py` evaluates `data.main.deny`; and `generate_audit_evidence.py` records policy results, unresolved violations, matched exceptions, commit identity and workflow metadata. Exception records are checked against their schema and require exact scope matching; unknown and non-waivable violations cannot be waived by the evaluator.

This is CI-time policy evaluation over the selected Deployment manifests, not a Kubernetes admission controller or a complete evaluation of every resource. Cosign image signing and signature verification, together with SLSA provenance signing and verification, have passed in CI. Authenticated independent production approval remains unimplemented.

### 10.4 Kubernetes and AWS deployment validation

Two separate Kubernetes demonstrations were completed.

**Local Minikube demonstration**

A local Minikube cluster was used to demonstrate separate Blue and Green Deployments in namespace `novapay-demo`, backed by a shared PostgreSQL StatefulSet and persistent volume. A synthetic payment was created through Blue and read through Green. The Service selector was manually switched to Green and rolled back to Blue.

**AWS K3s and Istio demonstration**

An AWS EC2 environment running K3s and Istio was used to demonstrate Blue-Green application deployments and weighted traffic routing. An Istio VirtualService configured a 90/10 Blue/Green traffic split. Request sampling showed traffic distribution consistent with the configured weights; the sample was not treated as formal statistical validation.

A manual rollback changed traffic to 100% Blue, and the 90/10 configuration was subsequently restored.

Redis-backed session continuity was demonstrated by creating a session through Blue, retrieving it through Green and validating session invalidation.

Prometheus, Grafana and Alertmanager were deployed in the AWS environment. A manually injected Alertmanager alert triggered an actual traffic-routing change. The Prometheus-generated alert path was validated in dry-run mode; live Prometheus-triggered automated rollback remains outstanding.

Argo CD manifests were prepared and locally validated, but Argo CD has not been installed or synchronised against the AWS cluster.

These demonstrations validate selected deployment and recovery behaviours. They do not establish a highly available production environment, statistically validated canary rollout, five-nines availability or fully automated production rollback.

### 10.5 Remaining target-state work

The following capabilities remain outstanding or only partially validated:

- Protected-branch enforcement and signed-commit enforcement.
- Formal licence-policy enforcement and authorised exception approval.
- Authenticated production separation-of-duties approval.
- Kubernetes admission-controller enforcement.
- Argo CD installation, repository connection and live GitOps synchronisation.
- Statistically validated canary analysis using a seven-day baseline, 95% confidence intervals, Welch's t-test and chi-square analysis.
- Live Prometheus-triggered automated traffic rollback.
- Production-scale sustained-load and zero-downtime validation.
- Validation of database migration and rollback procedures against a production-like large-table workload.

The following are implemented or demonstrated and must not be described as outstanding: CI-time Trivy HIGH/CRITICAL report enforcement, OWASP ZAP API baseline scanning, OPA CI policy evaluation, AWS K3s/Istio traffic routing, Redis-backed session continuity, and the documented monitoring and alerting deployment.

The project remains a demonstrator with clearly identified implementation boundaries. No claim of RBI approval, PCI DSS certification or production-grade five-nines availability is made.

### 10.6 Evidence and interpretation

Retain the exact workflow run, commit SHA, test reports, JaCoCo report, SBOM, Trivy JSON, OPA audit artifact and local Minikube validation notes with the submission. The workflow's Trivy baseline result is not a zero-vulnerability certification. A passing test suite is not proof of production availability, five-nines reliability, RBI compliance or PCI DSS certification.

The project is a validated demonstrator with partially implemented controls. Target-state capabilities and limitations are explicitly identified rather than represented as production-complete.

## AI Assistance and Attribution

AI tools assisted with technical research, documentation drafting,
troubleshooting and review. The learner is responsible for the
design decisions, implementation, execution, validation and
understanding of the work presented here. All implementation
claims are subject to the evidence and limitations documented
in this repository.

## Related documents

- [Stage 8: Deployment and verification](stage-details/stage-08-deployment.md)
- [Blue-Green deployment strategy](../02-deployment-strategies/blue-green.md)
- [Canary deployment strategy](../02-deployment-strategies/canary.md)
- [Compliance gate specification](../03-compliance-gates/compliance-gate-specification.md)
- [Observability strategy](../07-observability/observability-strategy.md)
- [Rollback specification](../06-rollback-specification/rollback-specification.md)
- [Deployment runbook](../../runbooks/deployment-runbook.md)
