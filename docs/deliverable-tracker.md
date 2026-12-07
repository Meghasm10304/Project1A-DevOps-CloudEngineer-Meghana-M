# NovaPay Deliverable Tracker

**Review date:** 7 December 2026
**Repository branch:** `main`  
**Scope:** Days 1–7. Later project days are intentionally outside this review.

This tracker separates design/documentation, implementation, validation and retained evidence. A design item is not marked implemented merely because its target-state specification exists.

## Day and deliverable status

| Day | Scope | Current status | Notes |
|---|---|---|---|
| Day 1 | Research foundation | Complete | RBI, PCI DSS and DORA research recorded; NovaPay scenario reviewed; TechWorld with Nana CI/CD video watched; source verification and regulatory applicability caveats documented. |
| Day 2 | D1 — Pipeline architecture | Complete | Eight-stage architecture v1, editable Draw.io source and matching high-resolution PNG completed. Eight stage specifications and all five required research topics documented. Target-state design is distinguished from implemented capabilities. |
| Day 3 | D1 — Stage specifications and CI | Specifications documented; CI implementation partial | GitHub Actions builds/tests, Docker smoke test, Syft SBOM, non-blocking Trivy baseline, OWASP ZAP API baseline scan with retained reports, branch-scoped SonarQube analysis and independent OPA policy job are implemented. ZAP finding thresholds and automated deployment are not implemented. |
| Day 4 | D2 — Deployment strategies | Design documented; local Blue-Green demonstration partial | Blue-Green/Canary, Istio, Redis and statistical validation are specified. Local Minikube Blue/Green and manual selector rollback are demonstrated; production traffic management is not. |
| Day 5 | D3 — Compliance gates | Policy implementation partial | OPA/Rego evaluation, tests, manifest checks and JSON audit evidence are implemented in CI. Cosign, cluster admission enforcement and authenticated independent approval are not implemented. |
| Day 6 | D4 — Database migration | Strategy and examples documented; application migration partially implemented | Expand-contract strategy and V1–V3 migration work are present. Illustrative large-table backfill, 100M+ row performance testing and end-to-end production rollback are not validated. |
| Day 7 | D5 — Environment promotion | Strategy and configuration example documented; implementation not yet deployed | Four environments, promotion gates, approval roles, configuration hierarchy, secrets-management approach, test-data controls and audit requirements documented. YAML syntax validated. Automated promotion, environment approvals and secrets-manager integration are not implemented. |

## Deliverable status

### D1 — Pipeline Architecture and CI/CD
- **Design:** Eight stages, stage inputs/outputs, gates, failure paths, target timings and tool rationale documented.
- **Implementation:** Maven build/test, Docker smoke test, Syft SBOM, non-blocking Trivy baseline, OWASP ZAP API baseline scan and report retention, branch-scoped SonarQube analysis (including the active feature branch) and independent OPA policy job implemented.
- **Validation:** Local `mvn clean verify` passed 61 tests (45 unit and 16 integration), including malformed-query and security-header regression coverage. GitHub Actions PR Run #26 passed Build and Test, OPA Policy Gate and Docker Smoke/Security; ZAP JSON/HTML reports were retained as an artifact. Run #26 predates the latest API error-handling and response-header fixes, so a fresh CI/ZAP run is still required to validate those fixes.
- **Gaps:** Trivy vulnerability thresholds and ZAP Critical/High finding thresholds are not blocking; authenticated DAST and automated deployment are absent; Sonar requires the self-hosted runner and configured secrets on this feature branch; actual repository branch-protection settings are not established by workflow YAML.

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
