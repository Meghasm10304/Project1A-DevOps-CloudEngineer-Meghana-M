# NovaPay Incident Response Playbook

## 1. Purpose and Scope

This playbook defines how the NovaPay team identifies, classifies, responds to, communicates and learns from operational incidents.

It covers incidents involving:
- NovaPay Payments API availability and correctness.
- Kubernetes workloads and the K3s cluster.
- Istio ingress and Blue-Green/canary traffic routing.
- PostgreSQL persistence and Flyway migrations.
- Redis-backed session management.
- CI/CD releases and container image integrity.
- Prometheus, Alertmanager and automated rollback.

The severity targets in this document are proposed internal operating targets for this project. They are not statutory reporting deadlines or a claim of compliance with a particular external standard.

## 2. Incident Principles

1. Protect customers and payment data first.
2. Stabilize service before attempting complex diagnosis.
3. Assign one incident lead to coordinate response.
4. Preserve logs, timestamps and evidence.
5. Communicate confirmed facts; distinguish facts from hypotheses.
6. Do not expose credentials, tokens, payment card data or personal information in incident channels.
7. Do not delete persistent volumes or perform destructive recovery without an approved recovery plan.
8. Record decisions, owners and timestamps.

## 3. Severity Classification and Response Targets

| Severity | Description | NovaPay example | Initial acknowledgement target | Update target |
|---|---|---|---|---|
| SEV-1 Critical | Major outage, widespread payment failure, suspected compromise or serious data-integrity risk | API unavailable, widespread payment processing failure, confirmed security incident | Within 5 minutes | Every 15 minutes |
| SEV-2 High | Significant service degradation affecting an important capability or substantial user group | Sustained high 5xx rate, loss of one color with limited recovery capacity, database performance issue | Within 15 minutes | Every 30 minutes |
| SEV-3 Medium | Limited impact with a workaround; core service remains available | Isolated endpoint failures, intermittent latency, non-critical integration degradation | Within 1 business hour | Every 4 business hours |
| SEV-4 Low | Minor issue, cosmetic defect, documentation issue or low-risk operational warning | Non-urgent dashboard issue or isolated non-impacting alert | Within 1 business day | At agreed milestones |

Response targets are internal goals for acknowledgement and communication, not guaranteed restoration times.

### Severity assignment guidance

- Assign the highest severity reasonably supported by observed impact.
- Consider customer impact, payment correctness, data integrity, security, duration and scope.
- Escalate immediately when impact expands or new evidence indicates greater risk.
- Reduce severity only after the incident lead records the reason and confirms service stability.
- If security or personal/payment data exposure is suspected, involve the designated security/privacy owner immediately, regardless of the initial technical severity.

## 4. Incident Roles

| Role | Responsibility |
|---|---|
| Incident lead | Owns severity, coordination, priorities, decisions and closure. |
| Technical lead | Directs investigation, mitigation and recovery. |
| Communications owner | Prepares and distributes approved stakeholder updates. |
| Application owner | Investigates application behavior and validates payment API recovery. |
| Platform owner | Investigates K3s, Istio, infrastructure and monitoring. |
| Database owner | Assesses database health, migrations, persistence and recovery risks. |
| Security/privacy contact | Assesses suspected security or data exposure and coordinates required escalation. |
| Scribe | Records timeline, decisions, evidence, actions and owners. |

For a small team, one responder may hold several roles. For SEV-1 and SEV-2 incidents, explicitly identify the incident lead and communications owner.

## 5. Seven-Step Incident Response Workflow

### Step 1 — Detect and record

Sources may include:
- Prometheus alerts and Alertmanager notifications.
- Application health and readiness checks.
- Kubernetes pod, node and deployment status.
- Istio request/error/latency telemetry.
- CI/CD workflow failures.
- Customer or operator reports.

Create an incident record containing:
- Unique incident identifier.
- Detection time and timezone.
- Detection source and alert name.
- Affected service/environment.
- Initial observed symptoms.
- Reporter and incident owner.

**Decision:** If the signal is unverified, investigate promptly. If customer impact or a critical risk is credible, declare an incident while validating details; do not delay escalation waiting for perfect certainty.

### Step 2 — Triage and classify

1. Estimate customer and business impact.
2. Determine whether payments are failing, delayed, duplicated or potentially inconsistent.
3. Assess availability, error rate and latency.
4. Check whether a recent deployment or configuration change correlates with the issue.
5. Assign SEV-1 through SEV-4.
6. Assign the incident lead and technical owner.

**Decision:**
- Suspected security compromise or sensitive-data exposure: immediately involve the security/privacy contact.
- Widespread payment failure or serious data-integrity risk: treat as SEV-1 unless evidence justifies otherwise.
- Uncertain impact: use the higher plausible severity and reassess as evidence develops.

### Step 3 — Mobilize and communicate

1. Open the incident communication channel or record.
2. Notify responders according to severity.
3. Name the incident lead, technical lead and communications owner.
4. Send the initial stakeholder update.
5. Establish the next update time.

**Decision:** If the incident worsens, increase severity and escalate. If the situation is stable, continue investigation at the assigned severity.

### Step 4 — Investigate and establish scope

Use read-only checks first where practical.

Examples:

```bash
kubectl get nodes
kubectl get pods -n novapay-demo -o wide
kubectl get deployments -n novapay-demo
kubectl get virtualservice novapay-routing -n novapay-demo -o yaml
kubectl get pods -n monitoring
```

Inspect:
- API health, application logs and recent releases.
- Blue and Green replica availability.
- Istio traffic weights and ingress behavior.
- PostgreSQL and Redis readiness.
- Prometheus alerts, targets and relevant time series.
- Recent manifest, secret-reference or configuration changes.

Preserve relevant logs and timestamps. Redact sensitive information before sharing evidence.

**Decision:**
- If a recent release is strongly correlated and the previous color is healthy, prepare a controlled traffic rollback.
- If database integrity may be affected, stop risky writes or migrations only through an approved application/database procedure.
- If evidence suggests compromise, preserve evidence and follow the security response process.

### Step 5 — Mitigate and stabilize

Choose the least risky mitigation that restores safe service.

Possible actions:
- Stop further canary progression.
- Route traffic back to the healthy color.
- Restart or replace an unhealthy workload only after assessing impact.
- Restore a known-good configuration.
- Disable a faulty non-essential integration through an approved change.
- Apply a database recovery procedure only with database-owner approval.

For the demonstrated NovaPay environment, a traffic rollback can restore Blue to 100% and Green to 0% after confirming Blue is healthy.

**Decision:**
- If mitigation restores service, continue to recovery validation.
- If mitigation fails or creates additional impact, stop and escalate to the incident lead.
- Never assume traffic rollback reverses database migrations or already-processed payments.

### Step 6 — Recover and validate

Confirm:
- API health and readiness are healthy.
- Payment API smoke tests pass using approved non-production test data where appropriate.
- PostgreSQL and Redis are healthy.
- Expected replicas are available.
- Istio routing matches the approved safe configuration.
- 5xx rate and latency have returned to acceptable levels.
- Monitoring and alert delivery are functioning.
- No continuing data-integrity or security concern remains.

Record the validation window and evidence.

**Decision:**
- If service remains unstable, return to investigation and mitigation.
- If service is stable, the incident lead may declare recovery and move to monitoring.
- Do not close an incident solely because an alert has cleared.

### Step 7 — Close, review and learn

1. Confirm the service owner accepts the recovery state.
2. Record the end time and customer/business impact.
3. Notify stakeholders that the incident is resolved or mitigated.
4. Preserve the incident timeline and evidence.
5. Schedule a post-incident review for SEV-1 and SEV-2 incidents; schedule one for lower severities when useful.
6. Create corrective actions with owners and due dates.
7. Close the incident after required actions and documentation are recorded.

## 6. Escalation and Communication Matrix

| Severity | Technical responders | Business audience | Security/privacy audience | Update cadence |
|---|---|---|---|---|
| SEV-1 | Immediate incident lead, application, platform and database owners | Immediate notification to business owner/leadership | Immediate escalation if security or data exposure is suspected | Every 15 minutes |
| SEV-2 | Incident lead and relevant technical owners | Notify business owner | Notify when incident scope warrants it | Every 30 minutes |
| SEV-3 | Relevant service owner and on-call responder | Notify affected stakeholder when impact is material | Consult if sensitive-data risk emerges | Every 4 business hours |
| SEV-4 | Assigned owner through normal work queue | Inform when relevant | As required by risk | At agreed milestones |

### Audience-specific communication

**Technical responders**
- Affected services and environment.
- Alert names, error rates, latency and replica status.
- Recent changes and relevant logs.
- Mitigation options, risks and validation results.
- Named action owners and timestamps.

**Business stakeholders**
- What service or customer journey is affected.
- Known business impact, clearly separated from estimates.
- Whether payments are delayed, failing or under investigation.
- Current mitigation and expected next update.
- Avoid unexplained infrastructure jargon.

**Regulatory, legal and privacy stakeholders**
- Confirmed facts, affected systems and known data categories.
- Detection and response timeline.
- Containment actions and evidence preservation.
- Unknowns and ongoing assessment.
- The designated legal/privacy/compliance owner determines applicable notification obligations, recipients and deadlines.

Do not send external or regulatory notifications without authorization from the designated owner. Do not speculate about legal obligations or claim compliance based solely on this playbook.

## 7. Communication Templates

Use the templates in `runbooks/communication-templates.md`. Tailor each message to the severity, audience and verified facts. Every update should include the incident identifier, timestamp, current status, impact, actions and next update time.

## 8. Post-Incident Review

### Review principles

- Focus on system conditions and contributing factors, not blame.
- Separate confirmed causes from hypotheses.
- Include detection, response, mitigation and recovery performance.
- Identify both technical and process improvements.
- Give every action an owner and target date.
- Review whether monitoring and alerts provided timely, actionable signals.

### Postmortem report template

Copy this template for each significant incident:

```markdown
# NovaPay Incident Postmortem

## Incident metadata
- Incident ID:
- Title:
- Severity:
- Date:
- Start time and timezone:
- Detection time:
- Mitigation time:
- Recovery time:
- Incident lead:
- Authors/reviewers:
- Status: Draft / Reviewed / Final

## Executive summary
Describe what happened, the affected service and the final outcome.

## Customer and business impact
- Affected users or systems:
- Payment impact:
- Duration:
- Confirmed impact:
- Unknowns or estimates:

## Detection
- Detection source:
- Alert or report:
- Was detection timely?
- What was missed?

## Timeline
| Timestamp and timezone | Event or decision | Owner |
|---|---|---|
| | | |

## Technical analysis
- Trigger:
- Root cause, if confirmed:
- Contributing factors:
- Systems and dependencies involved:
- Evidence and links:

## Response and recovery
- Triage and severity decisions:
- Communications:
- Mitigation:
- Recovery validation:
- What worked well:
- What could be improved:

## Corrective and preventive actions
| Action | Priority | Owner | Due date | Status |
|---|---|---|---|---|
| | | | | |

## Lessons learned
- Technical:
- Monitoring and alerting:
- Deployment/release process:
- Documentation and training:

## Approvals
- Incident lead:
- Service owner:
- Security/privacy review, if applicable:
- Review date:
```

## 9. Incident Closure Criteria

An incident may be closed when:
1. Service has been restored or an explicitly accepted mitigation is in place.
2. Customer and business impact has been recorded to the extent known.
3. Relevant technical and security/privacy owners have been informed.
4. Evidence and timeline are preserved.
5. Stakeholders have received a resolution update.
6. Follow-up actions have owners and due dates.
7. Required post-incident review is scheduled or completed.

## 10. Operational References

- `runbooks/deployment-runbook.md`
- `runbooks/communication-templates.md`
- `docs/06-aws-deployment/monitoring-and-automated-rollback.md`
- `docs/06-rollback-specification/rollback-specification.md`
- `monitoring/prometheus/novapay-rollback-alerts.yaml`
- `monitoring/alertmanager/alertmanager.yml`
- `monitoring/rollback-controller/controller.py`
- [Google SRE — Incident Management Guide](https://sre.google/resources/practices-and-processes/incident-management-guide/): incident preparation, roles, response coordination and stakeholder communication.
- [Google SRE Workbook — Postmortem Culture](https://sre.google/workbook/postmortem-culture/): real incident case study, blameless analysis and corrective actions.
- [PagerDuty — Incident Severity Classification](https://www.pagerduty.com/resources/incident-management-response/learn/incident-severity-classification/): impact-based severity definitions and response alignment.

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
- [Observability strategy](../docs/07-observability/observability-strategy.md)
- [AWS monitoring and automated rollback evidence](../docs/06-aws-deployment/monitoring-and-automated-rollback.md)
- [Deployment runbook](deployment-runbook.md)