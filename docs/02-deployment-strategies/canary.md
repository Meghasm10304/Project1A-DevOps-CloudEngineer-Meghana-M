
# Canary Deployment Runbook

## 1. Purpose and Scope

This document defines the proposed staged Canary rollout for NovaPay. It describes traffic progression, validation criteria, statistical evaluation and rollback decisions.

**Design status:** Proposed target design. Traffic splitting, automated analysis and Kubernetes/Istio resources are not claimed to be deployed by this document.

## 2. Traffic Progression

Canary gradually increases traffic to the candidate version while the stable version continues serving the remaining customers.

| Phase | Candidate Traffic | Stable Traffic | Observation Period |
|---|---:|---:|---:|
| 1 – Initial | 1–2% | 98–99% | 15 minutes |
| 2 – Expanded | 5–10% | 90–95% | 30 minutes |
| 3 – Wider Rollout | 25–50% | 50–75% | 60 minutes |
| 4 – Full Promotion | 100% | 0% | 24-hour bake |

The ranges are intentional. Choose and record a specific percentage within the approved range before each phase.

Do not change traffic during an observation window unless pausing or rolling back.

## 3. Promotion Gates

| Phase | Required Acceptance Criteria |
|---|---|
| 1 | Error rate below 0.1%; p99 latency below 200 ms; health checks pass |
| 2 | Error rate below 0.05%; no critical alerts; payment checks pass |
| 3 | Agreed SLOs satisfied; no material degradation against stable version |
| 4 | SLOs maintained throughout the 24-hour bake; no unresolved critical alerts |

These are proposed assessment thresholds, not regulatory limits. Validate them against actual application baselines and approved SLOs before production use.

A phase advances only after its full observation period and all required checks pass.

## 4. Statistical Evaluation

Compare the candidate with the stable version over the same time window and against a rolling seven-day baseline.

- **Welch's t-test:** Compare latency measurements when assumptions and sample quality are appropriate.
- **Chi-squared test:** Compare error and success proportions when expected cell counts are adequate. Otherwise, use an appropriate exact method.
- **95% confidence intervals:** Report uncertainty and practical effect sizes, not only p-values.
- Define minimum sample sizes and request counts before rollout.
- Evaluate individual payment operations where aggregate metrics could hide a critical failure.
- Treat low traffic, missing telemetry or inconclusive results as a pause, not a pass.

A non-significant result does not prove equivalence. Promotion requires operational thresholds, adequate samples and review of payment-specific signals.

## 5. Promotion, Pause and Rollback

### Promote

- Observation period is complete.
- Phase-specific thresholds pass.
- No critical alerts or payment-integrity concerns exist.
- Telemetry and sample sizes are sufficient.
- The reviewer records approval and the next traffic percentage.

### Pause

- Metrics are inconclusive or sample volume is insufficient.
- Telemetry is missing or unreliable.
- A non-critical threshold is close to breach and requires investigation.
- Hold the current traffic split, stop progression and alert the owner.

### Rollback

- A critical payment-integrity condition occurs.
- A defined rollback threshold is breached.
- Candidate health checks repeatedly fail.
- Image or configuration mismatch is detected.
- Route all traffic to the stable version, verify the effective route and preserve evidence.

## 6. Operational Monitoring

Monitor candidate and stable versions separately for:

- HTTP error rate and status-code distribution.
- p95 and p99 latency.
- Payment approval and success rate.
- Duplicate-payment and idempotency indicators.
- CPU, memory, pod restarts and readiness.
- Redis session-store health and database connectivity.
- Queue depth and age of outstanding settlement work.
- Traffic percentages and actual image digests.

Prometheus and Grafana should monitor these signals in the target design.

Alerts should identify the version, phase, metric, observation window and action taken.

## 7. Safety Controls

- Use synthetic payment data for assessment tests.
- Keep schema changes backward-compatible while both versions receive traffic.
- Preserve durable transaction state.
- Do not rely on Redis as the financial source of truth.
- Use idempotency keys and safe retry/reconciliation procedures.
- Verify candidate pods run the intended immutable image digest and configuration.
- Maintain a kill-switch that freezes progression and returns routing to stable.
- Check release approvals and the deployment blackout calendar before production rollout.

## 8. Evidence to Retain

Record:

- Selected traffic percentage.
- Phase start and end times.
- Stable and candidate image digests.
- Sample counts.
- Error and latency measurements.
- Confidence intervals.
- Payment validation results.
- Alerts and rollout decisions.
- Reviewer or approver.
- Rollback evidence, if applicable.

## 9. Acceptance Checklist

- [ ] All four phases and observation periods are defined.
- [ ] Phase-specific success criteria are explicit.
- [ ] Promotion, pause and rollback decisions are documented.
- [ ] Statistical methods and low-volume limitations are addressed.
- [ ] Payment, session, database and resource signals are included.
- [ ] Image/configuration verification and kill-switch are specified.
- [ ] Evidence and approval records are defined.
- [ ] Architecture is labelled as proposed until implemented and tested.
