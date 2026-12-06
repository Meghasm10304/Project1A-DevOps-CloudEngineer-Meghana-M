# Research Notes - Day 1

## 1. RBI Master Direction – IT Governance Framework (Sections 4–7)
**Assessment reference:** [RBI Master Direction on Information Technology Governance, Risk, Controls and Assurance Practices](https://www.rbi.org.in/scripts/BS_ViewMasDirections.aspx?id=12562#CHI) — the 2023 framework sections requested by the assessment are summarised below.

**Current-regulation caveat (checked 6 December 2026):** RBI has since issued separate 2026 Cybersecurity, Technology: Risk, Resilience and Assurance Framework Directions for Commercial Banks and Payments Banks, dated 31 July 2026 and effective immediately. The Commercial Banks Directions expressly exclude Small Finance Banks, Payments Banks and Local Area Banks; Payments Banks have a separate instrument. NovaPay is fictional and its regulated-entity category is not specified, so this project must not assume that one 2026 instrument applies. Treat the 2023 Sections 4–7 material below as the assessment's historical study reference, and validate the applicable current RBI directions against the intended entity category before making a regulatory-compliance claim.

- [RBI 2026 Commercial Banks Directions](https://rbi.org.in/scripts/BS_ViewMasDirections.aspx?id=13643)
- [RBI 2026 Payments Banks Directions](https://www.rbi.org.in/Scripts/NotificationUser.aspx?Id=13625)

### Section 4: IT Governance Framework

The organisation must establish an IT Governance Framework covering five key areas:

- **Strategic Alignment:** Align IT strategy with business objectives.
- **Risk Management:** Identify, assess and manage IT-related risks.
- **Resource Management:** Ensure effective utilisation of IT resources.
- **Performance Management:** Monitor IT performance and achievement of objectives.
- **Business Continuity and Disaster Recovery:** Ensure critical business operations can continue or recover during disruptions.

The framework must define governance structures, responsibilities, oversight and accountability of the Board and Senior Management.

### Section 5: Role of the Board

The Board is responsible for approving strategies and policies relating to IT, information assets, Business Continuity Planning (BCP), information security, cyber security, incident response and recovery, and crisis management.

These strategies and policies must be reviewed at least annually.

### Section 6: IT Strategy Committee of the Board (ITSC)

The organisation must establish a Board-level IT Strategy Committee consisting of at least three directors. It must have an independent chair with substantial IT expertise and technically competent members. The committee must meet quarterly.

Its responsibilities include:

- Guiding IT strategic planning and ensuring alignment with business strategy.
- Overseeing IT governance, information security and accountability.
- Ensuring adequate resources for IT and security.
- Assessing and managing IT and cyber security risks.
- Reviewing IT and information security budgets.
- Reviewing the effectiveness of BCP and DR arrangements annually.

### Section 7: Senior Management and IT Steering Committee

**Senior Management** is responsible for implementing the Board-approved IT strategy, ensuring effective IT infrastructure, establishing IT risk-management processes, promoting risk awareness and cyber hygiene, and maintaining a strong cyber security posture.

The organisation must also establish an **IT Steering Committee** with representation from Senior Management, IT and business functions. It must meet quarterly.

Its responsibilities include:

- Strategic IT planning and performance monitoring.
- Aligning IT activities with business requirements.
- Overseeing BCP and DR arrangements.
- Ensuring a robust and compliant IT architecture.
- Reporting updates to the ITSC and CEO.

### Relevance to NovaPay

These requirements establish the governance and accountability expected around technology operations. NovaPay's CI/CD pipeline should therefore support controlled software changes, security oversight, clear responsibilities, performance monitoring and business continuity.



## 2. PCI DSS v4.0.1 Requirements
**Source:** [PCI Security Standards Council — Document Library](https://www.pcisecuritystandards.org/document_library/) (PCI DSS v4.0.1; the linked v4.x Quick Reference Guide is a supporting summary, not a substitute for the standard).

- **Req 6.2 (Bespoke Software Security):** Code must be developed securely.
  - *Pipeline Implementation:* SAST Gate (SonarQube) to enforce secure coding standards.
- **Req 6.3 (Security Vulnerabilities):** Vulnerabilities must be identified and patched.
  - *Pipeline Implementation:* Dependency & Container Scanning (Trivy) to block critical CVEs.
- **Req 6.4 (Public-Facing Web Applications):** Requirement 6.4.2 calls for an automated technical solution to detect and prevent web-based attacks; 6.4.3 addresses management and authorisation of payment-page scripts, including detection of unauthorised changes and tampering.
  - *Pipeline Implementation:* OWASP ZAP DAST is a proposed assessment tool, not a substitute for the automated production protection and payment-page script controls required by the applicable scope.
- **Req 6.5 (Change Management Processes):** Changes must be managed securely.
  - *Pipeline Implementation:* Dual Approval Gates and strict branch protection rules.

- **Req 10.2 (Audit Log Recording):** Logs must support forensic analysis.
  - *Pipeline Implementation:* Immutable audit logs for all pipeline stages and deployments.
- **Req 11.3 (Regular Testing):** Internal and external vulnerability scans, and penetration testing, are required at the frequencies and after significant changes specified by the applicable sub-requirements (including 11.3.1 and 11.3.2).
  - *Pipeline Implementation:* Scheduled and change-triggered security testing can support this control. The current NovaPay workflow does not implement ZAP DAST or the complete PCI vulnerability-scanning and penetration-testing programme; no claim is made that all PCI testing obligations are met.


## 3. DORA Delivery Performance Metrics
**Source:** [2024 DORA Accelerate State of DevOps Report](https://dora.dev/research/2024/dora-report/2024-dora-accelerate-state-of-devops-report.pdf)

The 2024 report's elite-performance comparison uses four delivery metrics: deployment frequency, change lead time, change failure rate and failed deployment recovery time. DORA's current software-delivery performance model uses five metrics; it adds deployment rework rate. Keep the report's four-metric comparison distinct from the current five-metric model.

| Metric | What it measures |
|---|---|
| Deployment frequency | How often an organisation successfully releases to production |
| Change lead time | Time from a code change being committed to that change running in production |
| Change failure rate | Proportion of deployments that cause a failure requiring immediate intervention |
| Failed deployment recovery time | Time required to restore service after a deployment failure |
| Deployment rework rate (current model) | Proportion of deployments that are unplanned rework caused by a production incident |

These are delivery-performance measures, not proof of NovaPay performance. Any numeric target in the project is a proposed objective until measured from reliable deployment and incident data.


## Day 2: Pipeline Architecture Design

### 1. GitHub Actions Architecture
*   **Reusable Workflows:** Allows defining a workflow in one repository and calling it from others. Essential for NovaPay's 10+ microservices to share the same CI/CD stages (e.g., Build, SAST) while maintaining service-specific configurations. Reduces maintenance burden.
*   **Composite Actions:** Allows combining multiple steps into a single custom action. Useful for complex setup tasks like installing dependencies or configuring tools.
*   **Matrix Strategies:** Allows running jobs across multiple OS/version combinations (e.g., testing against Node 14, 16, 18 or JDK 8, 11, 17) in parallel to ensure compatibility.

### 2. ArgoCD Sync Strategies
*   **Automatic Sync:** ArgoCD continuously monitors the cluster and automatically syncs the live state to match the Git-declared state. Best for velocity but requires strict GitOps practices.
*   **Manual Sync:** Requires a human to approve each sync. Best for Production environments to enforce segregation of duties.
*   **Prune:** Determines if resources defined in the cluster but *not* in Git should be deleted. Usually enabled in Dev/Staging but disabled in Production to prevent accidental deletion.
*   **Self-Heal:** If someone manually changes a resource in the cluster (drift), ArgoCD automatically reverts it to the Git state.

### 3. SAST Comparison: SonarQube vs. Semgrep
*   **SonarQube Community Build:**
    *   *Pros:* Combines code-quality metrics, security analysis and configurable quality gates; supports the project's maintainability and technical-debt objectives.
    *   *Cons:* Requires a running analysis server and a self-hosted runner in this implementation; Community Build has edition-specific limitations, including no native pull-request analysis/decoration.
    *   *Verdict:* **Selected and implemented for NovaPay's CI pipeline.** The GitHub Actions job invokes the Maven scanner and waits for the configured quality gate on the branches allowed by its workflow condition.
*   **Semgrep Community Edition:**
    *   *Pros:* Fast, lightweight, pattern-based scanning with support for custom rules.
    *   *Cons:* It is not the quality/debt platform selected for this implementation and would require separate configuration to provide the project's broader maintainability reporting.
    *   *Verdict:* A viable supplementary or alternative scanner, but not the currently selected NovaPay SAST tool.

### 4. Container Scanning: Trivy vs. Grype
*   **Trivy:**
    *   *Pros:* All-in-one scanner (files, configs, images, Kubernetes). Very popular, extensive vulnerability database.
    *   *Cons:* Can be resource-intensive on very large images.
    *   *Verdict:* **Chosen for NovaPay** due to its broad coverage and ease of integration with Kubernetes.
*   **Grype:**
    *   *Pros:* Focused vulnerability matching against software inventories.
    *   *Cons:* It is a vulnerability scanner, not the SBOM generator in this design.
    *   *Verdict:* A viable alternative scanner. Syft is used separately to generate the SPDX SBOM.

### 5. OPA (Open Policy Agent) & Rego
*   **What is OPA?** A general-purpose policy engine that unifies policy enforcement across the stack.
*   **What is Rego?** The declarative language used to write policies for OPA.
*   **Why use it?** It allows "Policy as Code." We can write rules like `deny if container runs as root` or `deny if image is not signed`.
*   **Integration:** Used in Kubernetes via **Kyverno** or **OPA Gatekeeper** to reject non-compliant deployments before they go live.

### 6. Pipeline Architecture Summary
*   **Parallel Execution:** Stage 3 (SAST) and Stage 4 (Container Scan) run in parallel to reduce total pipeline time.
*   **Failure Paths:**
    *   *Security Failures:* Pipeline stops immediately; Developer notified.
    *   *Compliance Failures:* Deployment rejected; CISO alerted.
    *   *Deployment Failures:* Auto-rollback triggered; SRE On-Call alerted.


## Learning Resources and Completed Learning Activity

### D1 — Pipeline Architecture and CI/CD
1. [GitHub Actions documentation](https://docs.github.com/en/actions)
2. [SonarQube documentation](https://docs.sonarsource.com/sonarqube/)
3. [Trivy documentation](https://trivy.dev/latest/)
4. [Open Policy Agent documentation](https://www.openpolicyagent.org/docs/latest/)

**Completed learning activity:** Watched [TechWorld with Nana — CI/CD Explained in 5 Minutes](https://www.youtube.com/watch?v=ddDJxFnv-qs).

### D2 — Deployment Strategies
1. [Kubernetes Deployments](https://kubernetes.io/docs/concepts/workloads/controllers/deployment/)
2. [Istio traffic management](https://istio.io/latest/docs/concepts/traffic-management/)
3. [Argo Rollouts documentation](https://argo-rollouts.readthedocs.io/en/stable/)

### D3 — Compliance Gates
1. [PCI Security Standards Council — Document Library](https://www.pcisecuritystandards.org/document_library/)
2. [OWASP ZAP documentation](https://www.zaproxy.org/docs/)
3. [Open Policy Agent documentation](https://www.openpolicyagent.org/docs/latest/)
4. [Trivy documentation](https://trivy.dev/latest/)

### D4 — Database Migration Strategy
1. [PostgreSQL documentation](https://www.postgresql.org/docs/current/)
2. [pgroll project documentation](https://github.com/xataio/pgroll)
3. [gh-ost project documentation](https://github.com/github/gh-ost) — MySQL-specific; included for comparison, not as a PostgreSQL tool.
4. [PostgreSQL transaction isolation](https://www.postgresql.org/docs/current/transaction-iso.html)
