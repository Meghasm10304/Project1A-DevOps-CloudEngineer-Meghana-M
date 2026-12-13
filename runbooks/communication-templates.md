# NovaPay Incident Communication Templates

## 1. Usage Guidelines

Use these templates during incident detection, acknowledgement, investigation, mitigation, recovery and closure.

Before sending:
- Replace every placeholder with verified information.
- Include the incident ID and timestamp with timezone.
- State what is known, what is unknown and what is being investigated.
- Identify the communication owner.
- Include the next update time.
- Do not include credentials, tokens, payment card data, session cookies or unnecessary personal information.
- Do not promise a restoration time unless the technical owner has approved a defensible estimate.

These are internal templates. External customer, legal or regulatory communications require approval from the designated business, legal, privacy or compliance owner.

## 2. Severity-Based Communication Expectations

| Severity | Initial acknowledgement | Update frequency | Audience |
|---|---|---|---|
| SEV-1 Critical | Within 5 minutes | Every 15 minutes | Technical responders, business leadership and security/privacy stakeholders when relevant |
| SEV-2 High | Within 15 minutes | Every 30 minutes | Technical responders and affected business stakeholders |
| SEV-3 Medium | Within 1 business hour | Every 4 business hours | Relevant technical owner and affected stakeholders |
| SEV-4 Low | Within 1 business day | At agreed milestones | Assigned owner and relevant stakeholders |

These are proposed internal response targets, not statutory or regulatory notification deadlines.

## 3. Stage 1 — Initial Detection and Acknowledgement

### Technical audience

```text
[NOVAPAY INCIDENT — INITIAL TECHNICAL NOTICE]

Incident ID: [INCIDENT-ID]
Severity: [SEV-1/SEV-2/SEV-3/SEV-4]
Detected at: [DATE TIME TIMEZONE]
Environment: [ENVIRONMENT]
Affected component: [API/K3S/ISTIO/POSTGRESQL/REDIS/CI-CD]
Detection source: [ALERT/REPORT/MONITOR]

Observed symptoms:
[VERIFIED TECHNICAL SYMPTOMS]

Current impact:
[KNOWN SERVICE IMPACT]

Incident lead: [NAME/ROLE]
Technical owner: [NAME/ROLE]

Immediate action:
[INVESTIGATION OR CONTAINMENT ACTION]

Next update: [TIME TIMEZONE]
```

### Business audience

```text
[NOVAPAY SERVICE INCIDENT NOTICE]

Incident ID: [INCIDENT-ID]
Severity: [SEVERITY]
Start/detection time: [DATE TIME TIMEZONE]

We are investigating an issue affecting [SERVICE OR CUSTOMER JOURNEY].

Known impact:
[CONFIRMED BUSINESS IMPACT]

Current response:
[WHAT THE RESPONSE TEAM IS DOING]

Payment status:
[CONFIRMED STATUS OR UNDER INVESTIGATION]

We will provide the next update by [TIME TIMEZONE].

Contact: [COMMUNICATION OWNER]
```

### Regulatory/legal/privacy audience

```text
[RESTRICTED INCIDENT ASSESSMENT NOTICE]

Incident ID: [INCIDENT-ID]
Detection time: [DATE TIME TIMEZONE]
Affected environment: [ENVIRONMENT]
Potentially affected systems: [SYSTEMS]

Confirmed facts:
[FACTS ONLY]

Potential data categories involved:
[KNOWN CATEGORIES OR NOT YET DETERMINED]

Containment actions:
[CONFIRMED ACTIONS]

Evidence preserved:
[LOGS/ALERTS/CHANGE RECORDS]

Open questions:
[UNRESOLVED QUESTIONS]

Requested action:
Please assess applicable legal, privacy, contractual and regulatory obligations and determine whether formal notification is required.

Incident contact: [AUTHORIZED OWNER]
Next update: [TIME TIMEZONE]
```

Do not send this template to a regulator or external party without authorization.

## 4. Stage 2 — Investigation Update

### Technical audience

```text
[NOVAPAY TECHNICAL INVESTIGATION UPDATE]

Incident ID: [INCIDENT-ID]
Severity: [SEVERITY]
Update time: [DATE TIME TIMEZONE]

Investigation findings:
[CONFIRMED FINDINGS]

Systems checked:
[KUBERNETES/ISTIO/API/POSTGRESQL/REDIS/PROMETHEUS]

Current health:
[REPLICA STATUS, ERROR RATE, LATENCY AND DEPENDENCY STATUS]

Working hypothesis:
[HYPOTHESIS — CLEARLY LABELLED, NOT CONFIRMED]

Actions underway:
[ACTION, OWNER, STATUS]

Risks or blockers:
[DETAILS]

Next update: [TIME TIMEZONE]
```

### Business audience

```text
[NOVAPAY BUSINESS INVESTIGATION UPDATE]

Incident ID: [INCIDENT-ID]
Severity: [SEVERITY]
Update time: [DATE TIME TIMEZONE]

We have confirmed:
[PLAIN-LANGUAGE FINDINGS]

Business impact:
[KNOWN IMPACT AND ANY CHANGE SINCE THE LAST UPDATE]

Response underway:
[HIGH-LEVEL ACTION]

Current status:
[INVESTIGATING / MITIGATING / MONITORING]

We have not yet confirmed:
[IMPORTANT UNKNOWNS]

Next update: [TIME TIMEZONE]
```

### Regulatory/legal/privacy audience

```text
[RESTRICTED INCIDENT INVESTIGATION UPDATE]

Incident ID: [INCIDENT-ID]
Update time: [DATE TIME TIMEZONE]

Confirmed findings:
[VERIFIED FACTS]

Affected systems and data:
[CONFIRMED SCOPE OR UNKNOWN]

Timeline changes:
[NEW TIMELINE EVIDENCE]

Containment status:
[STATUS AND EVIDENCE]

Potential obligations:
[ASSESSMENT STATUS — OWNER TO DETERMINE]

Outstanding evidence:
[ITEMS AND RESPONSIBLE OWNER]

Next review/update: [TIME TIMEZONE]
```

## 5. Stage 3 — Mitigation and Containment Update

### Technical audience

```text
[NOVAPAY TECHNICAL MITIGATION UPDATE]

Incident ID: [INCIDENT-ID]
Severity: [SEVERITY]
Update time: [DATE TIME TIMEZONE]

Mitigation applied:
[CHANGE OR ACTION]

Affected components:
[COMPONENTS]

Before state:
[OBSERVED STATE]

After state:
[OBSERVED STATE]

Validation:
[HEALTH CHECKS, ERROR RATE, LATENCY, REPLICA STATUS]

Remaining risks:
[KNOWN RISKS]

Rollback or recovery status:
[STATUS]

Next update: [TIME TIMEZONE]
```

### Business audience

```text
[NOVAPAY BUSINESS MITIGATION UPDATE]

Incident ID: [INCIDENT-ID]
Update time: [DATE TIME TIMEZONE]

Action taken:
[PLAIN-LANGUAGE DESCRIPTION]

Service status:
[RESTORED / PARTIALLY RESTORED / STILL DEGRADED]

Customer/payment impact:
[CONFIRMED STATUS]

Remaining limitations:
[KNOWN LIMITATIONS]

The team is validating the recovery and will provide another update by [TIME TIMEZONE].
```

### Regulatory/legal/privacy audience

```text
[RESTRICTED INCIDENT CONTAINMENT UPDATE]

Incident ID: [INCIDENT-ID]
Update time: [DATE TIME TIMEZONE]

Containment measures:
[CONFIRMED MEASURES]

Implementation time:
[DATE TIME TIMEZONE]

Systems affected:
[CONFIRMED SCOPE]

Evidence preservation:
[STATUS]

Potential data exposure:
[CONFIRMED / NOT CONFIRMED / UNDER INVESTIGATION]

Further action:
[OWNER AND NEXT ACTION]

The designated legal/privacy owner should determine any required notifications and deadlines.
```

## 6. Stage 4 — Recovery and Service Validation

### Technical audience

```text
[NOVAPAY TECHNICAL RECOVERY UPDATE]

Incident ID: [INCIDENT-ID]
Update time: [DATE TIME TIMEZONE]

Recovery state:
[RECOVERED / PARTIALLY RECOVERED / NOT RECOVERED]

Validation results:
- API health/readiness: [RESULT]
- Payment smoke test: [RESULT]
- PostgreSQL: [RESULT]
- Redis: [RESULT]
- Blue/Green replicas: [RESULT]
- Istio traffic weights: [RESULT]
- 5xx rate and latency: [RESULT]
- Prometheus/Alertmanager: [RESULT]

Observation window:
[START-END TIMEZONE]

Outstanding issues:
[DETAILS]

Technical owner: [NAME/ROLE]
Next update: [TIME TIMEZONE]
```

### Business audience

```text
[NOVAPAY BUSINESS RECOVERY UPDATE]

Incident ID: [INCIDENT-ID]
Update time: [DATE TIME TIMEZONE]

Service status:
[RESTORED / PARTIALLY RESTORED]

Customer impact:
[CONFIRMED IMPACT]

Payment processing status:
[CONFIRMED STATUS]

Validation:
[PLAIN-LANGUAGE SUMMARY]

Monitoring:
[CONTINUING / COMPLETED]

We will confirm closure after the agreed stability checks.
Next update: [TIME TIMEZONE]
```

### Regulatory/legal/privacy audience

```text
[RESTRICTED INCIDENT RECOVERY ASSESSMENT]

Incident ID: [INCIDENT-ID]
Update time: [DATE TIME TIMEZONE]

Service recovery:
[STATUS AND TIME]

Affected systems/data:
[CURRENT CONFIRMED SCOPE]

Evidence and timeline:
[RECORD LOCATIONS]

Security/privacy assessment:
[STATUS PROVIDED BY AUTHORIZED OWNER]

Outstanding risks:
[DETAILS]

Required follow-up:
[LEGAL/PRIVACY/COMPLIANCE OWNER AND ACTION]

This update is an operational status report, not a determination that all notification obligations have been satisfied.
```

## 7. Stage 5 — Incident Resolution and Closure

### Technical audience

```text
[NOVAPAY TECHNICAL INCIDENT RESOLUTION]

Incident ID: [INCIDENT-ID]
Final severity: [SEVERITY]
Incident start: [DATE TIME TIMEZONE]
Recovery time: [DATE TIME TIMEZONE]
Closure time: [DATE TIME TIMEZONE]

Resolution:
[WHAT RESTORED SERVICE]

Root cause:
[CONFIRMED CAUSE OR STILL UNDER REVIEW]

Final validation:
[TESTS AND MONITORING RESULTS]

Follow-up actions:
[ACTION, OWNER, DUE DATE]

Postmortem:
[REQUIRED / SCHEDULED / NOT REQUIRED — REASON]

Incident lead: [NAME/ROLE]
```

### Business audience

```text
[NOVAPAY BUSINESS INCIDENT RESOLVED]

Incident ID: [INCIDENT-ID]
Resolution time: [DATE TIME TIMEZONE]

The issue affecting [SERVICE/CUSTOMER JOURNEY] has been [RESOLVED / MITIGATED].

Confirmed business impact:
[SUMMARY]

Payment impact:
[CONFIRMED SUMMARY]

Current service status:
[STATUS]

Follow-up:
[POST-INCIDENT REVIEW OR PREVENTIVE WORK]

Thank you for your patience. Contact [OWNER/CHANNEL] with further questions.
```

### Regulatory/legal/privacy audience

```text
[RESTRICTED INCIDENT CLOSURE ASSESSMENT]

Incident ID: [INCIDENT-ID]
Closure assessment date: [DATE TIME TIMEZONE]

Incident summary:
[FACTUAL SUMMARY]

Confirmed impact:
[DETAILS]

Response timeline:
[REFERENCE TO APPROVED TIMELINE]

Containment and recovery:
[CONFIRMED ACTIONS]

Evidence retained:
[APPROVED RECORD LOCATIONS]

Open legal/privacy/compliance actions:
[OWNER, ACTION, DUE DATE]

Notification decision:
[TO BE COMPLETED BY AUTHORIZED LEGAL/PRIVACY/COMPLIANCE OWNER]

This record does not itself constitute an external regulatory notification.
```

## 8. Severity-Specific Message Guidance

For every incident stage, select the matching audience template above and apply the requirements for the incident's severity below. This creates a consistent stage-by-severity communication approach without maintaining duplicate message text.

Use the relevant stage template above and apply these additional expectations:

| Severity | SEV-specific message requirements |
|---|---|
| SEV-1 Critical | Mark messages critical; state widespread or serious impact clearly; identify incident lead; notify leadership promptly; update every 15 minutes. |
| SEV-2 High | State the affected capability and degradation; identify mitigation owner; update every 30 minutes. |
| SEV-3 Medium | Explain limited impact and available workaround; identify assigned owner; update every 4 business hours. |
| SEV-4 Low | Describe the minor issue, risk and planned action; communicate at agreed milestones. |

Never downgrade the urgency of a message merely to make the incident appear less serious.

## 9. Internal Status Channel Short Update

For chat tools or incident channels:

```text
[INCIDENT-ID] [SEVERITY] [STATUS] — [SERVICE]
Time: [TIME TIMEZONE]
Impact: [CONFIRMED IMPACT]
Action: [CURRENT ACTION]
Owner: [NAME/ROLE]
Next update: [TIME TIMEZONE]
```

## 10. Communication Approval and Recordkeeping

- The incident lead approves severity and operational status.
- The communications owner coordinates internal updates.
- The business owner approves business-facing statements where required.
- The designated legal/privacy/compliance owner approves regulatory and legally sensitive communications.
- Preserve sent messages and approval records in the incident record.
- Record timestamps and timezone consistently.
- Correct inaccurate information promptly and visibly.
- Share only the minimum necessary information with each audience.


## 11. References

- [Google SRE — Incident Management Guide](https://sre.google/resources/practices-and-processes/incident-management-guide/): consistent stakeholder communication, response roles and coordination.
- [PagerDuty — Incident Severity Classification](https://www.pagerduty.com/resources/incident-management-response/learn/incident-severity-classification/): severity-based escalation and communication expectations.
- [Google SRE Workbook — Postmortem Culture](https://sre.google/workbook/postmortem-culture/): learning-focused incident reviews and transparent follow-up.

## AI Assistance and Attribution

AI tools assisted with technical research, documentation drafting,
troubleshooting and review. The learner is responsible for the
design decisions, implementation, execution, validation and
understanding of the work presented here. All implementation
claims are subject to the evidence and limitations documented
in this repository.
