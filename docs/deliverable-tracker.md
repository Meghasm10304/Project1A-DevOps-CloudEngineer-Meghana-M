# NovaPay Deliverable Tracker

**Review date:** 7 December 2026
**Review branch:** `feat/day3-security-enforcement`
**Baseline branch:** `main`
**Scope:** Days 1–7. Later project days are intentionally outside this review.

This tracker separates design/documentation, implementation, validation and retained evidence. A design item is not marked implemented merely because its target-state specification exists.

## Day and deliverable status

| Day | Scope | Current status | Notes |
|---|---|---|---|
| Day 1 | Research foundation | Complete | RBI, PCI DSS and DORA research recorded; NovaPay scenario reviewed; TechWorld with Nana CI/CD video watched; source verification and regulatory applicability caveats documented. |
| Day 2 | D1 — Pipeline architecture | Complete | Eight-stage architecture v1, editable Draw.io source and matching high-resolution PNG completed. Eight stage specifications and all five required research topics documented. Target-state design is distinguished from implemented capabilities. |
| Day 3 | D1 — Stage specifications and CI | CI security enforcement implemented and PR CI validation passed; remaining deliverables partial | GitHub Actions builds/tests, Docker smoke test, Syft SPDX SBOM, Trivy HIGH/CRITICAL report enforcement, OWASP ZAP API baseline with High-risk report enforcement, Pact consumer/provider contract tests, licence metadata classification and independent OPA policy job are implemented. Licence review approval, authenticated DAST and automated deployment remain outstanding. |
| Day 4 | D2 — Deployment strategies | Design documented; local Blue-Green demonstration partial | Blue-Green/Canary, Istio, Redis and statistical validation are specified. Local Minikube Blue/Green and manual selector rollback are demonstrated; production traffic management is not. |
| Day 5 | D3 — Compliance gates | Policy implementation partial | OPA/Rego evaluation, tests, manifest checks and JSON audit evidence are implemented in CI. Cosign, cluster admission enforcement and authenticated independent approval are not implemented. |
| Day 6 | D4 — Database migration | Strategy and examples documented; application migration partially implemented | Expand-contract strategy and V1–V3 migration work are present. Illustrative large-table backfill, 100M+ row performance testing and end-to-end production rollback are not validated. |
| Day 7 | D5 — Environment promotion | Strategy and configuration example documented; implementation not yet deployed | Four environments, promotion gates, approval roles, configuration hierarchy, secrets-management approach, test-data controls and audit requirements documented. YAML syntax validated. Automated promotion, environment approvals and secrets-manager integration are not implemented. |

## Deliverable status

### D1 — Pipeline Architecture and CI/CD
- **Design:** Eight stages, stage inputs/outputs, gates, failure paths, target timings and tool rationale documented.
- **Implementation:** Maven build/test, Docker smoke test, Syft SPDX SBOM, Trivy vulnerability scanning with a separate report gate that blocks HIGH and CRITICAL findings, OWASP ZAP API baseline scanning with a separate report gate that blocks High-risk findings, Pact consumer/provider contract tests, branch-scoped SonarQube analysis, an independent OPA policy job and dependency licence classification are implemented. The licence validator blocks configured prohibited identifiers and reports review-required metadata separately. Protected licence-review approval before image publishing is deferred and is not implemented.
- **Validation:** The security policy test suite passed 27 local Python unit tests, including licence CLI regression tests, and Python compilation checks passed. Pact consumer/provider tests and SBOM generation were validated. Four dependencies in the generated SBOM were classified as requiring manual licence review; these are not confirmed violations. The feature-branch pull request checks for the security-enforcement changes passed. SonarQube analysis did not run on this feature branch under the current workflow conditions.
- **Gaps:** Authenticated DAST, protected licence-review approval, automated deployment, image signing and production admission enforcement are not implemented. Four licence findings remain subject to manual assessment. Image publishing has no protected licence-review approval dependency. The approval gate was deferred because the repository must remain private and the required private-repository deployment protection is unavailable under the current GitHub Free plan; a paid plan is outside project resources and public visibility is unacceptable. The SonarQube job is branch-scoped and does not run on `feat/day3-security-enforcement` under the current workflow conditions. Actual repository branch-protection settings and required-review configuration must be verified separately from workflow YAML.

### D2 — Deployment Strategies
- **Design:** Blue-Green and Canary strategies, traffic progression, draining, metrics and rollback conditions documented.
- **Implementation:** Local Minikube Blue/Green Deployments, shared PostgreSQL state and manual Service selector switching demonstrated.
- **Validation:** Synthetic payment created through Blue and read through Green; selector rollback tested.
- **Gaps:** No Istio VirtualService, Argo CD, Redis sessions, automated traffic shift/rollback, Canary or production SLO/load validation.

### D3 — Compliance Gates
- **Design:** OPA, security controls, exception handling, audit evidence and RBI/PCI mapping documented.
- **Implementation:** OPA 1.23.0, three Rego policy files, Python validation/tests, selected Deployment manifest evaluation and JSON Schema-validated audit artifact implemented.
- **Validation:** Policy syntax/tests and evidence schema validation run in CI.
- **Gaps:** CI-time evaluation only; selected Deployment manifests only; no admission controller, Cosign, authenticated approval system or complete organisation-wide compliance attestation.

### D4 — Database Migration Strategy
- **Design:** PostgreSQL expand-contract, compatibility matrix, backfill approach, tool comparison and operational runbook documented.
- **Implementation:** V1–V3 migrations and compatibility changes are present in the application.
- **Validation:** PostgreSQL Testcontainers integration tests pass in GitHub Actions. Run #22 completed 45 unit tests and 15 integration tests (60 total), including coverage for NULL synchronization and rejection of conflicting dual-column writes. [Workflow evidence](https://github.com/Meghasm10304/Project1A-DevOps-CloudEngineer-Meghana-M/actions/runs/47675695792). The batch example is documented with bounded batches, per-batch commits, throttling, idempotent predicates and a final consistency check.
- **Gaps:** The batched procedure has not been executed or load-tested; no 100M+ row benchmark, production-like lock/latency exercise, independent two-version rollout, pgroll proof of concept, contract execution or end-to-end database rollback is claimed. The contract SQL remains a non-applied reference.

### D5 — Environment Promotion
- **Design:** Dev, Staging, Pre-Production and Production environments, promotion gates, responsibilities, configuration hierarchy, secrets management, test-data controls, audit records and rollback approach documented.
- **Example:** Environment configuration example created at `docs/05-environment-promotion/examples/environment-config.yaml`; YAML syntax validation passed.
- **Implementation:** Documentation and illustrative configuration only. No automated multi-environment deployment, production approval gates or Vault integration is claimed.
- **Gaps:** Environment provisioning, deployment automation, RBAC enforcement, secrets-manager integration and production promotion validation remain outstanding.

## Evidence checklist

- [x] Research notes and learning-resource references recorded
- [x] Day 7 environment promotion strategy documented
- [x] Day 7 environment configuration example created and YAML syntax validated
- [x] Eight-stage architecture and editable diagram source present
- [x] Eight stage-detail specifications present
- [x] GitHub Actions workflow present
- [x] Maven unit/integration test evidence recorded
- [x] OPA policy tests and audit-evidence schema validation implemented
- [x] Local Blue-Green demonstration and rollback evidence recorded
- [ ] Export and visually compare the final PNG against the editable Draw.io source
- [ ] Verify GitHub repository settings for branch protection, signed commits and required reviews
- [ ] Capture current workflow run links and artifact references for final submission
- [ ] Perform 100M+ row migration performance and rollback validation if required by the assessment

## Completion rule

Days 1–6 are not to be described as fully production-complete. The project has substantial implementation and local validation, with the gaps above remaining explicit. Do not mark later days complete in this tracker.
