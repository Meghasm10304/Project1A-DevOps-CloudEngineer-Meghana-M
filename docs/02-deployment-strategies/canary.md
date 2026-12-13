
# Canary Deployment Runbook

## 1. Purpose

This runbook defines NovaPay's canary deployment strategy and records the current AWS K3s/Istio implementation.

A canary deployment gradually directs a controlled portion of production traffic to a candidate release while the stable release continues serving the remaining traffic.

The current AWS implementation demonstrates manually configured weighted traffic routing. It does not yet implement automated canary progression or metrics-driven rollback.

## 2. Implementation status

| Capability | Local Minikube | AWS K3s |
|---|---|---|
| Blue and Green application Deployments | Implemented | Implemented |
| Istio traffic splitting | Not implemented | Implemented |
| Weighted 90/10 routing | Not implemented | Manually configured and tested |
| Traffic distribution sample | Not implemented | 100 requests: 88 Blue, 12 Green |
| Failed requests in recorded sample | Not applicable | 0 |
| Manual Blue-only rollback | Service selector rollback tested | 20/20 Blue responses verified |
| Automated traffic progression | Not implemented | Not implemented |
| Controller-driven rollback via synthetic Alertmanager alert | Not implemented | Demonstrated in AWS; Prometheus-generated alert triggering the complete chain not yet demonstrated |
| Prometheus/Grafana SLO integration | Not implemented | Not implemented |
| Different application versions in both colours | Different tags used; distinct source versions not established | Different immutable image digests deployed; Green canary-v2 release identity verified |

## 3. AWS implementation architecture

The AWS demonstration uses:

- EC2-hosted K3s.
- Istio 1.32.1.
- Istio Gateway `novapay-gateway`.
- Istio DestinationRule `novapay-destination`.
- Istio VirtualService `novapay-routing`.
- Kubernetes Service `novapay`.
- Blue and Green application Deployments.
- Shared PostgreSQL and Redis StatefulSets.

The DestinationRule identifies Blue and Green subsets using Kubernetes pod labels.

The VirtualService distributes ingress traffic between the two subsets.

### Current configured weights

| Subset | Weight |
|---|---:|
| Blue | 90% |
| Green | 10% |

The AWS colours used different immutable GHCR image digests:

- Blue: `d9075425464f2137079267fd4569371e57b6578c762c8dc9e6ec80d5a07978e4`
- Green: `e550888410fe37ce9e4ebf7ce051dd47255709366f653065f492bbed494a4244`

The Green release was identified as `canary-v2`, associated with commit `0dad438c3808107a0749b28f8f9f1285048865be`.

This validates Istio traffic splitting between distinct application image releases. Automated canary progression and metrics-driven promotion remain unimplemented.

## 4. Target canary progression

The following stages define the intended future rollout process. They are a target operating procedure, not a claim that automated progression has already been implemented.

| Phase | Candidate traffic | Observation window | Decision |
|---|---:|---|---|
| Initial exposure | 1–2% | At least 15 minutes | Verify health and basic behaviour |
| Early canary | 5–10% | At least 30 minutes | Compare errors and latency |
| Expanded canary | 25–50% | At least 60 minutes | Validate sustained behaviour |
| Full rollout | 100% | At least 24 hours of post-release monitoring | Complete rollout if gates remain healthy |

The actual duration must account for traffic volume, payment activity, business risk and the ability to detect regressions.

The current AWS demonstration uses a manually configured 90/10 split. It has not demonstrated every phase in this progression table.

## 5. Promotion gates

Before promoting a candidate, the deployment process should evaluate:

### Application health

- Kubernetes readiness remains healthy.
- Liveness checks remain successful.
- No unexpected container restarts occur.
- Application startup and dependency connectivity are successful.

### Reliability

- HTTP 5xx rate remains within the defined service objective.
- Payment failures do not exceed the approved baseline.
- No unexplained increase in timeouts occurs.
- No duplicate or inconsistent payment operations are detected.

### Performance

- p95 and p99 latency remain within the defined service objectives.
- CPU and memory remain within resource limits.
- Database connection pools remain healthy.
- Redis connectivity and session behaviour remain healthy.

### Business correctness

- Payment state remains durable.
- Idempotency protections remain effective.
- Database migrations remain compatible with both active application colours.
- Session continuity is maintained where required.

Promotion must stop when a required gate fails.

## 6. Rollback policy

The intended automated rollback policy should:

1. Detect a failed health or reliability gate.
2. Stop further candidate promotion.
3. Route traffic to the previously stable subset.
4. Verify the stable subset receives traffic.
5. Record the failure reason and deployment metadata.
6. Notify the responsible operator.
7. Preserve diagnostic logs and metrics.

The current AWS rollback procedure is manual.

### Demonstrated AWS rollback

The AWS demonstration changed the VirtualService weights to:

| Subset | Rollback weight |
|---|---:|
| Blue | 100% |
| Green | 0% |

A separate sample returned 20 Blue responses out of 20 requests.

The final VirtualService configuration was restored to Blue 90% and Green 10%.

This verifies manual routing rollback. It does not demonstrate an automated health-based rollback controller.

## 7. Traffic distribution validation

The AWS 90/10 routing test used 100 requests through the Istio ingress gateway.

Recorded results:

| Result | Requests |
|---|---:|
| Blue responses | 88 |
| Green responses | 12 |
| Unknown responses | 0 |
| Failed responses | 0 |
| Total | 100 |

Configured weights:

- Blue: 90%.
- Green: 10%.

The observed 88/12 result is a probabilistic sample and is consistent with the configured weights. It should not be interpreted as an exact guarantee of traffic distribution for every finite sample.

This test validates that both subsets received traffic and that all sampled requests succeeded.

It does not establish sustained-load performance, a formal statistical confidence interval, or production availability.

## 8. Monitoring and analysis target

A future automated canary controller should use metrics from a monitoring platform such as Prometheus and Grafana.

Recommended signals:

| Signal | Purpose |
|---|---|
| Request rate | Confirm traffic reaches both subsets |
| HTTP 5xx rate | Detect application errors |
| p95/p99 latency | Detect performance regressions |
| Pod readiness | Detect unhealthy candidate instances |
| CPU and memory | Detect resource pressure |
| Database errors | Detect persistence problems |
| Redis errors | Detect session-store problems |
| Payment failure rate | Detect business-impacting regressions |

The thresholds must be explicitly configured and validated against a baseline before automated promotion is enabled.

Prometheus/Grafana-based automated analysis is not part of the current AWS implementation.

## 9. Operational safeguards

- Use immutable image digests.
- Keep database migrations backward-compatible.
- Maintain a stable application subset during candidate validation.
- Use shared durable payment storage.
- Keep session state outside application pods.
- Use idempotency controls for payment operations.
- Preserve deployment and traffic-routing evidence.
- Require explicit approval for production promotion.
- Ensure rollback does not rely on reversing incompatible database migrations.

A successful traffic split alone does not prove that a new release is safe.

## 10. Current evidence

The AWS implementation records:

- Istio Gateway and routing configuration.
- DestinationRule Blue and Green subsets.
- Final 90/10 VirtualService weights.
- Blue and Green immutable image references.
- 100-request traffic distribution sample.
- Zero failed and unknown responses in that sample.
- Manual Blue-only rollback test.
- Final application and data-service health.
- Istio configuration analysis.

Evidence is stored under:

`evidence/day4-aws/`

Relevant files include:

- `03-istio-routing.yaml`
- `04-image-references.txt`
- `05-final-canary-weights.txt`
- `06-final-health.txt`
- `07-istio-analysis.txt`
- `09-final-istio-configuration.yaml`
- `10-canary-traffic-results.txt`
- `10-rollback-test.txt`

## 11. Outstanding work

The following items remain future implementation work:

- Automate canary progression between application image digests.
- Implement automated canary progression.
- Integrate Prometheus/Grafana metrics.
- Configure explicit automated promotion thresholds.
- Implement automated health-based rollback.
- Perform sustained-load traffic tests.
- Measure error rate and latency under load.
- Validate payment correctness during a real version transition.
- Validate graceful draining of in-flight requests.
- Validate multi-node resilience and production infrastructure requirements.

## 12. Acceptance criteria

- [x] AWS K3s environment deployed.
- [x] Istio Gateway configured.
- [x] Blue and Green DestinationRule subsets configured.
- [x] 90/10 VirtualService weights configured.
- [x] Both subsets received sampled ingress traffic.
- [x] 100-request traffic sample completed with zero failures.
- [x] Manual Blue-only rollback verified.
- [x] Final 90/10 configuration restored.
- [x] Different immutable application image releases deployed and release identity verified.
- [ ] Automated canary progression implemented.
- [ ] Metrics-driven promotion implemented.
- [ ] Automated rollback implemented.
- [ ] Sustained-load validation completed.

## AI Assistance and Attribution

AI tools assisted with technical research, documentation drafting,
troubleshooting and review. The learner is responsible for the
design decisions, implementation, execution, validation and
understanding of the work presented here. All implementation
claims are subject to the evidence and limitations documented
in this repository.

## Related documents

- [Pipeline architecture](../01-pipeline-architecture/architecture.md)
- [Stage 8: Deployment and verification](../01-pipeline-architecture/stage-details/stage-08-deployment.md)
- [Blue-Green deployment strategy](blue-green.md)
- [Rollback specification](../06-rollback-specification/rollback-specification.md)
- [AWS monitoring and automated rollback evidence](../06-aws-deployment/monitoring-and-automated-rollback.md)