
# NovaPay Deployment Strategy

## 1. Purpose and Architecture

This document defines blue-green and canary deployment strategies for NovaPay, a digital banking application.

The objectives are zero-downtime releases, payment transaction safety, session continuity, controlled traffic rollout and rapid rollback.

### 1.1 Blue-Green Architecture

Two independent application environments are maintained:

- **Blue:** Current stable production version.
- **Green:** New version deployed and validated before promotion.

| Component | Responsibility |
|---|---|
| `novapay-prod-blue` | Stable application environment |
| `novapay-prod-green` | New application environment |
| `novapay-shared` | Shared Redis infrastructure |
| Istio Gateway | Receives external traffic |
| Istio VirtualService | Controls traffic distribution |
| Istio DestinationRule | Defines application subsets |
| Redis | Stores distributed customer sessions |

Both environments use compatible database schemas and the same shared session infrastructure.

### 1.2 Five-Step Blue-Green Traffic Switching

1. **Deploy:** Deploy the new immutable application image to Green. Blue continues serving all production traffic.
2. **Validate:** Check Kubernetes health probes, application endpoints, database and Redis connectivity, payment APIs and smoke tests.
3. **Approve:** Verify Istio routing configuration, deployment evidence and production approval.
4. **Switch:** Update the Istio VirtualService to route 100% of production traffic to Green.
5. **Monitor:** Verify application health and payment success. Retain Blue for rollback until the observation window closes.

If critical checks fail, redirect traffic to Blue. Record the deployment revision, traffic change and rollback events.

## 2. Session Management and Payment Safety

### 2.1 Redis Session Management

Redis provides a shared session store accessible to both application environments.

- Blue and Green use compatible session identifiers and session formats.
- Session data remains available when traffic moves between environments.
- Redis connections require authentication and encryption.
- Session expiry and memory usage are monitored.
- Deployment promotion pauses if session continuity cannot be verified.

### 2.2 Graceful Shutdown and Connection Draining

Before removing an old application instance:

1. Stop routing new requests to the instance.
2. Allow existing HTTP requests to complete.
3. Allow active payment operations to finish or enter a safe recovery state.
4. Shut down the instance gracefully.

| Operation | Initial design target |
|---|---:|
| HTTP request draining | 30–60 seconds |
| Long-running payment operation | Up to 5 minutes |
| Kubernetes termination grace period | At least 5 minutes, subject to testing |

### 2.3 Payment Protection

- Use idempotency keys to prevent duplicate payments.
- Persist transaction state before acknowledging successful processing.
- Use durable messaging or recovery mechanisms for asynchronous operations.
- Never assume a timed-out payment has failed without checking its transaction state.
- Preserve transaction records for reconciliation and audit.

Database changes must follow an expand-migrate-contract approach so both application versions remain compatible during deployment.

## 3. Four-Phase Canary Deployment

Canary deployment gradually exposes a new application version to production traffic while monitoring its behaviour against the stable version.

| Phase | New version traffic | Stable version traffic | Observation |
|---|---:|---:|---|
| 1 | 1–2% | 98–99% | Initial validation |
| 2 | 5–10% | 90–95% | Functional and error checks |
| 3 | 25–50% | 50–75% | Performance and transaction checks |
| 4 | 100% | 0% | Full production promotion |

Each phase requires a successful health evaluation before proceeding.

If a mandatory threshold fails, stop traffic progression and roll back to the stable version.

## 4. Canary Metrics and Statistical Validation

### 4.1 Monitoring Metrics

| Metric | Proposed rollout threshold |
|---|---|
| HTTP 5xx error rate | Below 1% |
| p95 latency | No more than 20% above baseline |
| Payment success rate | No more than 0.5 percentage-point decline |
| CPU utilisation | Below 80% sustained |
| Memory utilisation | Below 85% sustained |
| Application health | All required readiness checks pass |

These are proposed initial engineering thresholds, not regulatory limits. They must be validated against NovaPay's production SLOs and baseline traffic.

### 4.2 Statistical Analysis

Canary performance is compared with the stable version and a rolling seven-day baseline.

- **Welch's t-test:** Compare latency distributions without assuming equal variance.
- **Chi-squared test:** Compare error and success proportions between stable and canary traffic.
- **Confidence level:** Use a 95% confidence level for statistical comparisons.

A rollout must not pass solely because a test reports no statistically significant difference. Minimum sample sizes and practical impact thresholds must also be satisfied.

If traffic volume is insufficient, pause the rollout and collect more evidence.

## 5. Rollback Strategy

Rollback restores traffic to the previous stable application version.

| Condition | Action |
|---|---|
| HTTP 5xx above 5% for 60 seconds | Immediate rollback |
| Three consecutive health-check failures | Immediate rollback |
| p99 latency above 2x baseline for 5 minutes | Rollback |
| Payment success rate drops by more than 2 percentage points | Rollback and investigate |
| CPU above 90% or memory above 85% for 5 minutes | Investigate and consider rollback |

Rollback must preserve committed financial transactions. Database changes are not automatically reversed; schema compatibility and recovery procedures must be maintained separately.

## 6. Deployment Topology Diagrams

The following diagrams describe the target deployment architecture.

### 6.1 Blue-Green Deployment

```mermaid
flowchart TD
    U[Customer Requests] --> G[Istio Gateway]
    G --> V[Istio VirtualService]
    V --> B[Blue Environment]
    V --> GR[Green Environment]
    B --> R[Shared Redis]
    GR --> R
    B --> D[(Shared Database)]
    GR --> D
```

### 6.2 Canary Deployment

```mermaid
flowchart TD
    U[Customer Requests] --> G[Istio Gateway]
    G --> V[Istio VirtualService]
    V -->|1-2%, then 5-10%, 25-50%, 100%| C[Canary Version]
    V -->|Remaining traffic| S[Stable Version]
    C --> M[Prometheus Metrics]
    S --> M
    M --> E{Health Evaluation}
    E -->|Pass| P[Promote Canary]
    E -->|Fail| R[Rollback to Stable]
```

## 7. Implementation Notes and Limitations

- Kubernetes, Istio and Redis are target production components in this design; their presence in this document does not mean they have been deployed.
- Traffic switching and canary progression must be tested in a controlled environment before production use.
- Payment processing, database compatibility and session continuity require integration testing.
- Prometheus metrics and deployment events should be retained as rollout evidence.
- Actual traffic thresholds and drain periods must be validated against application behaviour.

**Day 4 Deliverable:** Blue-green deployment specification, five-step traffic-switching protocol, Redis session and payment-draining design, four-phase canary strategy, statistical validation criteria and deployment topology diagrams.
