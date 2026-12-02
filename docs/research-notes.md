# Research Notes - Day 1

## 1. RBI Master Direction – IT Governance Framework (Sections 4–7)
**Source:** [Master Direction on Information Technology Governance, Risk, Controls and Assurance Practices](https://www.rbi.org.in/scripts/BS_ViewMasDirections.aspx?id=12562#CHI)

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



## 2. PCI-DSS v4.0 Requirements
**Source:** [PCI DSS v4.0 Quick Reference Guide](https://docs-prv.pcisecuritystandards.org/PCI%20DSS/Supporting%20Document/PCI-DSS-v4_x-QRG.pdf)

- **Req 6.2 (Bespoke Software Security):** Code must be developed securely.
  - *Pipeline Implementation:* SAST Gate (SonarQube) to enforce secure coding standards.
- **Req 6.3 (Security Vulnerabilities):** Vulnerabilities must be identified and patched.
  - *Pipeline Implementation:* Dependency & Container Scanning (Trivy) to block critical CVEs.
- **Req 6.4 (Public-Facing Web App Protection):** Web apps must be protected from attacks.
  - *Pipeline Implementation:* DAST Gate (OWASP ZAP) to test for runtime vulnerabilities.
- **Req 6.5 (Change Management Processes):** Changes must be managed securely.
  - *Pipeline Implementation:* Dual Approval Gates and strict branch protection rules.

- **Req 10.2 (Audit Log Recording):** Logs must support forensic analysis.
  - *Pipeline Implementation:* Immutable audit logs for all pipeline stages and deployments.
- **Req 11.3 (Regular Testing):** Vulnerabilities must be regularly identified.
  - *Pipeline Implementation:* Automated SAST/DAST runs on every commit (Continuous Testing).


## 3. DORA Metrics (Elite Performance)
**Source:** [2024 DORA Accelerate State of DevOps Report](https://dora.dev/research/2024/dora-report/2024-dora-accelerate-state-of-devops-report.pdf)

The DORA report identifies four key metrics that predict high performance. For NovaPay, we target **Elite** performance levels:

| Metric | Elite Target | Definition |
| :--- | :--- | :--- |
| **Deployment Frequency** | On Demand | Multiple deployments per day |
| **Change Lead Time** | Less than 1 day | Time from commit to successful production deployment |
| **Change Failure Rate** | Less than 5% | Percentage of deployments causing failures in production |
| **Failed Deployment Recovery Time** | Less than 1 hour | Time to restore service after a failure (MTTR) |

*Note: The report highlights that Elite performers are 127x faster in lead time and have an 182x lower change failure rate compared to Low performers.*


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
*   **SonarQube:**
    *   *Pros:* Comprehensive code quality + security. Great for technical debt management and long-term trends.
    *   *Cons:* Heavier, slower, requires more infrastructure.
    *   *Verdict:* Use for quarterly audits or deep-dive quality checks.
*   **Semgrep:**
    *   *Pros:* Extremely fast, lightweight, pattern-based scanning. Easy to integrate into CI pipelines.
    *   *Cons:* Less comprehensive than SonarQube for general code quality.
    *   *Verdict:* **Chosen for NovaPay's CI pipeline** because speed is critical for developer feedback loops.

### 4. Container Scanning: Trivy vs. Grype
*   **Trivy:**
    *   *Pros:* All-in-one scanner (files, configs, images, Kubernetes). Very popular, extensive vulnerability database.
    *   *Cons:* Can be resource-intensive on very large images.
    *   *Verdict:* **Chosen for NovaPay** due to its broad coverage and ease of integration with Kubernetes.
*   **Grype:**
    *   *Pros:* Focused specifically on vulnerability matching and SBOM generation. Very fast.
    *   *Cons:* Less focused on configuration scanning.
    *   *Verdict:* Good alternative, but Trivy provides a more complete "security gate" for the pipeline.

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
