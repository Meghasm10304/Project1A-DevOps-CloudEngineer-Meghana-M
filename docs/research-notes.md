# NovaPay Research Notes – Days 1–2

**Project:** Zero-Downtime CI/CD Pipeline with Compliance Gates for Banking Applications
**Last reviewed:** 7 December 2026

> **Evidence convention:** Regulatory requirements, design proposals, implemented controls and tested outcomes are different things. This document identifies them separately. NovaPay is a fictional assessment scenario; this project is not a regulatory certification or production deployment.

---

## 1. NovaPay Scenario: Baseline, Objectives and Assumptions

### 1.1 Scenario baseline

The institutional scenario describes the following starting position:

| Area | Scenario baseline |
|---|---|
| Deployment method | Manual production deployments over SSH |
| Mean time to recovery (MTTR) | 4.5 hours |
| Deployment frequency | Fortnightly |
| Compliance scanning | No automated compliance scanning |
| Audit findings | 17 outstanding RBI-related non-conformances |

These are assessment-scenario figures. They are not measurements collected from a real bank or from this local project.

### 1.2 Scenario objectives

| Objective | Scenario target | Measurement needed |
|---|---|---|
| Commit-to-production lead time | Less than 2 hours | Timestamp from source commit to successful production deployment |
| Availability | 99.999% | Measured service availability over an agreed reporting period |
| Deployment safety | Controlled releases and rollback capability | Deployment and rollback records, failure rate and recovery measurements |
| Compliance evidence | Traceable evidence for required controls | Versioned policy results, scan reports, approvals and audit records |

The five-nines availability objective is a scenario target, not an achieved result. This repository's local Minikube demonstration does not establish production availability.

### 1.3 Working assumptions

- NovaPay is treated as a fictional banking/payment application for the assessment.
- Testing uses synthetic payment records only.
- No real customer financial data, production credentials or private keys are required.
- Production topology, traffic volume, recovery objectives and regulatory applicability have not been independently established.
- Thresholds in design documents remain proposed until validated against representative workload and operational evidence.

---

## 2. RBI IT Governance Directions – Sections 4–7

**Primary source:** [RBI – Master Direction on Information Technology Governance, Risk, Controls and Assurance Practices, 2023](https://www.rbi.org.in/Scripts/BS_ViewMasDirections.aspx?id=12562)

The Directions were issued on 7 November 2023 and came into effect on 1 April 2024. The RBI document identifies the regulated entities to which the Directions apply. Applicability to an actual organisation must be assessed against the current RBI framework and the organisation's regulated-entity category.

### Section 4 – IT Governance Framework

The IT governance framework covers five focus areas:

- Strategic alignment between IT and business objectives.
- IT risk management.
- IT resource management.
- IT performance management.
- Business continuity and disaster recovery.

**NovaPay engineering relevance:** The delivery pipeline should support controlled changes, security checks, operational visibility, recovery procedures and accountable ownership. A pipeline alone does not establish the governance framework required of a regulated entity.

### Section 5 – Role of the Board of Directors

The Board has responsibility for oversight and approval of relevant IT and information-security strategies and policies. The Directions provide for periodic review, including at least annual review of the relevant strategies and policies.

**NovaPay engineering relevance:** Release governance should make changes, risks, exceptions and operational evidence reviewable by authorised governance functions. This project does not implement a bank Board approval process.

### Section 6 – IT Strategy Committee of the Board

The Directions establish a Board-level IT Strategy Committee and specify its composition, expertise, oversight responsibilities and meeting requirements, including quarterly meetings.

Its responsibilities include guiding IT strategy, reviewing alignment with business objectives, overseeing IT governance and security risks, and reviewing the adequacy of business continuity and disaster recovery arrangements.

**NovaPay engineering relevance:** Architecture decisions, security risks, capacity, resilience and recovery evidence should be documented and reviewable. This project does not create or simulate a statutory Board committee.

### Section 7 – Senior Management and IT Steering Committee

Senior Management is responsible for implementing the Board-approved IT strategy and maintaining appropriate IT management and risk processes. The Directions also provide for an IT Steering Committee with senior-management, IT and business representation, meeting at least quarterly.

**NovaPay engineering relevance:** Delivery responsibilities, change ownership, escalation paths and operational reporting should be clear. The repository's workflow and policy documentation are engineering artefacts, not proof of an organisation's governance compliance.

### Important applicability limitation

The project uses the 2023 Directions because they are part of the Day 1 assessment research scope. As of 6 December 2026, RBI has also issued separate 2026 Cybersecurity, Technology: Risk, Resilience and Assurance Framework Directions for Commercial Banks and Payments Banks, dated 31 July 2026 and effective immediately. The Commercial Banks Directions expressly exclude Small Finance Banks, Payments Banks and Local Area Banks; Payments Banks have a separate instrument. NovaPay is fictional and its regulated-entity category is not specified, so this project must not assume that one 2026 instrument applies. Treat the 2023 Sections 4–7 material above as the assessment's historical study reference, and validate the applicable current RBI directions against the intended entity category before making a regulatory-compliance claim.

- [RBI 2026 Commercial Banks Directions](https://rbi.org.in/Scripts/BS_ViewMasDirections.aspx?id=13643)
- [RBI 2026 Payments Banks Directions](https://www.rbi.org.in/Scripts/NotificationUser.aspx?Id=13625)

### Day 1 source verification record — 7 December 2026

The primary source links below were checked against the publishers' current pages during the Day 1 close-out review:

- RBI: the official Master Directions pages list separate 2026 cybersecurity, technology-risk, resilience and assurance directions for Commercial Banks and Payments Banks. The correct instrument depends on the entity category; NovaPay's fictional scenario does not specify one, so no single 2026 direction is selected as legally applicable. The 2023 IT Governance Directions remain included as the assessment's historical study reference.
- PCI SSC: the official Document Library lists PCI DSS v4.0.1. PCI DSS scope still depends on whether an entity stores, processes or transmits account data, or can affect the cardholder data environment; this synthetic-data project does not establish scope.
- DORA: the current DORA metrics guide defines five software delivery performance metrics, including deployment rework rate, and distinguishes failed deployment recovery time from generic incident MTTR.

**Day 1 close-out:** Research coverage, scenario assumptions, regulatory applicability caveats and supporting learning references are recorded. Source review is complete for this fictional assessment. A real organisation's legal applicability assessment remains out of scope until its regulated-entity category and payment-card data scope are known.

---

## 3. PCI DSS v4.0.1 – Selected Requirements

**Primary source:** [PCI Security Standards Council – Document Library](https://www.pcisecuritystandards.org/document_library/?class=pcidss&doc=pci_dss)

PCI DSS v4.0.1 is listed in the PCI SSC document library. PCI DSS applicability depends on the organisation's payment-card data environment and its role in storing, processing or transmitting account data, or its ability to affect the security of that environment.

This fictional NovaPay assessment uses synthetic payment data. It does not establish that the project is in PCI DSS scope or that it is compliant.

| Requirement | Control intent (summary) | NovaPay project evidence and status | Limitation |
|---|---|---|---|
| 6.2 | Secure software development practices, including secure coding and code review | SonarQube analysis is integrated into CI | SonarQube analysis alone does not demonstrate every 6.2 control |
| 6.3 | Identify, assess and manage security vulnerabilities in software components | Trivy scanning, Syft SBOM generation and a separate Trivy report gate are implemented in CI. The gate blocks HIGH and CRITICAL findings. | LOW, MEDIUM and UNKNOWN findings are report-only. Licence-policy enforcement and a vulnerability exception approval process are not implemented. These controls do not establish PCI DSS compliance. |
| 6.4 | Protect public-facing web applications against attacks | Security testing is included in the proposed architecture | Requirement 6.4.2 addresses automated technical solutions to detect and prevent web-based attacks; 6.4.3 addresses payment-page script authorisation and tamper/change detection. An unauthenticated, OpenAPI-driven OWASP ZAP API baseline scan is implemented in CI. It does not demonstrate all applicable 6.4 controls, and no 6.4 control is claimed as satisfied |
| 6.5 | Manage changes securely through documented change-control practices | CI workflow and change-related documentation exist | Independent dual approval and enforced branch-protection evidence have not been demonstrated |
| 10.2 | Record and retain relevant audit-log events | OPA audit-evidence JSON and schema validation exist | Generated JSON evidence is not, by itself, proof of complete, protected or immutable audit logging |
| 11.3 | Perform vulnerability scanning and penetration testing according to the applicable requirements | Trivy scanning is integrated into CI | Applicable sub-requirements include 11.3.1 and 11.3.2. The CI ZAP API baseline scan provides limited dynamic-testing evidence, but does not demonstrate the full vulnerability-scanning and penetration-testing programme |

### Interpretation

- SonarQube is used for code analysis; it is not a complete PCI DSS secure-development programme.
- Trivy scanning and severity-based report enforcement are implemented. HIGH and CRITICAL findings block the CI security gate; LOW, MEDIUM and UNKNOWN findings are report-only. This does not implement licence enforcement or a complete vulnerability-management programme.
- OWASP ZAP API baseline scanning is implemented in CI, but it is not a substitute for authenticated testing, a complete penetration-testing programme or all applicable PCI DSS controls.
- OPA-generated audit evidence supports policy traceability, but must not be described as immutable or comprehensive PCI audit logging.
- A successful CI run is not evidence of PCI DSS compliance or certification.

---

## 4. DORA Software Delivery Performance Metrics

**Primary sources:**
- [DORA – Software Delivery Performance Metrics](https://dora.dev/guides/dora-metrics/)
- [DORA – History of Software Delivery Metrics](https://dora.dev/insights/dora-metrics-history/)
- [2024 Accelerate State of DevOps Report](https://dora.dev/research/2024/dora-report/2024-dora-accelerate-state-of-devops-report.pdf)

DORA's current software delivery performance model defines five metrics, grouped into throughput and instability. The 2024 Accelerate State of DevOps Report's elite-performance comparison uses four metrics; the current five-metric model also includes deployment rework rate.

| Metric | Meaning | Measurement approach |
|---|---|---|
| Change lead time | Time from a code commit to successful production deployment | Production deployment timestamp minus source commit timestamp |
| Deployment frequency | How often changes are deployed to production | Count successful production deployments over a defined period |
| Failed deployment recovery time | Time to restore service after a production change causes impairment and requires remediation | Time from the change-related impairment to service restoration |
| Change fail rate | Percentage of production changes that cause failure and require remediation | Failed changes requiring intervention divided by total production changes |
| Deployment rework rate | Percentage of deployments that are unplanned work to address a user-facing bug | Unplanned bug-fix deployments divided by total deployments over the measurement period |

### 2024 elite performance cluster

The 2024 report's elite cluster reported:

| Metric | Elite cluster result |
|---|---|
| Change lead time | Less than one day |
| Deployment frequency | On demand (multiple deployments per day) |
| Change fail rate | 5% |
| Failed deployment recovery time | Less than one hour |

The report also compared elite performers with low performers: 127 times faster lead time, 182 times more deployments per year, 8 times lower change failure rate and 2,293 times faster failed deployment recovery.

These are external research findings, not NovaPay measurements or guaranteed targets.

### NovaPay measurement status

- The scenario's 4.5-hour MTTR is a fictional baseline. It must not automatically be treated as DORA failed deployment recovery time, which specifically concerns recovery after a change to production causes service impairment.
- The project has not collected a representative production deployment history.
- The local Minikube Blue-Green demonstration proves a specific manual service-switch and payment-continuity test, not DORA performance.
- NovaPay's less-than-two-hour commit-to-production objective is a scenario target, distinct from DORA's elite cluster threshold.
- DORA metrics should be measured over a defined period using consistent event definitions before performance claims are made.

---

## 5. Day 2 – Pipeline Architecture Research

### 5.1 GitHub Actions: reusable workflows, composite actions and matrices

- **Reusable workflows:** Allow a workflow to call another workflow, supporting standardised jobs across repositories or services.
- **Composite actions:** Package multiple steps into a reusable action invoked from a workflow step.
- **Matrix strategies:** Run a job across a defined set of combinations, such as operating systems or runtime versions.

These are GitHub Actions capabilities considered during architecture research. Their availability does not mean every pattern is implemented in the NovaPay workflow.

**NovaPay status:** The repository has a GitHub Actions CI workflow. The architecture should be judged against the actual workflow file, not the full set of possible GitHub Actions features.

### 5.2 Argo CD sync strategies

Argo CD is a GitOps continuous-delivery tool for Kubernetes.

- **Automatic sync:** Reconciles the cluster with the desired state declared in Git.
- **Manual sync:** Requires an operator to initiate synchronisation.
- **Prune:** Removes resources that are no longer declared in the desired state, when enabled.
- **Self-heal:** Reconciles drift caused by changes made outside the Git-managed desired state.

**NovaPay status:** Argo CD is a researched design option. It is not deployed in the local Minikube demonstration.

### 5.3 SAST comparison: SonarQube and Semgrep

| Tool | Strengths | Considerations |
|---|---|---|
| SonarQube Community Build | Code-quality analysis, security analysis and configurable quality gates | Requires a SonarQube service and appropriate project configuration; Community Build has edition-specific limitations, including no native pull-request analysis/decoration |
| Semgrep | Rule-based static analysis with custom and community rules | Rule coverage and results depend on the selected rulesets and configuration |

**NovaPay decision:** SonarQube Community Build is the implemented analysis platform. The GitHub Actions job invokes the Maven scanner and waits for the configured quality gate on branches permitted by the workflow condition. Semgrep was considered as an alternative; it is not the selected or implemented NovaPay SAST tool.

The SonarQube project has reported a passed quality gate. This result is evidence of that analysis run, not proof that every security requirement has been met.

### 5.4 Container and software composition scanning: Trivy, Grype and Syft

| Tool | Purpose | NovaPay relevance |
|---|---|---|
| Trivy | Scans container images, filesystems, repositories and configuration for vulnerabilities and misconfigurations | Used in CI; a separate report gate blocks HIGH and CRITICAL findings. LOW, MEDIUM and UNKNOWN findings are report-only |
| Grype | Scans container images and filesystems for known vulnerabilities | Researched alternative; not the selected scanner |
| Syft | Generates software bills of materials (SBOMs) | Used separately to generate SPDX SBOM evidence |

A scanner's presence in CI does not automatically make it a blocking security gate. In the current NovaPay workflow, the Trivy action is configured with `exit-code: '0'` to allow report generation and evidence upload. A separate Python report gate evaluates the JSON output and blocks HIGH and CRITICAL findings. The ZAP API baseline scan uses a separate report gate that blocks High-risk findings (`riskcode=3`). These are CI security gates, not automated production deployment or admission-control gates.

### 5.5 Open Policy Agent and Rego

- **Open Policy Agent (OPA):** A general-purpose policy engine for evaluating structured input against policy rules.
- **Rego:** The declarative policy language used to express OPA policies.
- **Policy as Code:** Stores policy rules and evaluation logic in version control so they can be reviewed and tested.

**NovaPay status:** Rego policies and Python-based policy evaluation, tests, exception validation and audit-evidence generation exist in the repository. OPA is invoked in CI to evaluate the selected Kubernetes Deployment manifests. This is not the same as deploying OPA Gatekeeper or Kyverno as Kubernetes admission controllers.

The workflow's actual job dependencies and enforcement behaviour must be used to determine whether a policy is advisory or a blocking deployment gate.

### 5.6 Pipeline execution and failure handling

The architecture considers parallel execution for independent checks to reduce feedback time. Security, quality and policy failures should have explicit outcomes, including:

- A clear failed job and diagnostic output.
- A documented remediation path.
- A controlled exception process where permitted.
- No promotion or deployment when a mandatory blocking gate fails.

A design diagram showing automatic rollback or production deployment is not evidence that those actions are implemented. The actual workflow and deployment configuration determine the implemented behaviour.

---

## 6. Learning Resources – Four Institutional Deliverables

The following resources support the research and implementation work. Official documentation is prioritised for tool behaviour and technical details. A resource list is not, by itself, proof that every resource was completed.

### D1 – Pipeline Architecture and CI/CD (Days 2–3)

1. [TechWorld with Nana – CI/CD Explained in 5 Minutes](https://www.youtube.com/watch?v=ddDJxFnv-qs) – introductory walkthrough of the CI/CD delivery lifecycle.

2. [GitHub Actions documentation](https://docs.github.com/en/actions) – workflows, jobs, reusable workflows and automation.
3. [SonarQube documentation](https://docs.sonarsource.com/sonarqube-server/) – code analysis and quality gates.
4. [Trivy documentation](https://trivy.dev/latest/) – vulnerability and configuration scanning.
5. [Open Policy Agent documentation](https://www.openpolicyagent.org/docs/latest/) – policy evaluation and Rego.

**Learning activity completed:** Watched the TechWorld with Nana CI/CD video. This is recorded as a completed learning activity; the remaining references are supporting resources.

### D2 – Deployment Strategies (Day 4)

1. [Kubernetes documentation](https://kubernetes.io/docs/home/) – Deployments, Services, probes and workload management.
2. [Istio documentation](https://istio.io/latest/docs/) – traffic management and service-mesh routing.
3. [Argo Rollouts documentation](https://argo-rollouts.readthedocs.io/en/stable/) – progressive delivery, Blue-Green and Canary deployment concepts.
4. [Kubernetes Deployments](https://kubernetes.io/docs/concepts/workloads/controllers/deployment/) – rollout and rollback behaviour.

### D3 – Compliance Gates (Day 5)

1. [PCI Security Standards Council – Document Library](https://www.pcisecuritystandards.org/document_library/) – PCI DSS standards and supporting material.
2. [Open Policy Agent documentation](https://www.openpolicyagent.org/docs/latest/) – policy authoring and evaluation.
3. [OWASP ZAP documentation](https://www.zaproxy.org/docs/) – web application security testing and scan modes.
4. [Trivy documentation](https://trivy.dev/latest/) – vulnerability and misconfiguration scanning.

### D4 – Database Migration Strategy (Day 6)

1. [PostgreSQL documentation](https://www.postgresql.org/docs/current/) – SQL, transactions, locking and database operations.
2. [pgroll project documentation](https://github.com/xataio/pgroll) – PostgreSQL schema migration approach.
3. [gh-ost project documentation](https://github.com/github/gh-ost) – online schema migration for MySQL.
4. [PostgreSQL transaction isolation](https://www.postgresql.org/docs/current/transaction-iso.html) – transaction isolation behaviour.

**Tool-selection note:** gh-ost is a MySQL online schema migration tool. It is included for comparison because it appears in the assessment scope; it is not a PostgreSQL migration tool and is not used for NovaPay's PostgreSQL migrations. pgroll is a PostgreSQL-focused candidate and is researched, not installed as part of the current implementation.

---

## 7. Research-to-Implementation Summary

| Area | Research/design status | Current project status |
|---|---|---|
| RBI IT governance Sections 4–7 | Researched and mapped to engineering concerns | No regulatory compliance claim |
| PCI DSS selected requirements | Researched and mapped to available evidence | Partial engineering controls; no PCI DSS compliance claim |
| DORA metrics | Five metrics and 2024 benchmark context documented | No representative production DORA measurements |
| GitHub Actions | Architecture patterns researched | CI workflow implemented; verify each job in workflow |
| SonarQube | Compared with Semgrep | SonarQube integrated |
| Trivy and Syft | Compared with Grype and SBOM concepts | Trivy and Syft integrated; separate report gate blocks HIGH and CRITICAL Trivy findings. Licence enforcement is not implemented |
| OPA/Rego | Policy-as-Code design researched | Policies, tests and evidence generation implemented |
| Argo CD | GitOps sync strategies researched | Not deployed |
| Istio and Canary | Progressive delivery researched | Not implemented |
| PostgreSQL expand-contract | Migration strategy researched and documented | Flyway V3 expand migration and compatibility tests implemented |
| pgroll and gh-ost | Tool-selection comparison | Neither is used by the current NovaPay migration implementation |

## AI Assistance and Attribution

AI tools assisted with technical research, documentation drafting,
troubleshooting and review. The learner is responsible for the
design decisions, implementation, execution, validation and
understanding of the work presented here. All implementation
claims are subject to the evidence and limitations documented
in this repository.
