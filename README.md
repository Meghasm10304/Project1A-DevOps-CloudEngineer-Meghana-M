# Project1A - DevOps & Cloud Engineer: Zero-Downtime CI/CD Pipeline

**Track:** DevOps & Cloud Engineer  
**Project:** Zero-Downtime CI/CD Pipeline with Compliance Gates for Banking Applications  
**Institution:** Zetheta Algorithms Private Limited

## Project status — Day 6 review

This repository is being developed progressively against the 15-day assessment. The status below distinguishes documented design from implemented and validated work. A green CI run does not mean every target-state pipeline stage or production capability is complete.

| Day | Workstream | Status | Current evidence / remaining work |
|---|---|---|---|
| Day 1 | Research and foundation | Documentation and source verification complete | RBI, PCI DSS and DORA research recorded; scenario reviewed; CI/CD video watched; source and applicability caveats documented. |
| Day 2 | Pipeline architecture | Architecture and research deliverables complete | Eight-stage architecture v1, matching editable Draw.io and high-resolution PNG, eight stage specifications and five research topics documented. Implementation gaps remain explicitly identified. |
| Day 3 | Pipeline stages and CI/CD | CI/CD implementation merged; main-branch CI passed | Maven build/tests, Docker smoke test, Syft SBOM, Trivy HIGH/CRITICAL enforcement, OWASP ZAP High-risk enforcement, SonarQube, OPA policy evaluation, Pact contract tests and dependency licence classification are implemented. Authenticated DAST has been added locally and is pending fresh CI validation; protected licence-review approval is deferred, and automated deployment remains unimplemented. |
| Day 4 | Deployment strategies | AWS K3s and Istio canary deployment demonstrated | Local Minikube Blue-Green and AWS K3s Blue/Green deployments, PostgreSQL, Redis-backed sessions, private GHCR pulls, Istio 90/10 traffic routing and canary validation demonstrated. Manual rollback validation is documented. Both colours currently use the same image digest; automated rollback and production-scale resilience remain outstanding. |
| Day 5 | Compliance gates | Specification and policy implementation partially complete | Six-gate specification, remediation guidance, exception workflow, audit-event model, RBI/PCI engineering mapping and orchestration diagram documented. Three Rego modules, policy tests, Python policy evaluation, exception validation and JSON audit evidence implemented. Dedicated Checkov/IaC scanning, cluster admission enforcement, and authenticated independent approvals remain unimplemented. Cosign image signing and signature verification, and SLSA provenance signing and verification, passed in CI Run #45; some documented thresholds are target-state requirements, not enforced CI gates. |
| Day 6 | Database migration | Partially implemented | PostgreSQL expand-contract strategy, V1–V3 migration work, compatibility matrix and runbook exist. 100M+ row performance and end-to-end production rollback are not validated. |
| Days 7–15 | Remaining assessment work | Not started / outside current scope | Environment promotion, rollback specification, runbooks, observability, TRC presentation, incident simulation, integration review and final submission remain for later days. |

## Current implementation evidence

- GitHub Actions Run #22 completed successfully: 60 tests passed (45 unit tests and 15 PostgreSQL integration tests).
- GitHub Actions Run #37 completed successfully on `main` after Day 3 merge commit `533b83b`.
- GitHub Actions Run #45 (`48272346476`) passed all five jobs on commit `37d121d`, validating Cosign image signing/signature verification and SLSA provenance signing/verification. Run #45 predates the local authenticated DAST additions and is not evidence that authenticated DAST has passed CI.
- GitHub Actions workflow includes Build and Test, Docker Build/Smoke/Security, OPA Policy Gate and SonarQube Analysis jobs.
- [GitHub Actions Run #37](https://github.com/Meghasm10304/Project1A-DevOps-CloudEngineer-Meghana-M/actions/runs/47997633060) passed all five jobs.
- Trivy scans operating-system packages and application libraries. A separate Python report gate blocks HIGH and CRITICAL findings; LOW, MEDIUM and UNKNOWN findings are report-only. The Trivy action itself remains configured with `exit-code: '0'` so the report can be uploaded before policy evaluation.
- OWASP ZAP performs an unauthenticated OpenAPI-driven API baseline scan. A separate Python report gate blocks High-risk findings (`riskcode=3`); Informational, Low and Medium findings are report-only.
- Dependency licence classification is implemented separately from container vulnerability scanning. Configured prohibited licence identifiers are blocked; ambiguous or incomplete licence metadata is reported for human review. Four dependencies remain subject to manual assessment. Protected licence-review approval is deferred.
- Missing, malformed, empty or invalid Trivy/ZAP reports cause their respective report gates to fail. ZAP scanner or report-generation failure is also explicitly enforced.
- The SBOM and Trivy/ZAP reports are uploaded as the `novapay-container-security-reports` artifact with 30-day retention. Evidence upload occurs before the report-gate steps.
- The Docker security job is a dependency of GHCR image publishing. A failed security gate therefore prevents the dependent image-publishing job from proceeding. This does not represent an automated deployment gate.
- Local Minikube Blue-Green behavior and AWS K3s/Istio weighted traffic routing with manual rollback have been demonstrated. Production traffic management and sustained-load zero-downtime behavior have not been proven.
- Database migration integration tests exist, but large-table backfill performance and production rollback have not been demonstrated.

## Navigation

- [Pipeline Architecture](docs/01-pipeline-architecture/architecture.md)
- [Pipeline Stage Specifications](docs/01-pipeline-architecture/stage-details/)
- [Deployment Strategies](docs/02-deployment-strategies/)
- [Compliance Gates](docs/03-compliance-gates/)
- [Database Migration](docs/04-database-migration/)
- [Environment Promotion](docs/05-environment-promotion/)
  - [Promotion Strategy](docs/05-environment-promotion/environment-promotion.md)
  - [Environment Configuration Example](docs/05-environment-promotion/examples/environment-config.yaml)
- [Rollback Specification](docs/06-rollback-specification/)
- [Runbook & Playbook](docs/07-runbook-playbook/)
- [Observability](docs/08-observability/)
- [Deliverable Tracker](docs/deliverable-tracker.md)
- [Research Notes](docs/research-notes.md)
- [AI Attribution](docs/AI-ATTRIBUTION.md)
- [AWS K3s and Istio Canary Deployment](docs/06-aws-deployment/aws-k3s-istio-canary.md)

## Completion rule

Days 1–6 must not be described as fully production-complete until the outstanding implementation, validation and evidence items in the [deliverable tracker](docs/deliverable-tracker.md) are addressed. Later days are intentionally not marked complete during the Day 6 review.
