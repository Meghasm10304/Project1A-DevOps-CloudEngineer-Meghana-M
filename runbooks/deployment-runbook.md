# NovaPay Deployment Runbook

## 1. Purpose and Scope

This runbook defines the repeatable deployment and verification procedure for the NovaPay Payments API.

The documented AWS demonstration environment uses:
- Ubuntu EC2 with single-node K3s.
- Kubernetes namespace: `novapay-demo`.
- Istio ingress gateway and VirtualService-based traffic management.
- Blue-Green application deployments.
- Weighted canary traffic, with a documented baseline of 90% Blue and 10% Green.
- PostgreSQL and Redis workloads.
- Private GitHub Container Registry (GHCR) images.
- Prometheus monitoring and an automated rollback controller.

This is an operational runbook for the demonstrated environment, not a claim of production high availability. The current AWS environment is single-node and uses local-path storage.

## 2. Deployment Roles

| Role | Responsibility |
|---|---|
| Deployment operator | Executes the deployment and records evidence. |
| Application owner | Confirms release identity and application health. |
| Database owner | Reviews migration compatibility and database health. |
| Incident lead | Coordinates response if deployment causes an incident. |
| Reviewer | Reviews deployment evidence and approves progression where required. |

For a small demonstration deployment, one person may perform multiple roles. Record the actual operator and reviewer.

## 3. Pre-Deployment Checklist

Complete all eight checks before changing production-facing traffic.

| # | Check | Required evidence | Pass condition |
|---|---|---|---|
| 1 | Release identity | Git commit SHA, workflow run URL, release notes | Intended commit and successful CI run are identified. |
| 2 | Image integrity | Immutable GHCR image digest and signature/provenance verification results | Required verification passes; image is referenced by digest. |
| 3 | Configuration and secrets | Reviewed manifests and Secret names/keys, never secret values | Required configuration exists; no credentials are committed or printed. |
| 4 | Database readiness | PostgreSQL pod, PVC, readiness and migration evidence | Database is ready, storage is bound, and migration compatibility is reviewed. |
| 5 | Redis readiness | Redis pod, PVC and health evidence | Redis is ready and session storage is available when required. |
| 6 | Cluster and routing health | Node readiness, namespace pods, Services, Gateway and VirtualService | Cluster is healthy; Blue is available; routing is understood. |
| 7 | Monitoring and rollback readiness | Prometheus targets/rules, Alertmanager and rollback-controller health | Monitoring is reachable and rollback safeguards are understood. |
| 8 | Approval and recovery plan | Change record, operator/reviewer acknowledgement, previous known-good digest | Deployment is authorized and a recovery path is available. |

**Decision:** If any mandatory check fails, stop. Record the failed check, evidence, owner and remediation. Do not proceed to traffic changes.

## 4. Deployment Procedure

### Step 1 — Confirm the target environment

Connect to the approved AWS deployment host and verify the Kubernetes context and namespace.

```bash
kubectl config current-context
kubectl get nodes -o wide
kubectl get namespace novapay-demo --show-labels
kubectl get pods -n novapay-demo -o wide
```

**Decision:**
- Unexpected context, node or namespace: stop.
- Node is `NotReady`: investigate before deployment.
- Correct context and healthy node: continue.

### Step 2 — Verify the current Blue release

```bash
kubectl get deployments,pods,services -n novapay-demo -o wide
kubectl get virtualservice novapay-routing -n novapay-demo -o yaml
kubectl get gateway -n novapay-demo
```

Confirm Blue has at least one available replica and that the current traffic destination is understood.

**Decision:**
- Blue has no available replicas: stop; do not shift traffic.
- VirtualService differs from the approved baseline: investigate and record the difference.
- Existing service is healthy and recoverable: continue.

### Step 3 — Verify the candidate image

1. Identify the intended immutable GHCR image digest.
2. Confirm it belongs to the intended repository and release.
3. Confirm required CI, security scanning, signing and provenance verification results.
4. Confirm the cluster can authenticate to the private registry.

```bash
kubectl get secret ghcr-pull -n novapay-demo
kubectl describe pods -n novapay-demo
```

Do not print, copy into logs, or commit registry credentials.

**Decision:**
- Image verification fails or the image cannot be pulled: stop.
- Digest and required verification evidence are valid: continue.

### Step 4 — Review database and session dependencies

```bash
kubectl get statefulsets,pods,pvc -n novapay-demo
```

Confirm:
- PostgreSQL is ready and its persistent volume is bound.
- Flyway migration changes are reviewed for compatibility with the currently running release.
- Redis is ready when Redis-backed sessions are required.
- Existing application sessions and database records will not be unintentionally discarded.

**Decision:**
- Dependency unavailable or migration is not backward-compatible: stop and resolve.
- Dependencies healthy and migration reviewed: continue.
- Never delete a PVC as a routine deployment or rollback step.

### Step 5 — Deploy the candidate to the inactive color

1. Update the inactive color's deployment manifest to the approved immutable image digest.
2. Review the manifest diff.
3. Apply only the reviewed manifest.
4. Wait for rollout completion.

Example for a Green candidate:

```bash
kubectl diff -f k8s/aws/application.yaml
kubectl apply -f k8s/aws/application.yaml
kubectl rollout status deployment/novapay-green -n novapay-demo --timeout=180s
kubectl get pods -n novapay-demo -o wide
```

Use the actual inactive color and manifest appropriate to the release. Do not blindly apply a manifest that changes both colors or shared infrastructure.

**Decision:**
- Rollout fails: inspect pod events and logs; keep traffic on the healthy color.
- Candidate is ready: continue to application verification.
- Never shift traffic to an unready candidate.

### Step 6 — Verify the candidate before traffic exposure

Verify readiness, logs and application endpoints using the candidate's preview Service or another approved internal test path.

```bash
kubectl get pods -n novapay-demo
kubectl describe deployment novapay-green -n novapay-demo
kubectl logs deployment/novapay-green -n novapay-demo --tail=100
```

Verify the available application endpoints:
- `/actuator/health`
- `/actuator/health/liveness`
- `/actuator/health/readiness`
- `/actuator/info`

Perform an approved payment API smoke test using non-production test data.

**Decision:**
- Readiness, health, logs or smoke tests fail: do not expose the candidate.
- All checks pass: continue to canary traffic.

### Step 7 — Introduce weighted canary traffic

1. Confirm both colors are healthy.
2. Review the current Istio VirtualService.
3. Apply the approved initial canary split. The demonstrated baseline is 90% Blue and 10% Green.
4. Confirm the resulting routing configuration.

```bash
kubectl get virtualservice novapay-routing -n novapay-demo -o yaml
```

Observe:
- Request success and 5xx rate.
- Request latency, including p99 where available.
- Blue and Green request volumes.
- Available replicas and pod restarts.
- Application and proxy logs.

Record the observation window and sample size. A small synthetic sample is not proof of sustained production performance.

**Decision:**
- Error rate, latency or availability breaches the approved threshold: stop progression and initiate rollback.
- Monitoring is unavailable or inconclusive: hold the current safe split; do not increase Green traffic.
- Increase Green traffic only after evidence review and approval.
- Full Green cutover requires explicit approval and successful verification.

### Step 8 — Complete deployment or roll back

If all approved canary checks pass:
1. Obtain the required release approval.
2. Apply the approved final traffic split.
3. Verify the routing configuration.
4. Continue monitoring through the agreed observation window.
5. Record the final image digest, traffic split and verification evidence.

If a rollback condition is met, follow Section 6.

## 5. Post-Deployment Verification

| Verification | Expected outcome | Evidence to retain |
|---|---|---|
| Deployment rollout | Intended candidate pods are Ready and available | Rollout status output |
| Release identity | Running workload references the intended immutable digest | Deployment YAML and image digest |
| Application health | Health and readiness endpoints return healthy responses | Timestamped HTTP response or test output |
| API smoke test | Approved test payment behaves as expected | Sanitized test result |
| Database | PostgreSQL is Ready and expected migrations completed | Pod status and migration evidence |
| Redis | Redis is Ready and session behavior works when applicable | Sanitized cross-color session test |
| Routing | VirtualService has the approved traffic weights | VirtualService YAML |
| Traffic behavior | Observed distribution is consistent with configured weights over a meaningful sample | Prometheus query, sample count and time window |
| Reliability | No unexpected increase in 5xx, latency, restarts or unavailable replicas | Prometheus results and pod status |
| Monitoring | Prometheus targets and Alertmanager are healthy | Target and Alertmanager status |
| Rollback safety | Controller is in the approved post-test mode | Controller configuration and logs |

A successful deployment requires all mandatory checks to pass. Record deviations and obtain an explicit decision to accept, remediate or roll back.

## 6. Rollback Procedure

### Rollback triggers

Initiate rollback when an approved critical condition occurs, including:
- Sustained high 5xx rate.
- No available application replicas.
- Candidate Green pods repeatedly crash or fail readiness.
- Candidate latency exceeds the approved threshold.
- Critical payment API smoke tests fail.
- Data integrity or session behavior is compromised.

### Manual traffic rollback

1. Confirm Blue is available and healthy.
2. Inspect the current VirtualService.
3. Restore the approved safe routing configuration: Blue 100%, Green 0%.
4. Verify the applied configuration.
5. Confirm application health through the ingress gateway.
6. Continue monitoring and preserve logs and evidence.

Example command, only after confirming Blue availability and the live route order:

```bash
kubectl patch virtualservice novapay-routing -n novapay-demo --type=json -p='[
  {"op":"replace","path":"/spec/http/0/route/0/weight","value":100},
  {"op":"replace","path":"/spec/http/0/route/1/weight","value":0}
]'
```

Validate route names and array positions in the live VirtualService before using this example. Do not assume the route order is identical in every environment.

### Automated rollback

The demonstrated rollback controller can process qualifying critical alerts and patch Istio routing. Its safe default is `DRY_RUN=true`.

- Keep dry-run enabled during normal validation unless an authorized, controlled test or approved operational procedure explicitly requires otherwise.
- Confirm alert name, severity, status and service labels.
- Confirm Blue has an available replica.
- Review controller logs and the resulting VirtualService.
- A successful webhook response alone does not prove rollback was applied.

The documented live test used a synthetic alert sent directly to Alertmanager. It demonstrated Alertmanager-to-controller-to-Istio rollback, but did not demonstrate a complete Prometheus-generated alert signal chain.

### Rollback limitations

Traffic rollback does not reverse database schema changes or undo already-processed payments. Database rollback requires a separately reviewed recovery plan. Never delete PostgreSQL or Redis persistent volumes as a shortcut.

## 7. Evidence and Change Record

For every deployment, record:
- Change/ticket identifier.
- Date and start/end time, including timezone.
- Operator and reviewer.
- Git commit SHA and CI workflow run.
- Immutable image digest and verification result.
- Manifest changes.
- Pre-deployment checklist results.
- Database migration review.
- Before/after traffic weights.
- Health, smoke-test and monitoring results.
- Rollback actions, if any.
- Final decision and known limitations.

Store sanitized evidence in the repository's designated evidence directory. Never store credentials, tokens, private keys, session cookies, payment card data or other sensitive information.

## 8. Completion Criteria

A deployment is complete only when:
1. The intended release identity is recorded.
2. The candidate has passed readiness and smoke tests.
3. Traffic is at the approved final split.
4. Post-deployment checks have passed or deviations have been formally accepted.
5. Monitoring remains healthy.
6. Rollback safeguards are in the approved state.
7. Evidence and the change record are complete.

## 9. Operational References

- `docs/06-aws-deployment/aws-k3s-istio-canary.md`
- `docs/06-aws-deployment/monitoring-and-automated-rollback.md`
- `docs/06-rollback-specification/rollback-specification.md`
- `monitoring/prometheus/novapay-rollback-alerts.yaml`
- `monitoring/rollback-controller/controller.py`
- `k8s/aws/`
- [Google SRE — Incident Management Guide](https://sre.google/resources/practices-and-processes/incident-management-guide/): preparation, incident roles, coordination and communication.

Review the live manifests and current environment before executing commands. Examples must be adapted to the actual release and verified configuration.

## AI Assistance and Attribution

AI tools assisted with technical research, documentation drafting,
troubleshooting and review. The learner is responsible for the
design decisions, implementation, execution, validation and
understanding of the work presented here. All implementation
claims are subject to the evidence and limitations documented
in this repository.

## Related documents

- [Compliance control mapping](../docs/03-compliance-gates/control-mapping.md)
- [Compliance gate specification](../docs/03-compliance-gates/compliance-gate-specification.md)
- [Rollback specification](../docs/06-rollback-specification/rollback-specification.md)
- [Pipeline architecture](../docs/01-pipeline-architecture/architecture.md)
- [Blue-Green deployment strategy](../docs/02-deployment-strategies/blue-green.md)
- [Canary deployment strategy](../docs/02-deployment-strategies/canary.md)
- [AWS monitoring and automated rollback evidence](../docs/06-aws-deployment/monitoring-and-automated-rollback.md)