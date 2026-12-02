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