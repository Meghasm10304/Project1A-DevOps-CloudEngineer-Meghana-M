# NovaPay Deliverable Tracker

**Review date:** 10 December 2026
**Review branch:** `main`
**Baseline branch:** `main`
**Scope:** Days 1–8. Later project days are intentionally outside this review.

This tracker separates design/documentation, implementation, validation and retained evidence. A design item is not marked implemented merely because its target-state specification exists.

## Day and deliverable status

| Day | Scope | Current status | Notes |
|---|---|---|---|
| Day 1 | Research foundation | Complete | RBI, PCI DSS and DORA research recorded; NovaPay scenario reviewed; TechWorld with Nana CI/CD video watched; source verification and regulatory applicability caveats documented. |
| Day 2 | D1 — Pipeline architecture | Complete | Eight-stage architecture v1, editable Draw.io source and matching high-resolution PNG completed. Eight stage specifications and all five required research topics documented. Target-state design is distinguished from implemented capabilities. |
| Day 3 | D1 — Stage specifications and CI | CI/CD security implementation merged into main; latest main-branch CI validation passed | Commit `c0dde44`. GitHub Actions Run #48 (`48329597267`) passed all five jobs on `main`. Maven build/tests, Docker smoke test, Syft SBOM, Trivy HIGH/CRITICAL enforcement, OWASP ZAP baseline and authenticated DAST High-risk enforcement, Pact contract verification, SonarQube analysis, dependency licence classification, OPA policy evaluation, Cosign image signing/signature verification and SLSA provenance signing/verification passed. Protected licence-review approval remains deferred; automated deployment and Kubernetes production admission enforcement remain unimplemented. Repository branch-protection and required-review settings must be independently verified. |

| Day 4 | D2 — Deployment strategies | Local Blue-Green and AWS K3s/Istio weighted-routing demonstrations implemented and documented | Local Minikube Blue-Green deployments, shared PostgreSQL persistence, cross-colour payment retrieval, manual Service switching and rollback verified. Separate AWS EC2-hosted K3s deployment includes Blue/Green Deployments, PostgreSQL and Redis StatefulSets with persistent volumes, Redis-backed cross-colour session validation, Istio Gateway and 90/10 weighted routing. The latest 100-request sample returned 91 Blue and 9 Green responses with zero failures; an earlier sample returned 88/12 with zero failures. Blue and Green used different immutable GHCR image digests; the distinct Green canary-v2 release rollout, application readiness, database health and release identity were verified. Manual Blue-only rollback returned 20/20 Blue responses. AWS is a single-node environment using local-path storage. Automated promotion/rollback, sustained-load availability validation, measured graceful draining, multi-node resilience and production-scale validation remain outstanding. |
| Day 5 | D3 — Compliance gates | Specification and policy implementation validated; production enforcement partially complete | Six-gate specification, remediation catalogue references, exception workflow, audit-event model, RBI/PCI engineering mapping and Mermaid orchestration diagram added. Three Rego modules and policy tests exist; latest local OPA validation passed 18/18 Rego tests, including six additional production image-provenance scenarios. Previously recorded Python policy and security report-gate results remain 36/36 and 29/29 respectively. Dedicated Checkov/IaC scanning, authenticated independent approvals, scheduled expiry notifications and Kubernetes admission enforcement are not implemented. Cosign image signing/signature verification and SLSA provenance signing/verification passed in CI Run #45. Numeric thresholds not independently verified in every scanner configuration. |
| Day 6 | D4 — Database migration | Strategy documented; expand migration and bidirectional compatibility tests validated locally | Expand-contract strategy and V1–V3 migration work are present. Local Testcontainers validation passed 54 unit tests and 18 integration tests across the targeted PaymentApiIT and DatabaseMigrationIT runs. Flyway successfully applied V1–V3; compatibility tests cover legacy failure_reason and modern failure_details inserts and updates. Illustrative large-table backfill, 100M+ row performance testing, independent live-version rollout and end-to-end production rollback are not validated. |
| Day 7 | D5 — Environment promotion | Four AWS K3s application environments deployed; manifests and promotion strategy documented; promotion remains manual | Dev, Staging, Preprod and Prod namespaces and API workloads are deployed on AWS K3s. Namespace quotas, LimitRanges, deployer ServiceAccounts, scoped RBAC and ConfigMaps are implemented. Separate PostgreSQL databases and Redis session namespaces are configured on shared data services. Reproducible manifests are maintained under `k8s/aws/environments/`. YAML resource counts and configuration example validated. CI/CD-driven promotion, protected environment approvals, Vault/AWS Secrets Manager integration, automated rollback and production-grade HA are not implemented. |

| Day 8 | D6 — Rollback specification | Rollback trigger taxonomy, execution workflow and alert configuration examples documented; live monitoring and automated rollback not deployed | Category A immediate, Category B escalated and Category C manual triggers are specified. The eight-step rollback workflow, error-budget burn-rate calculation, incident correlation and post-rollback verification are documented in `docs/06-rollback-specification/rollback-specification.md`. Prometheus alert-rule examples and Alertmanager routing template are maintained under `monitoring/`. YAML syntax and required document sections validated. Prometheus/Alertmanager deployment, metrics instrumentation, production SLO baselines and automated rollback remain outstanding. |

## Deliverable status

### D1 — Pipeline Architecture and CI/CD
- **Design:** Eight stages, stage inputs/outputs, gates, failure paths, target timings and tool rationale documented.
- **Implementation:** Maven build/test, Docker smoke test, Syft SPDX SBOM, Trivy vulnerability scanning with a separate report gate that blocks HIGH and CRITICAL findings, OWASP ZAP API baseline scanning with a separate report gate that blocks High-risk findings, Pact consumer/provider contract tests, branch-scoped SonarQube analysis, an independent OPA policy job and dependency licence classification are implemented. The licence validator blocks configured prohibited identifiers and reports review-required metadata separately. Protected licence-review approval before image publishing is deferred and is not implemented.
- **Validation:** The latest local Maven `verify` completed successfully with 54 unit tests and 18 integration tests passing, with no failures or errors. The Python policy suite passed 36 tests, and the security report-gate suite passed 29 local tests, including missing-file and malformed-JSON CLI regression tests. Python compilation checks passed. Pact consumer/provider verification and SBOM generation were validated. GitHub Actions Run #48 (`48329597267`) on commit `c0dde44` passed all five jobs on `main`, including authenticated and baseline ZAP scanning with High-risk enforcement, Trivy report enforcement, SonarQube analysis, OPA policy evaluation, GHCR image publishing, Cosign signing and verification, and SLSA provenance signing and verification. Four dependencies in the generated SBOM require manual licence assessment; these are not confirmed violations.
- **Gaps:** Protected licence-review approval remains deferred, and image publishing does not depend on a protected legal approval. Four dependencies still require manual licence assessment; these are not confirmed violations. The approval gate was deferred because the repository must remain private and the required private-repository deployment protection is unavailable under the current GitHub Free plan; a paid plan is outside project resources and public visibility is unacceptable. Automated deployment and Kubernetes production admission enforcement are not implemented. The SonarQube job is branch-scoped and does not run on `feat/day3-security-enforcement` under the current workflow conditions. Actual repository branch-protection settings, required reviews, signed-commit enforcement and direct-push restrictions must be verified separately from workflow YAML.

### D2 — Deployment Strategies
- **Design:** Blue-Green and Canary strategies, traffic progression, draining, metrics and rollback conditions documented.
- **Implementation:** Local Minikube Blue/Green and separate AWS EC2-hosted K3s deployments demonstrated. The AWS environment includes PostgreSQL and Redis StatefulSets, private GHCR image pulls, Redis-backed sessions, an Istio Gateway and a VirtualService for weighted Blue/Green traffic routing.
- **Validation:** Synthetic payment created through Blue and read through Green in the Minikube demonstration; Service selector rollback tested. On AWS K3s, Redis-backed session creation through one colour and retrieval through the other were verified. Istio 90/10 traffic routing was sampled across 100 requests (latest: 91 Blue, 9 Green, zero failures; earlier: 88 Blue, 12 Green, zero failures). The distinct Green canary-v2 image rollout succeeded; direct readiness returned UP, database health returned UP, and `/actuator/info` confirmed the expected release commit and track. Manual Blue-only rollback was validated separately (20/20 Blue responses). Redis Testcontainers integration tests verified session creation, retrieval and invalidation. Current local Maven verification passed 54 unit tests and 18 integration tests, with configured JaCoCo checks met.
- **Gaps:** Automated traffic shifting, health-based rollback, the four-phase canary progression, statistical promotion analysis (including confidence intervals and a rolling baseline), Argo CD integration, multi-node resilience, high availability and production-scale SLO/load validation remain outstanding. The AWS Blue and Green deployments use distinct immutable image digests, with Green canary-v2 release identity verified; promotion between phases is still manual. The Redis demonstration is not a highly available Redis cluster.

### D3 — Compliance Gates
- **Design:** Six-gate compliance specification added at `docs/03-compliance-gates/compliance-gate-specification.md`. It defines SAST, DAST, dependency/SBOM, licence, Kubernetes policy and IaC controls; numeric policy targets; remediation guidance; exception roles, approval targets and expiry; audit-event fields; and RBI/PCI engineering mappings.
- **Orchestration:** Mermaid gate orchestration diagram added at `docs/03-compliance-gates/diagrams/compliance-gate-orchestration.md`.
- **Implementation:** Three Rego policy modules, Python policy evaluation, manifest validation, exception validation, and JSON Schema-validated policy audit evidence are present. CI runs policy checks and retains audit evidence. Additional local Rego tests exercise production image provenance rules; production manifests are not yet evaluated by the CI policy job.
- **Validation:** Previously recorded local Python policy suite passed 36 tests and security report-gate suite passed 29 tests. OPA strict checks passed; latest Rego unit-test run passed 18/18, including GHCR/ECR digest acceptance, unapproved registry rejection, mutable image rejection, init-container enforcement and demo namespace exemption.
- **Gaps:** The six-gate specification includes target-state thresholds that are not all enforced today. Dedicated Checkov/Terraform scanning, authenticated independent approval, scheduled exception-expiry notifications and Kubernetes admission enforcement are not implemented. Cosign image signing and signature verification, and SLSA provenance signing and verification, passed in CI Run #45. The latest local Rego suite passed 18/18 tests. The current exception registry is manually maintained; licence REVIEW findings do not have a protected Legal approval dependency. This project does not claim RBI or PCI DSS compliance or certification.

### D4 — Database Migration Strategy
- **Design:** PostgreSQL expand-contract, compatibility matrix, backfill approach, tool comparison and operational runbook documented.
- **Implementation:** V1–V3 migrations and compatibility changes are present in the application.
- **Validation:** PostgreSQL Testcontainers integration tests pass in GitHub Actions. Run #22 completed 45 unit tests and 15 integration tests (60 total), including coverage for NULL synchronization and rejection of conflicting dual-column writes. [Workflow evidence](https://github.com/Meghasm10304/Project1A-DevOps-CloudEngineer-Meghana-M/actions/runs/47675695792). The batch example is documented with bounded batches, per-batch commits, throttling, idempotent predicates and a final consistency check.
- **Gaps:** The batched procedure has not been executed or load-tested; no 100M+ row benchmark, production-like lock/latency exercise, independent two-version rollout, pgroll proof of concept, contract execution or end-to-end database rollback is claimed. The contract SQL remains a non-applied reference.

### D5 — Environment Promotion
- **Design:** Dev, Staging, Pre-Production and Production environments, promotion gates, responsibilities, configuration hierarchy, secrets management, test-data controls, audit records and rollback approach documented.
- **Example:** Environment configuration example created at `docs/05-environment-promotion/examples/environment-config.yaml`; YAML syntax validation passed.
- **Implementation:** Four AWS K3s application environments are deployed in separate namespaces. Each has an API Deployment and Service, ResourceQuota, LimitRange, deployer ServiceAccount, namespace-scoped Role and RoleBinding, and environment ConfigMap. PostgreSQL databases and Spring Session Redis namespaces are separated by environment on shared data services. Kubernetes Secrets and GHCR pull credentials are provisioned separately. Reproducible manifests are maintained under `k8s/aws/environments/`.
- **Validation:** YAML parsing passed for all environment manifests: 4 Namespace resources, 24 environment resources, and 4 Deployments plus 4 Services. The environment ConfigMap example also passed YAML validation. AWS workloads and Redis-backed session isolation were previously validated on the cluster.
- **Gaps:** Promotion remains manual. GitHub Actions does not deploy or promote across environments. Protected environment approvals, Vault/AWS Secrets Manager integration, automated rollback, production-grade HA and production promotion validation remain outstanding.

### D6 — Rollback Specification
- **Design:** Category A immediate, Category B escalated and Category C manual rollback triggers documented with detection methods, example thresholds and response expectations.
- **Workflow:** Eight-step detect, correlate, freeze, rollback, verify, notify, incident-record and postmortem procedure documented.
- **Reliability:** Error-budget burn-rate formula, illustrative 99.9% SLO example, SLO-based rollback policy and incident-correlation dimensions documented.
- **Alerting examples:** Prometheus rollback alert rules and Alertmanager routing template added under `monitoring/`.
- **Validation:** Required specification sections and alert names checked; both YAML files parsed successfully with Python YAML.
- **Gaps:** Prometheus, Alertmanager and kube-state-metrics are not deployed or validated. NovaPay custom payment metrics are not yet instrumented. Alert expressions require validation against actual scraped metric names and labels. Production SLO baselines, alert receivers and automated alert-to-rollback execution remain outstanding.

## Evidence checklist

- [x] Research notes and learning-resource references recorded
- [x] Day 7 environment promotion strategy documented
- [x] Day 7 environment configuration example created and YAML syntax validated
- [x] Day 8 rollback specification and trigger taxonomy documented
- [x] Day 8 Prometheus alert-rule examples and Alertmanager routing template created
- [x] Day 8 alert configuration YAML syntax and required document sections validated
- [x] Eight-stage architecture and editable diagram source present
- [x] Eight stage-detail specifications present
- [x] GitHub Actions workflow present
- [x] Maven unit/integration test evidence recorded
- [x] OPA policy tests and audit-evidence schema validation implemented
- [x] Day 5 six-gate compliance specification and remediation guidance documented
- [x] Day 5 exception workflow and structured audit-event model documented
- [x] Day 5 RBI / PCI DSS engineering control mapping documented with applicability caveats
- [x] Day 5 compliance gate orchestration diagram created
- [x] Three Rego policy modules and local OPA test evidence recorded
- [x] Local Python policy and security test results recorded
- [x] Local Blue-Green demonstration and rollback evidence recorded
- [ ] Export and visually compare the final PNG against the editable Draw.io source
- [ ] Verify GitHub repository settings for branch protection, signed commits and required reviews
- [ ] Capture current workflow run links and artifact references for final submission
- [ ] Perform 100M+ row migration performance and rollback validation if required by the assessment

## Completion rule

Completion status must distinguish documented design, implemented configuration, tested behaviour and production deployment. Days 1–8 have the status and limitations recorded above; none should be described as fully production-complete solely because a design or example configuration exists. Later days remain outside this review until their deliverables are implemented and validated.
