# NovaPay — Zero-Downtime CI/CD Pipeline

**Track:** DevOps & Cloud Engineer  
**Project:** Zero-Downtime CI/CD Pipeline with Compliance Gates for Banking Applications  
**Institution:** Zetheta Algorithms Private Limited

## Project Overview

NovaPay is a demonstration payment API and DevOps delivery platform developed against a 15-day DevOps & Cloud Engineer assessment.

The project explores secure CI/CD, software supply-chain controls, database migration strategies, Kubernetes deployment patterns, compliance-oriented policy checks, rollback automation, observability, incident response and infrastructure as code.

The implementation combines local validation with an AWS-hosted single-node K3s demonstration. Documentation distinguishes target-state architecture, implemented configuration, tested behaviour and production deployment. This is an engineering demonstration, not a certified banking platform or a claim of RBI or PCI DSS compliance.

## Project Status — 13 December 2026

| Day | Workstream | Status |
|---|---|---|
| 1 | Research foundation | Completed and documented |
| 2 | Pipeline architecture | Architecture and specifications completed |
| 3 | CI/CD and security controls | Implemented; latest main-branch CI validation passed |
| 4 | Blue-Green and Canary deployment | Local and AWS demonstrations validated |
| 5 | Compliance gates | Specification and policy implementation validated; enforcement gaps remain |
| 6 | Database migration | V1–V3 and compatibility testing validated; production-scale testing outstanding |
| 7 | Environment promotion | Four AWS K3s application environments deployed; promotion remains manual |
| 8 | Rollback specification | Monitoring and controlled rollback demonstration validated |
| 9 | Runbooks and incident response | Documentation reviewed and published |
| 10 | Observability and dashboards | Core monitoring and dashboard deliverables validated; production-readiness gaps remain |
| 11 | TRC presentation and IaC | Terraform, Helm and ArgoCD deliverables locally validated; 18-page TRC presentation PDF exported, validated and visually reviewed |
| 12 | Incident simulation | Tabletop scenarios and post-mortem documented; Alertmanager controller DRY_RUN validated; live rollback not demonstrated in this simulation |
| 13–15 | Integration, documentation and final validation | In progress |

For detailed completion criteria, evidence and limitations, see the [Deliverable Tracker](docs/deliverable-tracker.md).

## Architecture Overview

The project uses an eight-stage CI/CD architecture with security, policy and validation gates.

![NovaPay pipeline architecture](docs/01-pipeline-architecture/diagrams/architecture.png)

- [Editable architecture diagram](docs/01-pipeline-architecture/diagrams/architecture.drawio)
- [Architecture specification](docs/01-pipeline-architecture/architecture.md)
- [Pipeline stage specifications](docs/01-pipeline-architecture/stage-details/)

## Technology Stack

| Area | Technologies |
|---|---|
| Application | Java 21, Spring Boot, Maven |
| API and persistence | REST, PostgreSQL, Flyway |
| Session management | Redis, Spring Session |
| Containers | Docker, GitHub Container Registry |
| CI/CD | GitHub Actions |
| Security and supply chain | Syft, Trivy, OWASP ZAP, Pact, SonarQube, OPA, Cosign, SLSA provenance |
| Kubernetes | Minikube, AWS EC2, K3s |
| Deployment strategies | Blue-Green, Istio weighted routing |
| Infrastructure as Code | Terraform, Helm, ArgoCD manifests |
| Observability | Prometheus, Alertmanager, Grafana, kube-state-metrics |
| Testing | JUnit, Testcontainers, PostgreSQL, Redis |

## Application

NovaPay provides a Spring Boot payment API.

- **API base path:** `/api/v1/payments`
- **Payment states:** `PENDING`, `COMPLETED`, `FAILED`
- **Database migrations:** Flyway V1–V3
- **Health endpoints:** Spring Boot Actuator liveness and readiness
- **Session management:** Redis-backed Spring Session
- **Shutdown:** Graceful application shutdown configuration

See the [application README](app/README.md) for application-specific details.

## CI/CD and Security Validation

The GitHub Actions pipeline includes build and test, Docker smoke/security validation, policy evaluation, SonarQube analysis and image publishing.

The latest recorded main-branch validation is:

- **Workflow run:** [Run #55](https://github.com/Meghasm10304/Project1A-DevOps-CloudEngineer-Meghana-M/actions/runs/48624148071)
- **Commit:** `c37b434`
- **Result:** All five jobs passed.

Validated controls include Maven unit and integration tests, Pact consumer/provider verification, Docker smoke testing, Syft SBOM generation, Trivy vulnerability enforcement, authenticated and unauthenticated OWASP ZAP API scans, SonarQube quality-gate validation, OPA policy evaluation, dependency licence classification, Cosign image signing and verification, and SLSA provenance signing and verification.

Important limitations:

- Protected legal/licence-review approval is deferred.
- Four dependencies still require manual licence assessment; they are not confirmed violations.
- Automated deployment is not implemented.
- Production Kubernetes admission enforcement is not implemented.
- Repository branch-protection and required-review settings must be assessed separately from workflow YAML.

## Deployment Demonstrations

### Local Minikube

The local demonstration validates Blue-Green application deployments, shared PostgreSQL persistence, cross-colour payment retrieval, Service switching and manual rollback.

### AWS K3s and Istio

A separate single-node AWS EC2 environment demonstrates:

- K3s with Istio ingress and weighted traffic routing.
- Blue and Green application deployments using the same immutable GHCR image digest in the documented deployment evidence.
- PostgreSQL and Redis StatefulSets with persistent volumes.
- Redis-backed session creation, cross-colour retrieval and invalidation.
- Green canary release identity and readiness verification.
- Manual Blue-only rollback.

A 100-request sample demonstrated traffic distribution consistent with the configured 90/10 Blue-Green weights. Exact response counts are retained in the investigation record rather than presented as formal statistical validation.

The Green release reported readiness `UP`, database health `UP`, and the expected canary release identity. Manual Blue-only rollback was demonstrated; refer to retained evidence for the validation sample details.

These are demonstration results, not sustained-load, statistical promotion or production availability tests.

- [AWS K3s and Istio Canary Deployment](docs/06-aws-deployment/aws-k3s-istio-canary.md)
- [AWS deployment evidence](evidence/day4-aws/)

## Monitoring and Rollback

Prometheus, Alertmanager, kube-state-metrics and Grafana are used for the AWS monitoring demonstration.

Three Grafana dashboards cover engineering operations, management delivery metrics and regulatory evidence. Payment instrumentation is verified through Prometheus, with coverage limitations documented.

A controlled synthetic Alertmanager event demonstrated a controller-driven Istio traffic change from 90/10 to 100/0 Blue-only routing, followed by restoration to 90/10. The controller was returned to `DRY_RUN=true`.

The Prometheus-generated alert path has been validated in dry-run. A Prometheus-generated alert triggering an actual live traffic change has not been demonstrated.

- [Observability strategy](docs/07-observability/observability-strategy.md)
- [Monitoring and rollback implementation](docs/06-aws-deployment/monitoring-and-automated-rollback.md)
- [Observability evidence](evidence/day10-observability/)
- [AWS rollback evidence](evidence/day8-aws-monitoring/)

## Infrastructure as Code

Day 11 deliverables include:

- **Terraform:** Read-only inventory of existing EC2 instances. Formatting, validation and read-only planning passed; no infrastructure was provisioned or modified.
- **Helm:** Deployment and Service templates with environment values for dev, staging, preprod and prod. Lint and rendering passed for all four environments.
- **ArgoCD:** Four Application manifests validated for intended manual-sync configuration.

These deliverables have not been deployed to AWS. ArgoCD installation and private repository authentication have not been demonstrated. Helm resource names and Redis references require reconciliation before deployment.

See:
- [Terraform](pipeline/terraform/)
- [Helm chart](pipeline/helm/novapay/)
- [ArgoCD applications](pipeline/argocd/)

## Documentation and Evidence

| Area | Location |
|---|---|
| Pipeline architecture | [docs/01-pipeline-architecture](docs/01-pipeline-architecture/) |
| Deployment strategies | [docs/02-deployment-strategies](docs/02-deployment-strategies/) |
| Compliance gates | [docs/03-compliance-gates](docs/03-compliance-gates/) |
| Database migration | [docs/04-database-migration](docs/04-database-migration/) |
| Environment promotion | [docs/05-environment-promotion](docs/05-environment-promotion/) |
| AWS deployment | [docs/06-aws-deployment](docs/06-aws-deployment/) |
| Rollback specification | [docs/06-rollback-specification](docs/06-rollback-specification/) |
| Observability | [docs/07-observability](docs/07-observability/) |
| Runbooks | [runbooks](runbooks/) |
| Evidence | [evidence](evidence/) |
| Deliverable tracker | [docs/deliverable-tracker.md](docs/deliverable-tracker.md) |
| Research notes | [docs/research-notes.md](docs/research-notes.md) |
| AI attribution | [docs/AI-ATTRIBUTION.md](docs/AI-ATTRIBUTION.md) |

## Known Limitations

This repository documents a learning and engineering demonstration. It does not claim production banking readiness, RBI compliance, PCI DSS certification, multi-node high availability or proven zero-downtime behaviour under sustained production load.

Known outstanding areas include automated progressive delivery and promotion, Prometheus-triggered live rollback, production SLO approval, complete DORA event ingestion, multi-node resilience, production-scale database migration testing, protected licence approval, Kubernetes admission enforcement and deployment of the Day 11 IaC deliverables.

The incident tabletop and 18-page TRC presentation PDF are documented. The PDF has been exported, structurally validated and visually reviewed. Final submission validation remains in progress.

## AI Assistance and Attribution

AI tools assisted with technical research, documentation drafting, troubleshooting and review. The learner is responsible for the design decisions, implementation, execution, validation and understanding of the work presented here. All implementation claims are subject to the evidence and limitations documented in this repository.