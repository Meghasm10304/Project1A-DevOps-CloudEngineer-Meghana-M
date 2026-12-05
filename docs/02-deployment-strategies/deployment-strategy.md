
# NovaPay – Zero-Downtime Deployment Strategy

## 1. Overview

NovaPay uses two deployment strategies to release application updates safely:

- **Blue-Green:** Deploy a new version alongside the existing version, validate it, and switch traffic.
- **Canary:** Gradually send a small percentage of production traffic to the new version before expanding the rollout.

Both strategies aim to minimise downtime, protect financial transactions and provide a reliable rollback path.

The architecture below is the proposed target design. Components described here are not considered deployed until they have been implemented and tested.

## 2. Blue-Green Deployment

### 2.1 Architecture

Blue-Green maintains two equivalent application environments:

| Component | Purpose |
|---|---|
| Blue | Currently active, stable application |
| Green | New application version being validated |
| Istio Gateway | Receives incoming traffic |
| Istio VirtualService | Controls traffic routing |
| Redis | Shared customer session storage |
| PostgreSQL | Persistent application and transaction data |

Both environments use compatible database schemas and the same shared Redis session store.

During a release, the active environment continues serving customers while the new version is deployed and tested separately.

### 2.2 Five-Step Traffic Switching

1. **Deploy:** Deploy the new immutable image to Green. Blue continues serving 100% of traffic.
2. **Verify:** Check application health, image digest, configuration version, database and Redis connectivity.
3. **Test:** Run smoke tests and a synthetic payment transaction using test data. Confirm approval and check the deployment blackout calendar.
4. **Switch:** Stop sending new requests to Blue, allow existing operations to drain, and update the Istio VirtualService to route traffic to Green.
5. **Monitor:** Verify application health, payment success, traffic routing and image consistency. Retain Blue as the rollback environment.

If validation fails, stop promotion, alert the operations team and route traffic back to Blue.

Record the release version, image digest, configuration, test results and any rollback events.

### 2.3 Sessions and Payment Safety

**Redis session continuity**

Both environments must access the same Redis session store so customers do not lose their sessions during a switch.

Required controls:

- Use compatible session formats and identifiers.
- Protect Redis connections with authentication and encryption.
- Define appropriate session expiration (TTL).
- Monitor availability, latency, memory, replication and failover.
- Use a high-availability Redis configuration with a tested recovery procedure.

Before switching, create a test session through Blue and verify that Green can retrieve and use the same session.

If Redis is unavailable or session continuity cannot be verified, pause the deployment. Do not silently create separate local sessions.

**Payment protection**

- Use idempotency keys to prevent duplicate payments.
- Persist transaction state before acknowledging successful processing.
- Use durable messaging or recovery mechanisms for asynchronous payment jobs.
- Never assume a timed-out payment failed without checking its transaction state.
- Preserve committed transactions and maintain audit records.
- Use an expand-migrate-contract database migration approach so both application versions remain compatible.

Redis is a session store, not the source of truth for financial transactions.

### 2.4 Graceful Connection Draining

Before shutting down the old environment:

1. Mark its pods unready so they stop receiving new requests.
2. Remove the old environment from new traffic routing.
3. Allow active HTTP requests to finish.
4. Allow payment and settlement jobs to complete or enter a durable recovery state.
5. Shut down only when operations are safe to terminate.

| Operation | Initial target |
|---|---:|
| HTTP request draining | 30–60 seconds |
| Long-running payment operation | Up to 5 minutes |
| Kubernetes termination grace period | At least 5 minutes, subject to testing |

An unfinished payment must never be terminated in an uncertain state. Shutdown timing and recovery behaviour must be tested before production use.

## 3. Canary Deployment

### 3.1 Traffic Progression

Canary gradually increases traffic to the new version while the stable version continues serving the remaining customers.

| Phase | New version traffic | Observation period |
|---|---:|---:|
| 1 – Initial | 1–2% | 15 minutes |
| 2 – Expanded | 5–10% | 30 minutes |
| 3 – Wider rollout | 25–50% | 60 minutes |
| 4 – Full promotion | 100% | 24-hour bake |

Each phase must pass its validation criteria before traffic increases.

### 3.2 Success Criteria

| Phase | Acceptance criteria |
|---|---|
| 1 | Error rate below 0.1%; p99 latency below 200 ms |
| 2 | Error rate below 0.05%; no critical alerts |
| 3 | SLOs satisfied; no material degradation against the stable version |
| 4 | SLOs maintained throughout the 24-hour bake; no unresolved critical alerts |

These are proposed assessment thresholds, not regulatory limits. They must be validated against actual application baselines and production SLOs.

### 3.3 Progression and Rollback

- **Proceed:** Increase traffic only after the observation period and required checks pass.
- **Pause:** Stop progression when results are inconclusive or traffic is insufficient.
- **Rollback:** Return traffic to the stable version when a critical threshold or payment-safety condition fails.
- **Alert:** Notify the responsible team when a rollout pauses or fails.
- **Record:** Preserve metrics, traffic percentages, test results and decisions.

Every phase requires a fresh evaluation. Passing one phase does not guarantee that the next phase will pass.

## 4. Monitoring and Statistical Validation

### 4.1 Monitoring Thresholds

| Metric | Proposed threshold |
|---|---|
| HTTP 5xx error rate | Below 1% |
| p95 latency | No more than 20% above baseline |
| Payment success rate | No more than 0.5 percentage-point decline |
| CPU utilisation | Below 80% sustained |
| Memory utilisation | Below 85% sustained |
| Application health | Required readiness checks pass |

Prometheus and Grafana should monitor application latency, errors, payment success, resource usage, pod health, Redis, database connectivity and traffic distribution.

These general monitoring thresholds do not override stricter phase-specific or rollback conditions.

### 4.2 Statistical Validation

Compare Canary performance against the stable version and a rolling seven-day baseline.

- **Welch's t-test:** Compare latency measurements.
- **Chi-squared test:** Compare error and success proportions.
- **95% confidence intervals:** Estimate the uncertainty in observed differences.
- **Practical impact:** Check whether performance changes are operationally significant.

Do not approve a rollout simply because a statistical test finds no significant difference.

Define suitable sample sizes before evaluation. If traffic is insufficient or test assumptions are not satisfied, pause progression and record the limitation rather than drawing an unreliable conclusion.

## 5. Rollback Strategy

### 5.1 Rollback Conditions

| Failure condition | Required action |
|---|---|
| HTTP 5xx above 5% for 60 seconds | Immediate rollback |
| Three consecutive health-check failures | Immediate rollback |
| p99 latency above 2x baseline for 5 minutes | Rollback |
| Payment success drops by more than 2 percentage points | Rollback and investigate |
| CPU above 90% or memory above 85% for 5 minutes | Investigate and consider rollback |
| Critical payment integrity failure | Immediate rollback and incident escalation |
| Image or configuration mismatch | Freeze rollout and recover safely |

### 5.2 Rollback Procedure

1. Stop deployment progression.
2. Alert the responsible operations team.
3. Route traffic to the previous stable version.
4. Verify application health and payment processing.
5. Preserve logs, metrics and deployment evidence.
6. Record the incident and complete a post-incident review.

Rollback must preserve committed financial transactions. Database changes are not automatically reversed; schema compatibility and recovery must be handled separately.

## 6. Deployment Topology

### 6.1 Blue-Green

```mermaid
flowchart TD
    U[Customer Requests] --> G[Istio Gateway]
    G --> V[VirtualService]
    V --> B[Blue - Stable]
    V --> GR[Green - New Version]
    B --> R[Shared Redis]
    GR --> R
    B --> D[(PostgreSQL)]
    GR --> D
    GR --> T[Smoke and Health Tests]
    T --> A{Validation Passed?}
    A -->|Yes| S[Switch Traffic to Green]
    A -->|No| B
    S --> M[Monitor Green]
    M -->|Failure| B
```

### 6.2 Canary

```mermaid
flowchart TD
    U[Customer Requests] --> G[Istio Gateway]
    G --> V[VirtualService]
    V --> C[Canary Version]
    V --> S[Stable Version]
    C --> M[Prometheus Metrics]
    S --> M
    M --> E{Evaluation}
    E -->|Pass| P[Increase Canary Traffic]
    E -->|Pause| W[Hold Current Percentage]
    E -->|Fail| R[Route Traffic to Stable]
    W --> E
```

## 7. Deployment Verification

Before a release, record the active version, image digest, configuration version, pod health, database schema, Redis health and current traffic distribution.

During deployment:

- Verify every pod uses the intended immutable image digest.
- Confirm configuration consistency across pods.
- Stop promotion if any version or configuration mismatch occurs.
- Provide a kill-switch to freeze rollout and restore stable routing.
- Check the high-traffic calendar and deployment blackout schedule before production releases.

Emergency releases must follow the organisation's emergency change approval process.

Retain deployment versions, image digests, traffic changes, health checks, alerts and rollback records as audit evidence.

## 8. Implementation Notes

- Kubernetes, Istio, Redis and PostgreSQL are target architecture components; their inclusion here does not mean they have been deployed.
- Test traffic switching, session continuity, payment recovery and connection draining in a controlled environment.
- Validate thresholds and timings against actual application behaviour before production use.
- Use synthetic payment data only. Never use real customer financial data in assessment testing.

**Day 4 Deliverable:** Blue-Green and Canary deployment designs, traffic progression, session and payment protection, graceful draining, monitoring and statistical validation, rollback procedures, verification controls and topology diagrams.
