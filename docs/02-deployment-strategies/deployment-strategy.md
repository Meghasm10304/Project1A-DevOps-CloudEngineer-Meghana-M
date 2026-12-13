
# NovaPay — Zero-Downtime Deployment Strategy

## 1. Overview

NovaPay uses Blue-Green and Canary deployment strategies to reduce release risk, protect payment operations and provide a controlled rollback path.

Two separate Kubernetes environments have been used:

1. **Local Minikube:** Blue-Green deployments with manual Kubernetes Service selector switching and shared PostgreSQL.
2. **AWS EC2-hosted K3s:** Blue and Green deployments with Istio Gateway, DestinationRule and manually configured weighted VirtualService routing.

The AWS implementation additionally includes PostgreSQL and Redis StatefulSets with persistent volumes and Redis-backed session sharing between application colours.

The implementations demonstrate selected deployment capabilities. They do not establish production-scale zero-downtime guarantees or automated release orchestration.

## 2. Implementation status

| Capability | Local Minikube | AWS K3s |
|---|---|---|
| Blue and Green Deployments | Implemented and tested | Implemented and tested |
| PostgreSQL StatefulSet | Implemented and tested | Implemented and tested |
| Persistent database storage | 1 GiB PVC | 2 GiB PVC |
| Redis-backed application sessions | Application, Docker Compose and Testcontainers integration | Kubernetes Redis and cross-colour session sharing |
| Traffic switching | Manual Service selector | Istio VirtualService |
| Weighted Canary routing | Not implemented | Manual 90/10 routing tested |
| Manual Blue rollback | Tested | Tested |
| Automated promotion and rollback | Not implemented | Not implemented |
| Different release versions across colours | Not demonstrated | Not demonstrated; same image digest |
| Multi-node high availability | Not implemented | Not implemented |

## 3. Blue-Green Deployment

### 3.1 Architecture

Blue-Green maintains two application environments:

| Component | Purpose |
|---|---|
| Blue | Stable application environment |
| Green | Candidate application environment |
| Kubernetes Service | Provides application access |
| Istio Gateway | Provides AWS demonstration ingress |
| Istio VirtualService | Controls AWS traffic routing |
| Redis | Shared session storage |
| PostgreSQL | Durable application and transaction data |

The local Minikube implementation switches traffic using a Kubernetes Service selector.

The AWS K3s implementation uses Istio Gateway, DestinationRule and VirtualService resources.

Both environments use compatible database schemas and should use a shared session store wherever session continuity is required.

### 3.2 Traffic switching procedure

1. **Deploy:** Deploy the candidate image to the inactive environment.
2. **Verify:** Check deployment readiness, image digest, configuration, database connectivity and Redis connectivity.
3. **Test:** Run health checks, smoke tests and synthetic payment tests.
4. **Switch:** Change the active Service selector or Istio VirtualService routing.
5. **Monitor:** Verify application health, payment behaviour and traffic distribution.
6. **Retain rollback:** Keep the previous stable environment available until the candidate is accepted.

If validation fails, restore traffic to the previous stable environment.

Record release versions, image digests, configuration, test results and rollback events.

### 3.3 Redis session continuity

Both application environments should use the same Redis session store to preserve sessions during traffic switching.

Required controls:

- Use compatible session formats and identifiers.
- Protect Redis connections with authentication and encryption.
- Configure an appropriate session expiration time.
- Monitor Redis availability, latency and memory.
- Define replication, failover and recovery requirements for production.
- Verify a session created through one colour can be retrieved through the other.

The AWS demonstration verified Redis-backed session creation through Blue and retrieval through Green, followed by invalidation.

The local Minikube demonstration does not configure a shared Kubernetes Redis instance; its Redis integration is implemented through application configuration, Docker Compose and Testcontainers.

Redis is a session store, not the source of truth for financial transactions.

### 3.4 Payment safety

- Use idempotency keys to prevent duplicate payments.
- Persist transaction state before acknowledging successful processing.
- Use durable messaging or recovery mechanisms for asynchronous payment jobs.
- Never assume a timed-out payment failed without checking its transaction state.
- Preserve committed transactions and audit records.
- Use expand-migrate-contract database migrations so old and new application versions can operate safely during a rollout.

## 4. Graceful Connection Draining

Before terminating the old environment:

1. Mark its pods unready.
2. Stop sending new requests to the old environment.
3. Allow existing HTTP requests to finish.
4. Allow payment and settlement operations to complete or enter a durable recovery state.
5. Terminate the application only when it is safe to do so.

| Operation | Initial target |
|---|---:|
| HTTP request draining | 30–60 seconds |
| Long-running payment operation | Up to 5 minutes |
| Kubernetes termination grace period | At least 5 minutes, subject to testing |

NovaPay configures Spring Boot graceful shutdown. However, the current AWS application manifests configure a 45-second Kubernetes termination grace period, and the local manifests configure 40 seconds.

The five-minute target is not yet validated by measured in-flight payment shutdown testing. Actual shutdown timing must be established through controlled tests before production use.

An unfinished payment must never be terminated in an uncertain state.

## 5. Canary Deployment

### 5.1 Target traffic progression

Canary gradually increases traffic to a candidate version while the stable version continues serving the remaining traffic.

| Phase | Candidate traffic | Observation period |
|---|---:|---:|
| 1 — Initial | 1–2% | 15 minutes |
| 2 — Expanded | 5–10% | 30 minutes |
| 3 — Wider rollout | 25–50% | 60 minutes |
| 4 — Full promotion | 100% | 24-hour bake |

These are target rollout stages. The current AWS demonstration has validated a manually configured 90/10 split, not the complete progression sequence.

### 5.2 Current AWS validation

The AWS implementation uses an Istio VirtualService to distribute traffic:

| Subset | Configured weight |
|---|---:|
| Blue | 90% |
| Green | 10% |

A 100-request sample produced:

| Result | Requests |
|---|---:|
| Blue responses | 88 |
| Green responses | 12 |
| Unknown responses | 0 |
| Failed responses | 0 |

The observed distribution is consistent with the configured weights. Finite samples are probabilistic and are not expected to match configured weights exactly.

A separate manual rollback test routed all traffic to Blue and returned 20 Blue responses from 20 requests. The final 90/10 configuration was subsequently restored.

Both AWS colours currently use the same immutable GHCR image digest. Therefore, the test validates routing between subsets, not the performance of a newer application release.

### 5.3 Promotion criteria

| Phase | Proposed acceptance criteria |
|---|---|
| Initial | Error rate below 0.1%; p99 latency below 200 ms |
| Expanded | Error rate below 0.05%; no critical alerts |
| Wider rollout | SLOs satisfied; no material degradation against stable |
| Full promotion | SLOs maintained throughout the 24-hour bake |

These are proposed assessment thresholds, not regulatory limits. They must be validated against application baselines and production SLOs before automated enforcement.

### 5.4 Progression decisions

- **Proceed:** Increase traffic only after the observation period and required checks pass.
- **Pause:** Stop progression when results are inconclusive or traffic is insufficient.
- **Rollback:** Return traffic to the stable version when a critical threshold or payment-safety condition fails.
- **Alert:** Notify the responsible team when a rollout pauses or fails.
- **Record:** Preserve metrics, traffic percentages, test results and decisions.

Automated progression and metrics-driven promotion are not currently implemented.

## 6. Monitoring and Statistical Validation

### 6.1 Monitoring thresholds

| Metric | Proposed threshold |
|---|---|
| HTTP 5xx error rate | Below 1% |
| p95 latency | No more than 20% above baseline |
| Payment success rate | No more than 0.5 percentage-point decline |
| CPU utilisation | Below 80% sustained |
| Memory utilisation | Below 85% sustained |
| Application health | Required readiness checks pass |

Prometheus and Grafana should monitor:

- Application latency and error rates.
- Payment success and failure rates.
- CPU and memory usage.
- Pod readiness and restarts.
- Database connectivity and errors.
- Redis availability and errors.
- Traffic distribution between deployment subsets.

Prometheus/Grafana-based automated canary analysis is not part of the current implementation.

These general monitoring thresholds do not override stricter phase-specific or rollback conditions.

### 6.2 Statistical validation

Compare candidate performance against the stable version and an appropriate historical baseline.

Suggested methods:

- **Welch's t-test:** Compare latency measurements.
- **Chi-squared test:** Compare error and success proportions when its assumptions are satisfied.
- **95% confidence intervals:** Estimate uncertainty in observed differences.
- **Practical impact:** Determine whether observed changes are operationally significant.

Do not approve a rollout merely because a statistical test finds no significant difference.

Define sample sizes before evaluation. If traffic is insufficient or assumptions are not satisfied, pause progression and record the limitation.

The current 100-request AWS sample demonstrates routing distribution only. It is not a formal statistical performance evaluation.

## 7. Rollback Strategy

### 7.1 Proposed rollback conditions

| Failure condition | Required action |
|---|---|
| HTTP 5xx above 5% for 60 seconds | Immediate rollback |
| Three consecutive health-check failures | Immediate rollback |
| p99 latency above 2x baseline for 5 minutes | Rollback |
| Payment success drops by more than 2 percentage points | Rollback and investigate |
| CPU above 90% or memory above 85% for 5 minutes | Investigate and consider rollback |
| Critical payment integrity failure | Immediate rollback and incident escalation |
| Image or configuration mismatch | Freeze rollout and recover safely |

These are proposed operational thresholds. They are not currently enforced by an automated controller.

### 7.2 Rollback procedure

1. Stop deployment progression.
2. Alert the responsible operations team.
3. Route traffic to the previous stable version.
4. Verify application health and payment processing.
5. Preserve logs, metrics and deployment evidence.
6. Record the incident and complete a post-incident review.

Rollback must preserve committed financial transactions. Database changes are not automatically reversed; schema compatibility and recovery must be handled separately.

The local and AWS demonstrations validate manual rollback procedures. Automated health-based rollback remains outstanding.

## 8. Deployment Topology

### 8.1 Blue-Green

The following diagram describes the target Blue-Green release flow. The traffic-switching mechanism depends on the environment: Kubernetes Service selector locally and Istio VirtualService on AWS.

```mermaid
flowchart TD
    U[Customer Requests] --> R[Traffic Routing]
    R --> B[Blue - Stable]
    R --> G[Green - Candidate]
    B --> D[(PostgreSQL)]
    G --> D
    B --> S[(Shared Redis)]
    G --> S
    G --> T[Smoke and Health Tests]
    T --> A{Validation Passed?}
    A -->|Yes| P[Switch Traffic to Green]
    A -->|No| B
    P --> M[Monitor Green]
    M -->|Failure| B
```

### 8.2 Canary

```mermaid
flowchart TD
    U[Customer Requests] --> I[Istio Gateway]
    I --> V[VirtualService]
    V --> C[Canary Version]
    V --> S[Stable Version]
    C --> M[Monitoring and Metrics]
    S --> M
    M --> E{Evaluation}
    E -->|Pass| P[Increase Canary Traffic]
    E -->|Pause| W[Hold Current Percentage]
    E -->|Fail| R[Route Traffic to Stable]
    W --> E
```

The AWS implementation validates manually configured weighted routing. Automated metric evaluation and traffic progression remain target capabilities.

## 9. Deployment Verification

Before a release, record:

- Active application version.
- Immutable image digest.
- Configuration version.
- Pod health and readiness.
- Database schema and migration status.
- Redis health and session behaviour.
- Current traffic distribution.

During deployment:

- Verify every pod uses the intended immutable image digest.
- Confirm configuration consistency.
- Stop promotion if a version or configuration mismatch occurs.
- Provide a kill-switch to freeze rollout and restore stable routing.
- Check the high-traffic calendar and deployment blackout schedule before production releases.

Emergency releases must follow the organisation's emergency change approval process.

Retain deployment versions, image digests, traffic changes, health checks, alerts and rollback records as audit evidence.

## 10. Environment and Production Limitations

The AWS implementation is a single-node EC2-hosted K3s demonstration using local-path persistent storage.

It is not a highly available production cluster.

Outstanding work includes:

- Different application image digests across Blue and Green.
- Automated deployment and traffic progression.
- Metrics-driven promotion and automated rollback.
- Sustained-load and statistically meaningful availability testing.
- Measured graceful draining of in-flight payment requests.
- Production TLS and secure session-cookie configuration.
- Multi-node Kubernetes resilience.
- Highly available PostgreSQL and Redis.
- Production monitoring, alerting and recovery validation.

The local Minikube demonstration and AWS K3s implementation are separate environments. Evidence from one must not be presented as proof that an unimplemented capability exists in the other.

## 11. Day 4 Deliverable

Day 4 includes:

- Blue-Green deployment design and implementation.
- Canary deployment design and AWS weighted-routing demonstration.
- Local Minikube manual Blue-Green switching and rollback.
- AWS K3s/Istio 90/10 traffic distribution.
- PostgreSQL persistence and Redis-backed session continuity.
- Payment safety and graceful shutdown strategy.
- Monitoring and statistical validation targets.
- Manual rollback procedures and supporting evidence.

The implemented demonstrations are distinguished from the remaining production and automation targets.

## AI Assistance and Attribution

AI tools assisted with technical research, documentation drafting,
troubleshooting and review. The learner is responsible for the
design decisions, implementation, execution, validation and
understanding of the work presented here. All implementation
claims are subject to the evidence and limitations documented
in this repository.
