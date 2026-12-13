# NovaPay Compliance Gate Specification

**Status:** Day 5 assessment deliverable
**Version:** 1.0
**Scope:** CI/CD controls for a banking-oriented payment application
**Classification:** Engineering control design; not a compliance certification or legal opinion

## 1. Purpose and operating principles

This specification defines six mandatory security and compliance gates:

1. Static Application Security Testing (SAST)
2. Dynamic Application Security Testing (DAST)
3. Dependency vulnerability and SBOM validation
4. Open-source licence compliance
5. Kubernetes policy and workload security
6. Infrastructure-as-Code and configuration security

The numeric limits below are **NovaPay engineering policy targets**, not numeric thresholds prescribed by RBI or PCI DSS. Regulatory requirements establish control objectives; organisations define risk-based thresholds, remediation SLAs, and evidence requirements.

A gate fails closed when its scanner fails, its report is missing or malformed, or its result cannot be interpreted. A successful scan with no report is not a pass.

### Severity model

| Severity | Definition | Default pipeline treatment |
|---|---|---|
| Critical | Exploitable issue with severe impact to payment processing, sensitive data, or system control | Block; no routine exception |
| High | Significant exploitable weakness or control failure | Block unless a narrowly scoped, approved exception is permitted |
| Medium | Material weakness with constrained exploitability or impact | Remediate or use a time-bound exception |
| Low | Limited impact or difficult-to-exploit weakness | Record and track |
| Informational | Hardening advice or non-security observation | Record; does not independently block |

Severity is assigned by the scanner and risk-ranking process. CVSS is one input, not a substitute for business-impact assessment.

## 2. Gate specifications

### Gate G1 — SAST / secure source code

**Purpose:** Detect security defects in application source code before release.
**Tooling:** SonarQube; quality-gate evaluation in CI.

| Severity / metric | Required threshold |
|---|---:|
| Critical findings | 0 |
| High findings | 0 |
| Medium findings | At most 10 open; no new Medium findings on changed code |
| Low / Informational | Report and track |
| New-code coverage | At least 80% |
| New-code duplication | At most 3% |
| Quality gate | Must pass |

**Remediation:** Critical/High findings block release and require correction plus regression tests. Medium findings require remediation or an approved scoped exception. Coverage failures require meaningful tests, not coverage-only tests.

**Implementation status:** SonarQube analysis runs in CI and waits for the configured quality gate. The numeric thresholds above must be configured and independently verified in the SonarQube quality profile before being claimed as enforced.

**Mapping:** RBI 2026 Chapter V, paragraphs 79–86 (application security lifecycle and secure development); PCI DSS 6.2.1–6.2.4.

### Gate G2 — DAST / running application security

**Purpose:** Identify exploitable weaknesses in the running API/application.
**Tooling:** OWASP ZAP API scan against OpenAPI.

| Severity | Required threshold |
|---|---:|
| Critical | 0 |
| High | 0 |
| Medium | At most 5 accepted findings, each with owner and remediation ticket |
| Low / Informational | Record and review |
| Failed scan / missing report | Block |

**Remediation:** Critical/High findings block release until corrected and rescanned. Medium findings require exploitability and impact review, owner, due date, and remediation. A failed scan requires repair of the target, authentication, OpenAPI input, or scanner execution followed by a rerun.

**Implementation status:** ZAP API scanning and a separate High-risk report gate run in CI. The workflow also fails if scan/report generation fails. Baseline and authenticated ZAP API scanning and High-risk report enforcement were validated in GitHub Actions Run #55. The Medium threshold above is not demonstrated as enforced. ZAP does not replace production runtime web-application protection.

**Mapping:** RBI 2026 Chapter V paragraphs 79–86 and 149–155; PCI DSS 6.4.1 and 6.4.2. ZAP is supporting test evidence, not the runtime protection required by 6.4.2.

### Gate G3 — Dependency vulnerability and SBOM

**Purpose:** Identify known vulnerabilities in application/container dependencies and preserve component inventory evidence.
**Tooling:** CycloneDX Maven SBOM, Syft container SBOM, Trivy.

| Finding / metric | Required threshold |
|---|---:|
| Critical vulnerabilities | 0 |
| High vulnerabilities with CVSS > 8.0 | 0 |
| Medium vulnerabilities | At most 10; each has owner and due date |
| Low vulnerabilities | Record and track |
| SBOM | Valid SBOM required for every release |
| Missing/invalid report | Block |

**Remediation:** Critical/High findings require upgrade, replacement, isolation, or removal before release. If no fix exists, document compensating controls and obtain permitted risk approval. Medium findings need an owner and remediation date. Missing reports require regeneration; absent results never mean zero vulnerabilities.

**Implementation status:** Maven CycloneDX and Syft generate SBOMs. Trivy scans the container. A separate Python report gate enforces the current Critical/High policy. CI retains SBOM and vulnerability evidence. The Medium threshold is a target, not currently demonstrated as enforced.

**Mapping:** RBI 2026 Chapter V paragraphs 98–103 (patch, vulnerability and change management); PCI DSS 6.3.1–6.3.3.

### Gate G4 — Open-source licence compliance

**Purpose:** Prevent unapproved licence obligations or incompatible licence use.
**Tooling:** CycloneDX licence metadata and `pipeline/security/scripts/report_gate.py`.

| Finding | Required threshold |
|---|---|
| GPL-only | 0 |
| AGPL | 0 |
| SSPL | 0 |
| Unknown licence | Legal review before production |
| Dual/multiple licence expression | Legal review before production |
| MIT / BSD / Apache-2.0 | Pass subject to notices and obligations |
| Missing SBOM/licence metadata | Review; do not silently pass for production |

Licence identifiers alone do not determine compatibility. Legal review must consider the exact licence text/version, linking and distribution model, modifications, notices, source-offer obligations, and organisational policy.

**Remediation:** Replace/remove prohibited dependencies or obtain a documented Legal determination. Identify authoritative upstream terms for unknown/dual licences. Regenerate SBOMs or obtain reliable licence evidence when metadata is missing.

**Implementation status:** The current gate blocks configured GPL-only, AGPL, and SSPL identifiers. Unknown and dual-licence findings are REVIEW. Existing tests show REVIEW findings do not currently fail the CI command. Mandatory Legal approval before production is therefore a target workflow, not an enforced release approval today.

**Mapping:** RBI third-party/technology risk governance themes where applicable; PCI DSS 6.3.2 and 12.8 where third-party software/service-provider management applies. These mappings do not mean PCI DSS prescribes a licence deny-list.

### Gate G5 — Kubernetes policy and workload security

**Purpose:** Prevent insecure workload, pod, image, and resource configurations.
**Tooling:** OPA 1.23.0, Rego, Python policy evaluator, manifest validation, JSON Schema audit evidence.

| Severity / control | Required threshold |
|---|---:|
| Critical policy violations | 0 |
| High policy violations | 0 |
| Privileged containers / privilege escalation | 0; non-waivable |
| Host namespace / hostPath violations | 0 |
| Missing CPU/memory requests or limits | 0 |
| Missing required probes | 0 |
| Unapproved or mutable production image references | 0 |
| Unresolved policy violations | 0 |
| OPA/evidence errors | 0 |

All violations block by default. A waiver is valid only where the policy permits it and the exception exactly matches repository, commit, environment, namespace, workload, manifest, and policy subject. Unknown violations remain unresolved and block.

**Remediation:** Correct security context, remove host access, define resource requests/limits and probes, and use approved immutable image digests. OPA/evidence errors require fixing the policy, manifest, execution, or schema and rerunning validation.

**Implementation status:** Three Rego policy modules, Python validation/evaluation, exception validation, policy tests, and JSON Schema-validated audit evidence are implemented. Local strict OPA validation passed and 18/18 Rego tests passed, including production image registry, digest immutability, and init-container provenance scenarios. CI evaluates selected Deployment manifests; cluster admission enforcement is not implemented.

**Mapping:** RBI 2026 secure configuration and application security lifecycle themes; PCI DSS 6.2.1–6.2.4 and 6.5.1–6.5.6 where secure development and controlled deployment are in scope.

### Gate G6 — Infrastructure-as-Code and deployment configuration

**Purpose:** Detect insecure cloud, Kubernetes, network, identity, and infrastructure configuration.
**Tooling target:** Checkov or equivalent IaC scanner, Kubernetes schema validation, policy-as-code.

| Severity / control | Required threshold |
|---|---:|
| Critical IaC findings | 0 |
| High IaC findings | 0 |
| Medium findings | At most 5, each with owner and remediation date |
| Public administrative interfaces | 0 |
| Unencrypted sensitive storage or transport | 0 |
| Wildcard administrative permissions | 0 |
| Missing required resource limits / health checks | 0 |
| Missing scan/validation evidence | Block |

**Remediation:** Correct critical/high Terraform, cloud, network, IAM, or Kubernetes findings before deployment. Restrict public ingress, enable approved encryption, replace wildcard IAM with least-privilege roles, and assign owners/dates to Medium findings.

**Implementation status:** Existing Kubernetes policies cover selected workload configuration. A dedicated Checkov/Terraform scan and the complete thresholds above are not integrated into CI. This is a specified target, not an implemented pipeline gate.

**Mapping:** RBI secure configuration, network management, cryptographic controls and change-management themes; PCI DSS 6.5.1–6.5.6, and Requirements 2 and 4 where applicable.

## 3. Exception and risk-acceptance workflow

Exceptions are risk decisions, not a mechanism to bypass scanner failures or conceal unresolved findings.

### 3.1 Approval roles

| Finding | Required approvers |
|---|---|
| Critical | No routine waiver; remediate or stop release |
| High | CISO/security delegate AND accountable application/service owner |
| Medium | Security lead AND application/service owner |
| Licence review | Legal counsel/licence compliance owner AND application owner |
| Infrastructure exception | Cloud/platform owner AND security approver |

The requester must never approve their own exception. Approvers must be authenticated through the organisation's approved identity/change-management system.

### 3.2 Required request fields

- Unique exception ID
- Requester identity and timestamp
- Independent approver identity and approval timestamp
- Repository and commit SHA
- Environment, namespace, workload, manifest, and exact policy subject
- Finding ID, severity, scanner, and evidence reference
- Business justification and impact assessment
- Compensating controls
- Remediation owner and target date
- Expiry timestamp and review date
- Decision and rationale

### 3.3 Approval targets and expiry

| Severity | Approval target | Maximum exception lifetime |
|---|---:|---:|
| Critical | Not waivable through routine pipeline exception | 0 days |
| High | Within 24 hours | 72 hours |
| Medium | Within 2 business days | 7 calendar days |
| Licence review | Before production release | 7 calendar days, unless Legal sets a shorter period |
| Low | Owner and due date recorded | 30 days for tracking; not a blocking waiver by default |

The existing exception validator enforces a maximum seven-day lifetime, rejects expired or pending entries, requires timezone-aware timestamps, prevents self-approval, and disallows waiver of privileged-container policy C03. The evaluator requires exact scope matching and fails closed on unknown or duplicate matches.

**Implementation boundary:** These scripts validate a manually maintained approved-exception registry. They do not provide authenticated request submission, identity verification, approval workflow, notifications, or a scheduled expiry service. Those require integration with an approved ticket/change-management system and protected deployment approvals.

### 3.4 Workflow

1. Scanner produces a finding and immutable report.
2. Pipeline blocks the affected release.
3. Requester opens a risk exception with required scope and evidence.
4. Independent approvers review impact, exploitability, compensating controls, and remediation plan.
5. Approved exception is recorded in the controlled registry with strict expiry.
6. CI validates the registry and exact finding scope.
7. Only the exact approved finding may be waived; other findings remain blocking.
8. On expiry, the waiver no longer applies and the gate blocks until remediation or new approval.
9. Closure records remediation evidence and final decision in the audit trail.

## 4. Structured audit trail

Every pipeline execution must record what was evaluated, by which tool/version, against which source revision, and what decision was made.

### 4.1 Required audit event fields

| Field | Purpose |
|---|---|
| `event_id` | Unique event identifier |
| `timestamp` | UTC timestamp with timezone |
| `repository` | Source repository |
| `commit_sha` | Immutable source revision |
| `workflow_run_id` | CI execution identifier |
| `environment` | Target environment |
| `gate_id` | G1–G6 |
| `tool` / `tool_version` | Scanner or policy engine identity |
| `subject` | File, component, image, workload, or resource evaluated |
| `finding_id` | Stable finding/policy identifier |
| `severity` | Critical, High, Medium, Low, Informational |
| `decision` | PASS, FAIL, REVIEW, WAIVED |
| `evidence_uri` | Artifact/report reference |
| `exception_id` | Required when decision is WAIVED |
| `approver` | Required for approved exception |
| `expires_at` | Required for approved exception |
| `remediation_owner` | Accountable person/team |
| `remediation_due` | Target remediation date |

### 4.2 Example event

```json
{
  "event_id": "evt-2026-000184",
  "timestamp": "2026-12-08T17:30:00Z",
  "repository": "org/novapay",
  "commit_sha": "0123456789abcdef0123456789abcdef01234567",
  "workflow_run_id": "48123456789",
  "environment": "staging",
  "gate_id": "G3",
  "tool": "Trivy",
  "tool_version": "pinned-ci-version",
  "subject": "ghcr.io/org/novapay@sha256:example",
  "finding_id": "CVE-example",
  "severity": "High",
  "decision": "FAIL",
  "evidence_uri": "artifact://novapay-container-security-reports/trivy-results.json",
  "remediation_owner": "payments-platform",
  "remediation_due": "2026-12-09"
}
```

This is illustrative, not a real NovaPay scan result.

### 4.3 Evidence retention and integrity

- **Target:** Retain security scan and SBOM artifacts for at least 90 days; organisational policy may require longer. **Current configuration:** CI security scan and SBOM artifacts are retained for 30 days.
- Retain policy audit evidence for at least 90 days as currently configured in CI.
- Use immutable or access-controlled storage for production audit records.
- Restrict write access to audit evidence and record access/changes.
- Preserve source commit, workflow run, scanner version, report, exception decision, and approval identity.
- Do not place credentials, tokens, cardholder data, or unnecessary personal data in audit records.

The existing OPA audit JSON Schema validates policy-evaluation evidence. The event fields above define the broader target audit model; they are not all currently emitted by the existing generator.

## 5. Regulatory and standards mapping

These are engineering alignment references, not a legal interpretation or compliance certification. Applicability depends on the organisation, system boundary, data flows, and PCI assessment scope.

### 5.1 RBI 2026 mapping

Reference: RBI (Commercial Banks – Cybersecurity, Technology: Risk, Resilience and Assurance Framework) Directions, 2026.

| RBI reference | Control theme | Relevant gates |
|---|---|---|
| Chapter III, paragraphs 11–15 | IT governance, security policy, ownership, exceptions and compliance review | All gates; exception workflow |
| Chapter V, paragraphs 79–86 | Application security lifecycle, secure coding, threat modelling, security testing and secure deployment | G1, G2 |
| Chapter V, paragraphs 93–97 | Audit logging, audit trails, monitoring and evidence | All gates; audit trail |
| Chapter V, paragraphs 98–103 | Change, patch and vulnerability management | G1, G3, G6 |
| Chapter V, paragraphs 149–155 | Periodic vulnerability assessment and penetration testing | G2; periodic testing |
| Chapter V secure configuration and cryptographic controls | Secure system configuration and information protection | G5, G6 |

The Directions apply to entities specified in their applicability provisions. This mapping does not establish that NovaPay is itself a regulated entity or satisfies all RBI obligations. Verify paragraph-level references against the official Directions and compliance counsel before formal adoption.

### 5.2 PCI DSS v4.0.1 mapping

| PCI DSS reference | Control theme | Relevant gates |
|---|---|---|
| 6.2.1–6.2.4 | Secure bespoke/custom software development, developer training, code review and protection against common software attacks | G1, G2 |
| 6.3.1 | Identify and rank vulnerabilities | G1, G2, G3 |
| 6.3.2 | Maintain inventory of bespoke/custom software and components | G3 / SBOM |
| 6.3.3 | Install applicable security patches; critical/high patches within one month of release | G3 |
| 6.4.1 | Address threats and vulnerabilities in public-facing web applications through required assessment/protection approach | G2 |
| 6.4.2 | Automated technical solution to detect and prevent web-based attacks for public-facing web applications | G2 is supporting test evidence only; ZAP does not fulfil runtime protection |
| 6.4.3 | Inventory, authorise and assure payment-page scripts | Not implemented; relevant if payment pages/scripts are in scope |
| 6.5.1–6.5.6 | Production change control, impact assessment, environment/role separation, test data restrictions, removal of test data/accounts | G5, G6 and deployment approvals |

PCI DSS applicability is determined by the cardholder data environment and the entity's payment acceptance/processing responsibilities. A CI pipeline alone cannot demonstrate compliance with all Requirement 6 controls. In particular, a ZAP scan is not a substitute for the deployed automated protection required by 6.4.2.

## 6. Implementation status and known limitations

| Capability | Status |
|---|---|
| SonarQube SAST job and quality-gate wait | Implemented; numeric profile thresholds require independent configuration verification |
| OWASP ZAP API scan and High-risk report enforcement | Baseline and authenticated DAST with High-risk report enforcement validated in GitHub Actions Run #55; Medium threshold enforcement not demonstrated |
| CycloneDX/Syft SBOM generation | Implemented |
| Trivy report gate | Implemented; current gate blocks Critical and High findings above configured CVSS threshold |
| Licence classification and prohibited identifier blocking | Implemented; Legal REVIEW findings currently non-blocking in CI |
| OPA/Rego policy modules and tests | Implemented; 3 policy modules |
| Python exception validation and scoped policy evaluation | Implemented |
| JSON Schema-validated policy audit evidence | Implemented |
| Dedicated Checkov/Terraform scan | Not implemented |
| Authenticated independent approval workflow | Not implemented |
| Scheduled exception expiry notifications | Not implemented |
| Kubernetes admission enforcement | Not implemented |
| Cosign image signing and signature verification in CI | Implemented; passed in GitHub Actions Run #45 |
| SLSA provenance generation, signing and verification in CI | Implemented; passed in GitHub Actions Run #45 |
| Full PCI DSS or RBI compliance attestation | Not provided by this project |

## 7. References

- RBI, Commercial Banks – Cybersecurity, Technology: Risk, Resilience and Assurance Framework Directions, 2026: https://www.rbi.org.in/scripts/BS_ViewMasDirections.aspx?id=13643
- PCI Security Standards Council, Document Library (PCI DSS v4.0.1): https://www.pcisecuritystandards.org/document_library/
- PCI SSC FAQ on superseded PCI DSS v4.x requirements after 31 March 2025: https://www.pcisecuritystandards.org/faqs/1593/

**Review note:** Regulatory and standards references must be revalidated by the organisation's compliance/legal function before production adoption. This is an engineering design and assessment deliverable, not legal advice, an audit opinion, or a certification.

## AI Assistance and Attribution

AI tools assisted with technical research, documentation drafting,
troubleshooting and review. The learner is responsible for the
design decisions, implementation, execution, validation and
understanding of the work presented here. All implementation
claims are subject to the evidence and limitations documented
in this repository.

## Related documents

- [Pipeline architecture](../01-pipeline-architecture/architecture.md)
- [Stage 7: Policy gate](../01-pipeline-architecture/stage-details/stage-07-policy-gate.md)
- [Control mapping](control-mapping.md)
- [Licence policy decision](licence-policy-decision.md)
- [Remediation catalogue](remediation-catalogue.md)
- [Deployment runbook](../../runbooks/deployment-runbook.md)
- [Incident playbook](../../runbooks/incident-playbook.md)
