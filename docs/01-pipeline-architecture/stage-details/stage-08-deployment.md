# Stage 8: Deployment & Verification

## Objective

Deploy NovaPay using controlled Kubernetes rollout strategies, progressively route traffic, and verify application health while minimizing downtime.

The project contains local Minikube Blue-Green and AWS K3s/Istio demonstrations. These demonstrate deployment and traffic-management capabilities separately from the GitHub Actions CI pipeline. Automated CI-to-cluster deployment is not implemented.

## Tools

| Tool | Purpose |
|---|---|
| Kubernetes | Run and manage application workloads |
| Minikube | Local Kubernetes Blue-Green demonstration |
| K3s | Lightweight Kubernetes environment on AWS EC2 |
| Istio | Manage ingress and weighted Blue-Green/Canary traffic routing |
| PostgreSQL | Persist payment application data |
| Redis | Share application session state across deployment versions |
| GitHub Actions | Build, test, secure and publish application images |
| Prometheus | Intended monitoring and SLO evaluation; not implemented in the current deployment demonstration |
| ArgoCD | Intended GitOps synchronization; not implemented |

## Inputs

- Application image reference and immutable digest.
- Blue and Green Kubernetes Deployment manifests.
- Kubernetes cluster and namespace configuration.
- Istio Gateway, VirtualService and traffic-routing configuration for the AWS demonstration.
- PostgreSQL and Redis configuration.
- Smoke-test and synthetic transaction definitions.
- Health and readiness endpoints.
- Previous stable deployment configuration for rollback.
- Monitoring and SLO thresholds for a future production implementation.

## Process

1. Build and verify the application image through GitHub Actions.
2. Publish the verified image to GHCR with a commit tag and immutable digest.
3. Prepare the deployment manifests and required application configuration.
4. Deploy Blue and Green application workloads to the Kubernetes environment.
5. Verify pod readiness and application health.
6. Configure the Kubernetes Service or Istio VirtualService to direct traffic to the intended version.
7. For the AWS demonstration, configure weighted traffic distribution between Blue and Green.
8. Validate payment API behaviour and shared persistent application state.
9. Test rollback by changing the traffic distribution back to the stable version.
10. Retain deployment configuration, test output and traffic-validation evidence.

## Quality Gates

- Kubernetes application pods must become ready.
- Application readiness and liveness checks must pass.
- Application workloads must use the expected image reference.
- PostgreSQL connectivity and payment persistence must work.
- Redis-backed sessions must be accessible across Blue and Green where shared sessions are configured.
- Traffic routing must direct requests to the intended deployment versions.
- Rollback must restore traffic to the selected stable version.
- A failed deployment verification must prevent further traffic promotion.
- Production traffic promotion must not be claimed as automated unless an automated deployment controller and verification workflow are implemented.

The following are intended production SLO targets, not currently enforced deployment gates:

- Error rate below 0.1% during the observation window.
- Application latency below the approved 200 ms threshold.
- Automated promotion only after health, smoke-test and monitoring checks pass.

## Failure Handling

- Deployment or readiness failure: stop traffic progression and investigate pod events, logs and configuration.
- Application health failure: do not promote the affected version.
- PostgreSQL connection failure: investigate database readiness, credentials and connectivity.
- Redis session failure: investigate Redis readiness, authentication and session configuration.
- Traffic-routing failure: inspect Istio Gateway, VirtualService and destination configuration.
- Rollback failure: stop further traffic changes and restore the last known working routing configuration manually.
- Image-pull failure: verify the image digest, registry credentials and Kubernetes pull secret.

## Retry and Skip Logic

- Retry transient Kubernetes API or image-pull failures only after investigating the underlying cause.
- Do not retry confirmed application failures without correcting the cause.
- Do not skip readiness or application health checks.
- Do not promote traffic while the selected version is unhealthy.
- If automated rollback is unavailable, perform and verify the rollback manually.
- Do not describe a manually operated deployment demonstration as automated CI/CD deployment.

## Output

- Kubernetes deployment and pod status.
- Application health and readiness results.
- Image tag and immutable digest.
- Service and Istio traffic-routing configuration.
- Blue-Green or Canary traffic-validation results.
- PostgreSQL persistence and Redis session-validation results.
- Rollback evidence.
- GitHub Actions build and image-publication evidence.

## Implementation Status

**Status: Local Minikube Blue-Green and AWS K3s/Istio traffic-management demonstrations are implemented. Automated deployment from GitHub Actions, GitOps synchronization and production SLO-based promotion are not implemented.**

### Local Minikube Blue-Green implementation

- A local Minikube Kubernetes cluster is used for the deployment demonstration.
- The `novapay-demo` namespace contains separate Blue and Green application Deployments.
- Both application versions connect to a shared PostgreSQL 16 StatefulSet and persistent volume claim.
- The Blue Deployment uses `novapay/payments-api:local`.
- The Green Deployment uses `novapay/payments-api:green-v2` and the release metadata value `green-v2-demo`.
- A Green preview Service permits testing the Green Deployment separately from the main application Service.
- A synthetic payment was created through Blue and retrieved through Green using the shared database.
- The main Kubernetes Service selector was switched between Blue and Green and switched back to demonstrate manual rollback.
- Readiness and liveness checks and the shared database connection were verified during the demonstration.
- The Blue and Green image references use different release identifiers, but this does not establish a functional application-code upgrade.

### AWS K3s and Istio implementation

- A separate AWS EC2 environment runs Ubuntu 24.04.5 LTS with K3s.
- Istio 1.32.1 is installed, with the `novapay-demo` namespace configured for sidecar injection.
- Blue and Green NovaPay application workloads are deployed in the AWS Kubernetes environment.
- PostgreSQL and Redis are deployed with persistent storage.
- Istio ingress is configured through an Istio Gateway and NodePort.
- The Istio VirtualService was configured for a weighted Blue-Green/Canary distribution of 90% Blue and 10% Green.
- A 100-request sample produced approximately 89/11 and a later evidence sample produced 88/12. These are observed sample distributions, not a guarantee of exact percentages for every request window.
- A rollback test changed traffic to 100% Blue; a 50-request validation sample routed all requests to Blue.
- The 90/10 configuration was restored after rollback validation.
- An external request to the application information endpoint returned HTTP 200 through the Istio ingress path.
- Redis-backed session sharing was validated by creating a demo session through Blue and retrieving it through Green.
- The session was invalidated and a subsequent retrieval returned the expected not-found result.

### Not implemented or not verified

- GitHub Actions does not automatically deploy the published image to Minikube or AWS K3s.
- ArgoCD GitOps synchronization is not implemented.
- AWS traffic weights can be configured manually. Controller-driven Istio rollback was also demonstrated using a synthetic alert submitted directly to Alertmanager.
- The complete Prometheus-generated, metrics-driven alert-to-rollback path has not yet been demonstrated. Automated progressive delivery and production SLO-based promotion remain unimplemented.
- Prometheus-driven SLO evaluation and automated promotion are not implemented.
- No sustained-load test establishes zero-downtime behaviour under production-like traffic.
- The AWS demonstration does not establish a production zero-downtime guarantee.
- Production approval and Kubernetes admission enforcement are not integrated into the deployment environment.

### Evidence and limitations

The Minikube demonstration establishes local Blue-Green deployment mechanics, shared database state and manual Service-based switching and rollback.

The AWS demonstration establishes K3s deployment, Istio weighted traffic routing, manual rollback, PostgreSQL-backed application persistence and Redis-backed cross-version session sharing.

These demonstrations are separate from the GitHub Actions image-publication pipeline. They do not establish automated GitOps deployment, automated progressive delivery, production SLO enforcement, regulatory compliance certification or a production zero-downtime guarantee.

## SLA

Design target: approximately 5 minutes, depending on deployment and verification time. This is not a measured or enforced CI or deployment SLA.

## Audit Evidence

Retain the Git SHA, image digest, Kubernetes Deployment and Service manifests, Istio Gateway and VirtualService configuration, pod readiness results, application health responses, traffic-distribution samples, PostgreSQL persistence validation, Redis session-sharing validation, rollback results and relevant workflow run references.

## AI Assistance and Attribution

AI tools assisted with technical research, documentation drafting,
troubleshooting and review. The learner is responsible for the
design decisions, implementation, execution, validation and
understanding of the work presented here. All implementation
claims are subject to the evidence and limitations documented
in this repository.

## Related documents

- [Pipeline architecture](../architecture.md)
- [Blue-Green deployment strategy](../../02-deployment-strategies/blue-green.md)
- [Canary deployment strategy](../../02-deployment-strategies/canary.md)
- [Rollback specification](../../06-rollback-specification/rollback-specification.md)
- [AWS monitoring and automated rollback evidence](../../06-aws-deployment/monitoring-and-automated-rollback.md)