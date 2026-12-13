# NovaPay Rollback Specification

## 1. Purpose and scope

This specification defines how NovaPay deployment failures are detected, assessed, and rolled back across the Dev, Staging, Preprod, and Prod environments.

It covers:
- Immediate rollback triggers (Category A).
- Escalated rollback triggers (Category B).
- Human-authorised decisions (Category C).
- Alerting, incident correlation, rollback execution, and verification.
- Post-rollback customer-impact assessment and postmortem requirements.

**Implementation status:** The rollback design and reference alert rules are documented here. A separate AWS K3s demonstration now deploys Prometheus, Alertmanager, kube-state-metrics, and a scoped Python rollback controller. A controlled synthetic Alertmanager webhook test successfully caused the controller to route Istio traffic to Blue 100% / Green 0%. The controller was restored to `DRY_RUN=true` and the normal 90/10 routing was restored after the test. The synthetic alert was injected directly into Alertmanager; a Prometheus-generated alert traversing the complete signal chain has not yet been demonstrated. See `docs/06-aws-deployment/monitoring-and-automated-rollback.md`.

## 2. Operating principles

1. Prefer rollback to a previously validated immutable image digest. Do not rely on a mutable image tag.
2. Stop further promotion while an active deployment incident is being assessed.
3. Preserve database compatibility. Application rollback must not require reversing an already-applied destructive schema migration.
4. Keep customer data and payment integrity ahead of deployment speed.
5. A fired alert is a detection signal, not proof that rollback completed.
6. Record the release identifier, image digest, environment, alert evidence, and operator actions.
7. Do not automatically roll back for an isolated alert without considering shared dependencies and customer impact.

## 3. Rollback trigger taxonomy

### Category A — Immediate rollback

**Target:** Begin rollback decision and execution immediately, with a target of less than 60 seconds from confirmed detection for an automated, pre-authorised rollback path.

The target is not a measured guarantee. Actual time depends on scrape interval, alert evaluation, routing, deployment control, and traffic convergence. The current demonstration uses manual rollback and does not establish an automated sub-60-second response.

| Trigger | Detection method | Example threshold | Initial response |
|---|---|---|---|
| Critical HTTP 5xx spike | Istio request metrics grouped by destination and response code | 5xx rate above 5% for 1 minute, with sufficient request volume | Stop promotion; compare candidate and stable release; roll back candidate traffic if release-correlated |
| Application crash loop | Kubernetes pod/container state metrics | NovaPay container enters `CrashLoopBackOff` | Stop promotion; restore the last healthy release if the failure is candidate-specific |
| Container OOM termination | Kubernetes last-termination reason metric | A NovaPay container is terminated with `OOMKilled` after release | Check memory limit and release correlation; roll back if the candidate introduced the regression |
| Readiness capacity loss | Kubernetes pod readiness metrics | No ready NovaPay application replicas for the affected environment, or ready capacity falls below the environment's minimum | Remove unhealthy candidate from traffic and restore healthy capacity |
| Payment failure spike | Instrumented NovaPay payment outcome counter | Failed payment ratio exceeds 5% for 1 minute, with sufficient transactions | Halt promotion; validate payment persistence and idempotency; roll back candidate if correlated |

A single pod restart is not automatically a rollback decision. Use environment capacity, repeat occurrence, release correlation, and customer impact to distinguish transient events from release failures.

### Category B — Escalated rollback

**Target:** Incident commander or designated operator assesses the alert and decides on rollback within 15 minutes.

| Trigger | Detection method | Example threshold | Alert and escalation |
|---|---|---|---|
| High tail latency | Istio request-duration histogram | p99 latency above twice the approved baseline for 5 minutes | Warning to service owner; escalate to incident commander if persistent |
| Fast error-budget burn | Request success ratio compared with approved SLO | 14.4x burn rate over the short window, corroborated by the long window | Page service owner and incident commander; consider rollback |
| Database connection pressure | HikariCP pool metrics | Pending connections persist for 5 minutes and active connections approach configured maximum | Notify application and database owners; assess release correlation |
| Sustained CPU saturation | Container CPU usage divided by CPU limit | Above 90% of limit for 5 minutes | Notify service owner; inspect candidate resource use and traffic before deciding |

Thresholds are initial examples, not measured NovaPay production baselines. Tune them after collecting representative traffic and agreeing service objectives.

### Category C — Manual decision

These conditions require human assessment. Do not trigger an automatic rollback solely from a generic metric.

- Suspected payment data corruption, duplicate financial effects, or failed reconciliation.
- Security incident, credential exposure, or suspected unauthorised access.
- Compliance or audit control failure.
- Customer-impact reports that are not yet represented by telemetry.
- Third-party payment provider outage or a shared dependency failure affecting both releases.
- Gradual degradation where rollback could increase risk or worsen data compatibility.
- A business owner, incident commander, or authorised operator requests a deployment freeze or rollback.

The incident commander records the decision, evidence, approver, and reason for either rolling back or retaining the release.

## 4. Error-budget burn rate

Error-budget burn rate measures how quickly the service consumes its permitted failure budget.

- `SLO` = approved target success ratio.
- `Allowed error rate` = `1 - SLO`.
- `Observed error rate` = failed eligible requests divided by all eligible requests.
- `Burn rate` = `Observed error rate / Allowed error rate`.

For an illustrative 99.9% success objective:

- Allowed error rate = `1 - 0.999 = 0.001`, or 0.1%.
- If observed errors are 1.44%, burn rate = `0.0144 / 0.001 = 14.4x`.

A 14.4x burn rate means the service is consuming its error budget 14.4 times faster than the sustainable rate. The 99.9% objective is an example only; NovaPay's SLO must be formally agreed and measured before this becomes an operational trigger.

Use multi-window confirmation for paging and rollback decisions. A short-window spike should be corroborated by a longer window to reduce false positives. Exclude synthetic checks and non-user-impacting traffic only when the SLO definition explicitly permits it.

## 5. SLO-based rollback policy

1. Define eligible user-facing requests and the success criteria before calculating an SLO.
2. Measure success rate and latency by environment and release where labels permit.
3. Compare the candidate release with the stable release and the agreed baseline.
4. Treat a sustained, release-correlated SLO breach as a rollback candidate.
5. Escalate shared dependency failures separately; rolling back one application version may not resolve them.
6. Record the SLO, measurement window, observed value, and decision in the incident record.

## 6. Alerting and incident correlation

Every alert should include:
- Alert name and severity.
- Rollback category.
- Environment and namespace.
- Affected service and release identifier, where available.
- Summary, threshold, and runbook reference.
- Start time and links to relevant dashboards/logs when those systems exist.

Correlate signals using a common time window and the following dimensions:

| Dimension | Correlation purpose |
|---|---|
| Environment and namespace | Isolate the affected deployment |
| Release ID, Git SHA, image digest | Determine whether the candidate caused the regression |
| Blue/Green or stable/candidate identity | Compare release behaviour |
| Istio destination and response code | Identify traffic and error distribution |
| Pod name, restart reason, readiness | Identify container and scheduling failures |
| Database and Redis health | Separate application defects from shared dependency failures |
| Trace/request ID and payment ID | Follow an affected request without exposing sensitive payment data |
| Deployment and migration timestamps | Identify changes that coincide with the incident |

Do not put card data, credentials, access tokens, or other secrets in alert labels or incident messages.

## 7. Eight-step rollback execution workflow

1. **Detect** — Prometheus or another monitoring source raises an alert; an operator may also report an incident.
2. **Correlate** — Compare the alert time with deployment events, image digests, release identifiers, Istio traffic, pod health, database/Redis signals, and customer impact.
3. **Freeze** — Stop promotion, traffic-weight increases, and further deployment changes. Preserve evidence.
4. **Rollback** — Route traffic to the last known-good immutable release. For Istio canary traffic, restore the stable/candidate weights; for a Deployment-based rollback, use the approved deployment procedure. Verify the target image digest before proceeding.
5. **Verify** — Run the post-rollback checks in Section 8. Do not declare recovery based only on a successful rollout command.
6. **Notify** — Inform the service owner, incident commander, and affected stakeholders using the approved incident channel.
7. **Record incident** — Capture timeline, environment, alert payload, release/image digests, actions, approver, test results, and customer impact.
8. **Postmortem** — Complete root-cause analysis, identify detection or process gaps, assign corrective actions, and update tests, alerts, and runbooks.

## 8. Post-rollback verification

A rollback is complete only after the following checks pass or an authorised exception is recorded.

### Technical smoke tests
- Application pods are Ready and remain stable.
- Liveness and readiness endpoints respond successfully.
- The public/API health endpoint returns the expected response.
- A safe payment smoke test completes according to the test environment's rules.
- Payment retrieval confirms expected persistence and no unintended duplicate effect.
- Redis-backed session behaviour works across the active application release where applicable.
- Istio routes the expected traffic to the restored release.

### Metric comparison
- HTTP 5xx rate returns to the agreed baseline.
- p95/p99 latency returns to the agreed baseline.
- Payment success/failure ratio recovers.
- Pod restarts and readiness failures stop increasing.
- Database connection pressure and Redis errors return to normal.
- Candidate traffic is zero or at the explicitly approved value.

### Customer-impact assessment
- Identify affected request/payment time range.
- Determine whether any payment was lost, duplicated, delayed, or left in an uncertain state.
- Reconcile affected records before retrying financial operations.
- Notify affected customers through approved support processes when required.
- Record impact, remediation, and any outstanding follow-up.

## 9. Data and migration safety

Application rollback does not imply database rollback. Use expand-and-contract migrations:
- The previous application version must remain compatible during the deployment window.
- Avoid destructive schema changes until all dependent application versions have been retired.
- Do not automatically reverse a migration when doing so could destroy or corrupt customer data.
- Escalate suspected data corruption to the database owner and incident commander.

## 10. Current implementation status and limitations

| Capability | Status |
|---|---|
| AWS K3s Blue/Green and Istio traffic management demonstration | Implemented and documented |
| Manual traffic rollback to stable Blue release | Demonstrated and evidenced |
| Kubernetes application health probes | Present in application deployment manifests |
| Redis-backed session continuity demonstration | Validated in the AWS demo |
| Prometheus server and scrape configuration | Deployed on AWS K3s; configured targets verified healthy |
| Live Prometheus alert rules | Four demonstration rules loaded and inspected |
| Prometheus metrics instrumentation for NovaPay business outcomes | Not implemented |
| kube-state-metrics and Alertmanager deployment | Deployed and validated in the AWS demonstration |
| Alertmanager-to-controller webhook | Validated using a synthetic alert submitted directly to Alertmanager |
| Controller-driven Istio rollback | Live Blue 100% / Green 0% routing change demonstrated |
| Prometheus-generated alert through the complete rollback signal chain | Not yet demonstrated |
| Controller final operating mode | `DRY_RUN=true` after the controlled test |
| Production SLO baselines and approved thresholds | Require measurement and approval |
| High-availability monitoring and deployment control | Not implemented in the single-node K3s demonstration |

The alert files in this deliverable are examples to be reviewed and adapted. They must not be treated as live alerts until the required metric sources, labels, scrape jobs, alert evaluation, and receivers are installed and tested.

## 11. References

- `docs/06-aws-deployment/aws-k3s-istio-canary.md`
- `docs/05-environment-promotion/environment-promotion.md`
- `docs/04-database-migration/expand-and-contract.md`
- `monitoring/prometheus/novapay-rollback-alerts.yaml`
- `monitoring/alertmanager/alertmanager-routing.example.yaml`


## 12. AWS live implementation evidence

The AWS implementation and controlled rollback test are documented in
`docs/06-aws-deployment/monitoring-and-automated-rollback.md`.

The exported live Kubernetes configuration is retained under
`evidence/day8-aws-monitoring/live-config/`.

The controller's live routing test used a synthetic alert submitted
directly to Alertmanager. It demonstrated the webhook, authentication,
Blue availability guard, Kubernetes API patch, and resulting Istio
routing change. It did not demonstrate a Prometheus-generated alert
triggering the complete chain.

The controller was returned to `DRY_RUN=true` after the test. Production
SLO baselines, business metrics, Grafana dashboards, multi-node
resilience, and production-grade high availability remain outstanding.

## AI Assistance and Attribution

AI tools assisted with technical research, documentation drafting,
troubleshooting and review. The learner is responsible for the
design decisions, implementation, execution, validation and
understanding of the work presented here. All implementation
claims are subject to the evidence and limitations documented
in this repository.

## Related documents

- [Observability strategy](../07-observability/observability-strategy.md)
- [AWS monitoring and automated rollback evidence](../06-aws-deployment/monitoring-and-automated-rollback.md)
- [Blue-Green deployment strategy](../02-deployment-strategies/blue-green.md)
- [Canary deployment strategy](../02-deployment-strategies/canary.md)
- [Pipeline architecture](../01-pipeline-architecture/architecture.md)