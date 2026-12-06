
# Stage 8: Deployment & Verification

## Objective
Deploy NovaPay using GitOps practices, progressively route production traffic, and verify application health while minimizing downtime.

## Tools
| Tool | Purpose |
|---|---|
| Kubernetes | Run and manage application workloads |
| ArgoCD | Synchronize Kubernetes deployments from the GitOps repository |
| Istio | Manage traffic routing for canary and blue-green deployments |
| Prometheus | Monitor application and deployment metrics |
| GitHub Actions | Automate deployment verification and pipeline progression |

## Inputs
- Approved application image reference and immutable digest.
- GitOps repository and Kubernetes manifests.
- Kubernetes cluster and ArgoCD application configuration.
- Istio traffic-routing configuration.
- Smoke-test and synthetic transaction definitions.
- Prometheus monitoring endpoints and approved SLO thresholds.
- Previous stable deployment revision for rollback.

## Process
1. Update the GitOps repository with the approved application image digest and Kubernetes manifests.
2. ArgoCD synchronizes the desired configuration with the Kubernetes cluster.
3. Verify deployment status, readiness, and health checks.
4. Use Istio to route traffic progressively through canary or blue-green deployment strategies.
5. Run smoke tests and synthetic transactions against the deployed application.
6. Monitor error rate, latency, and service health using Prometheus.
7. Promote the deployment when verification checks pass.

## Quality Gates
- Kubernetes workloads must become healthy and ready within the configured deployment timeout.
- Smoke tests and synthetic transactions must pass.
- Error rate must remain below 0.1% during the observation window.
- Application latency must remain below the approved 200 ms threshold.
- Traffic promotion requires successful health, smoke-test, and monitoring checks.
- Rollback must be available before production traffic is shifted.
- Failed verification blocks deployment promotion.

## Failure Handling
- Deployment or readiness failure: stop traffic progression.
- Health check or smoke test failure: initiate automatic rollback to the previous stable version.
- Error rate or latency threshold breach: roll back the deployment and alert the SRE team.
- ArgoCD synchronization failure: inspect deployment status and configuration before retrying.

## Retry and Skip Logic
- Retry transient ArgoCD synchronization or Kubernetes API failures once after checking cluster health.
- Do not retry failed smoke tests or SLO breaches without investigating the cause.
- Do not skip readiness, smoke-test, or monitoring checks before traffic promotion.
- Stop traffic progression immediately when a rollback threshold is breached.
- If rollback cannot be completed automatically, stop further traffic changes and escalate to the SRE team.

## Output
- Deployment and synchronization status.
- Verified application image digest and version.
- Smoke test and synthetic transaction results.
- Deployment health and monitoring metrics.
- Rollback or promotion records.

## Implementation Status

- A local Minikube blue-green demonstrator is implemented in namespace `novapay-demo`, with separate Blue and Green application Deployments and a shared PostgreSQL StatefulSet/PVC.
- A synthetic payment was created through Blue and read through Green; the Service selector was manually switched and rollback to Blue was tested.
- Green has a separate `green-v2` image/release-metadata demonstration. Traffic switching is a manual Kubernetes Service selector update.
- This is not an Istio/Argo CD production rollout. Redis-backed sessions, canary progression, statistical analysis, automated traffic switching/rollback, Prometheus SLO evaluation and sustained-load zero-downtime testing are not implemented.
- No production zero-downtime guarantee is claimed.

## SLA
Design target: approximately 5 minutes, depending on deployment and verification time. This is not a measured or enforced CI SLA.

## Audit Evidence
Git SHA, image digest, GitOps commit, ArgoCD synchronization status, Istio traffic configuration, test results, monitoring metrics, rollback records, and workflow run ID.
