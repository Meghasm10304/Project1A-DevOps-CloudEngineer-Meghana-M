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
| Day 3 | Pipeline stages and CI/CD | Partially implemented | Maven build/tests, Docker smoke test, Syft SBOM, Trivy baseline scan, SonarQube and OPA CI job run. Pact, DAST and automated deployment are not implemented. |
| Day 4 | Deployment strategies | Partially implemented | Local Minikube Blue-Green deployment, shared PostgreSQL state, manual service switch and rollback demonstrated. Istio, Canary, Redis and automated rollback remain outstanding. |
| Day 5 | Compliance gates | Partially implemented | OPA/Rego checks, Python tests, selected manifest evaluation and JSON audit evidence run in CI. Cosign, admission enforcement and authenticated independent approvals are not implemented. |
| Day 6 | Database migration | Partially implemented | PostgreSQL expand-contract strategy, V1–V3 migration work, compatibility matrix and runbook exist. 100M+ row performance and end-to-end production rollback are not validated. |
| Days 7–15 | Remaining assessment work | Not started / outside current scope | Environment promotion, rollback specification, runbooks, observability, TRC presentation, incident simulation, integration review and final submission remain for later days. |

## Current implementation evidence

- GitHub Actions Run #22 completed successfully: 60 tests passed (45 unit tests and 15 PostgreSQL integration tests).
- GitHub Actions workflow includes Build and Test, Docker Build/Smoke/Security, OPA Policy Gate and SonarQube Analysis jobs.
- Latest workflow run [#22](https://github.com/Meghasm10304/Project1A-DevOps-CloudEngineer-Meghana-M/actions/runs/47675695792) completed successfully for all four jobs: Build and Test, Docker Build/Smoke/Security, OPA Policy Gate and SonarQube Analysis.
- Trivy is currently configured as a non-blocking baseline scan (`exit-code: 0`); a successful job is not evidence of zero vulnerabilities.
- Local Minikube Blue-Green behavior has been demonstrated, but production traffic management and sustained-load zero-downtime behavior have not been proven.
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

## Completion rule

Days 1–6 must not be described as fully production-complete until the outstanding implementation, validation and evidence items in the [deliverable tracker](docs/deliverable-tracker.md) are addressed. Later days are intentionally not marked complete during the Day 6 review.
