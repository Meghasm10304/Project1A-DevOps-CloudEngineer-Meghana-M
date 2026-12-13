# NovaPay Observability Strategy

**Project:** NovaPay Payments API
**Assessment phase:** Day 10 — Observability Strategy
**Status:** Strategy and dashboard design
**Environment assessed:** Local Windows development environment and two separate AWS EC2 instances: a dedicated SonarQube server/runner and a NovaPay deployment server running single-node K3s, Istio and monitoring.

---

## 1. Purpose and scope

This document defines the observability approach for the NovaPay CI/CD pipeline and its deployed payment API.

The strategy covers:

- Application and service health.
- Build, test and security pipeline performance.
- Deployment and release reliability.
- Blue/Green and canary traffic behaviour.
- Incident alerting and escalation.
- DORA delivery-performance measurement.
- Management reporting and audit evidence.

The project uses three distinct environments:

1. **Local Windows development machine:** source control, Git Bash, Java, Maven, Docker Desktop, local testing and the separate Minikube demonstration cluster.
2. **AWS SonarQube EC2:** dedicated SonarQube server and self-hosted GitHub Actions runner used for CI SonarQube analysis and quality-gate evaluation.
3. **AWS NovaPay deployment EC2:** separate single-node K3s environment hosting NovaPay Blue/Green workloads, Istio, PostgreSQL, Redis, Prometheus, Alertmanager, kube-state-metrics and the rollback controller.

The Kubernetes runtime and monitoring stack on the deployment EC2 are a single-node demonstration environment, not a highly available production platform. This limitation applies to that deployment environment; it does not mean the SonarQube EC2 and local machine are part of the same server.

Dashboard designs must not imply production availability, regulatory certification or complete telemetry coverage. Metrics from each environment must be identified by their actual source and collection method.

## 2. Current observability baseline

### 2.1 Available telemetry

| Source | Available information | Current status |
|---|---|---|
| Istio telemetry | Request counters, response codes and request-duration histograms | Scraped by Prometheus |
| kube-state-metrics | Kubernetes deployment and pod state | Scraped by Prometheus |
| Prometheus | Scrape target health and stored time series | Deployed |
| Alertmanager | Alert intake, grouping and routing configuration | Deployed |
| Rollback controller | Health endpoint and rollback decision logs | Deployed |
| GitHub Actions | Workflow runs, job results, timestamps and artifacts | Available in GitHub |
| SonarQube | Analysis and quality-gate results | Integrated into CI |
| GHCR | Published image tags and immutable digests | Used by CI |

### 2.2 Known instrumentation gaps

The AWS NovaPay Green deployment has application-level Micrometer payment instrumentation exposed to Prometheus. Day 10 evidence records that payment-attempt, pending-payment and payment-creation-duration metrics were verified in AWS Prometheus after a synthetic authenticated payment.

The application code also defines counters for payment creation errors, completed payments and failed payments. Do not assume every defined metric has been independently verified as a live AWS Prometheus series: distinguish code-level instrumentation from the specific series demonstrated in retained evidence. The Day 10 verification was performed on Green; do not imply equivalent application-metric verification on Blue.

Other outstanding gaps:
- HikariCP metrics have not been confirmed in the live Prometheus data.
- GitHub Actions metrics are available in GitHub but are not ingested into Prometheus.
- No Node Exporter metrics are currently part of the validated monitoring baseline.
- Deployment and incident event records are not yet sufficient for complete DORA reporting.

The AWS Prometheus configuration includes a Kubernetes pod-discovery scrape job in the `novapay-demo` namespace. It uses pod annotations to select scrape targets and configure the metrics path and port. The current AWS application manifest annotates Green for scraping at `/actuator/prometheus` on port `8081`; Blue does not have equivalent annotations in that manifest. Day 10 evidence verifies selected payment metric series on Green. The configuration also scrapes kube-state-metrics and Prometheus itself. A configured target is not, by itself, proof of current target health or availability of every application metric. Dashboard queries must be validated against live metric names and labels. Request latency queries may return no data when there is no recent traffic.

## 3. Metric catalogue

Metric status definitions:

- **Available:** source exists in the current environment; validate the exact series and labels before dashboard use.
- **Derived:** calculated from existing source records or telemetry.
- **Implemented locally:** present and tested in repository code, but not deployed to the AWS monitoring environment.
- **Planned:** requires instrumentation, an exporter or a collection process.

### 3.1 Build and test metrics

| ID | Metric | Definition | Source | Status |
|---|---|---|---|---|
| B01 | Build success rate | Successful build-test runs / completed build-test runs × 100 | GitHub Actions | Derived |
| B02 | Build duration | Time from build-test job start to completion | GitHub Actions | Derived |
| B03 | Test pass rate | Passed tests / executed tests × 100 | Maven Surefire/Failsafe reports | Derived |
| B04 | Test execution duration | Time spent executing automated tests | Maven reports and job logs | Planned |
| B05 | Build queue time | Job start time minus workflow queued time | GitHub Actions | Planned |
| B06 | Dependency SBOM generation success | Successful SBOM generation runs / eligible runs × 100 | CI artifacts and job result | Derived |

### 3.2 Security and compliance metrics

| ID | Metric | Definition | Source | Status |
|---|---|---|---|---|
| C01 | Vulnerability findings by severity | Open findings grouped by severity | Trivy reports | Derived |
| C02 | Vulnerability gate failure rate | Runs failing the vulnerability gate / evaluated runs × 100 | GitHub Actions | Derived |
| C03 | ZAP high-risk findings | High-risk findings in API security reports | ZAP reports | Derived |
| C04 | Policy gate pass rate | Successful OPA policy evaluations / completed evaluations × 100 | Policy audit artifacts | Derived |
| C05 | SonarQube quality-gate pass rate | Passed quality gates / completed analyses × 100 | SonarQube | Derived |
| C06 | Image signature verification rate | Successfully verified published images / images evaluated × 100 | Cosign verification evidence | Derived |
| C07 | Provenance verification rate | Successfully verified provenance attestations / attestations evaluated × 100 | Cosign/SLSA evidence | Derived |

### 3.3 Deployment and runtime metrics

| ID | Metric | Definition | Source | Status |
|---|---|---|---|---|
| D01 | Deployment frequency | Successful production deployment events per time period | Deployment event records | Planned |
| D02 | Deployment success rate | Successful deployments / attempted deployments × 100 | Deployment event records | Derived |
| D03 | Change lead time | Time from commit to successful production deployment | Git and deployment records | Planned |
| D04 | Change failure rate | Deployments causing a production failure or rollback / completed deployments × 100 | Deployment and incident records | Planned |
| D05 | Failed deployment recovery time | Time from deployment failure detection to service restoration | Incident and deployment records | Planned |
| D06 | Blue/Green request distribution | Requests served by each deployment | Istio telemetry | Available |
| D07 | HTTP 5xx rate | HTTP 5xx requests / total requests × 100 | Istio telemetry | Available |
| D08 | Request p95/p99 latency | 95th/99th percentile request duration | Istio duration histogram | Available |
| D09 | Available replicas | Available replicas for each deployment | kube-state-metrics | Available |
| D10 | Pod crash-loop state | Containers currently in CrashLoopBackOff | kube-state-metrics | Available |
| D11 | Payment completion rate | Completed payments / payment attempts × 100 | Application business instrumentation | Instrumented; live series and calculation require validation |
| D12 | Payment failure rate | Failed payments / payment attempts × 100 | Application business instrumentation | Instrumented; live series and calculation require validation |
| D13 | Database connection pool pressure | Pending connections and active/max connection ratio | Micrometer/HikariCP | Planned |
| D14 | Rollback execution count | Number of controller-applied rollback actions | Controller audit events | Planned |
| D15 | Rollback decision duration | Time from qualifying alert receipt to routing change | Controller event timestamps | Planned |

This catalogue defines 28 metrics across build, security/compliance and deployment/runtime.

A metric marked Available still requires a live query check before a dashboard panel is considered validated. Derived metrics require consistent source records and agreed calculation rules.

## 4. DORA measurement methodology

Use the five DORA software delivery performance metrics.

| DORA metric | Measurement method | Required event data |
|---|---|---|
| Change lead time | Successful production deployment time minus commit time | Commit SHA, commit timestamp, deployment timestamp |
| Deployment frequency | Count of successful production deployments per reporting period | Deployment event ID and environment |
| Failed deployment recovery time | Service restoration timestamp minus incident detection timestamp | Incident ID, detection and restoration timestamps |
| Change failure rate | Failed production deployments / total production deployments × 100 | Deployment outcome and linked incident/rollback |
| Deployment rework rate | Unplanned corrective deployments / total production deployments × 100 | Deployment classification and release records |

### Measurement rules

1. Use UTC timestamps and preserve the original event timestamps.
2. Identify deployments by immutable deployment event IDs and commit SHAs.
3. Count only successful deployments to the explicitly defined production environment in production DORA reporting.
4. Keep demo and pre-production deployments separate.
5. Define a failed change consistently: a deployment that requires remediation, rollback or causes a production incident.
6. Define rework as an unplanned deployment intended to correct an earlier production change.
7. Report sample size and reporting period alongside every percentage.
8. Do not calculate a DORA performance classification from the current demo deployment history.

The current AWS K3s demo does not have a production deployment event ledger. DORA metrics are therefore a planned reporting capability, not established production measurements.

## 5. Dashboard designs

Three dashboards serve different audiences. Dashboard wireframes are logical layouts; they do not claim that all underlying metrics are currently collected.

### 5.1 Engineering — real-time operations

**Audience:** Developers, platform engineers and incident responders.

**Primary questions:**
- Is the API responding successfully?
- Is one release track behaving worse than the other?
- Are Kubernetes workloads healthy?
- Is the canary safe to continue?

**Wireframe:**

```text
+--------------------------------------------------------------+
| NOVAPAY ENGINEERING — LIVE OPERATIONS                        |
| Environment | Time range | Refresh | Release / Git SHA       |
+----------------+----------------+----------------------------+
| Request rate   | HTTP 5xx rate   | p95 / p99 latency          |
+----------------+----------------+----------------------------+
| Blue traffic   | Green traffic   | Available replicas         |
+----------------+----------------+----------------------------+
| Request rate and errors over time                            |
| Blue vs Green comparison                                     |
+--------------------------------------------------------------+
| Latency distribution / p95 / p99                             |
+--------------------------------------------------------------+
| Pod health | Crash loops | Scrape target health              |
+--------------------------------------------------------------+
| Active alerts | Recent rollback events | Runbook references   |
+--------------------------------------------------------------+
```

**Initial live panels:**
- Istio request rate by workload.
- HTTP 5xx rate.
- Request p95/p99 latency.
- Blue/Green request distribution.
- Available deployment replicas.
- Pod CrashLoopBackOff state.
- Prometheus target health.

Payment instrumentation has been verified in AWS Green and Prometheus. Dedicated payment panels are not present in the current Engineering dashboard JSON and must be added and validated separately before payment KPIs are represented as dashboard measurements. Database pool panels remain deferred until live HikariCP metrics are confirmed.

### 5.2 Management — weekly/monthly delivery performance

**Audience:** Engineering managers, delivery leads and project stakeholders.

**Primary questions:**
- Is delivery becoming faster and more reliable?
- Are quality and security gates consistently passing?
- How frequently do deployments fail or require rework?
- Are operational improvements reducing risk?

**Wireframe:**

```text
+--------------------------------------------------------------+
| NOVAPAY MANAGEMENT — DELIVERY SCORECARD                      |
| Reporting period | Environment | Data freshness              |
+----------------+----------------+----------------------------+
| Deployment     | Change lead    | Change failure              |
| frequency      | time           | rate                        |
+----------------+----------------+----------------------------+
| Failed change recovery       | Deployment rework rate        |
+--------------------------------------------------------------+
| DORA trends — weekly / monthly                               |
+--------------------------------------------------------------+
| Build success | Test pass | Security gate | Policy gate        |
+--------------------------------------------------------------+
| Release outcomes | Rollbacks | Reliability trend              |
+--------------------------------------------------------------+
| Risks, instrumentation gaps and improvement actions          |
+--------------------------------------------------------------+
```

Only measured and sufficiently sampled values should appear as KPI values. Missing metrics must be labelled "Not instrumented" rather than displayed as zero.

### 5.3 Regulatory and audit — evidence view

**Audience:** Auditors, security reviewers and governance stakeholders.

**Primary questions:**
- Which source revision produced a release?
- Which controls ran and what were their outcomes?
- Can the deployed artifact be identified and verified?
- Is evidence retained and traceable?

**Wireframe:**

```text
+--------------------------------------------------------------+
| NOVAPAY AUDIT — RELEASE AND CONTROL EVIDENCE                  |
| Reporting period | Commit SHA | Artifact digest              |
+--------------------------------------------------------------+
| Release identity | Workflow run | Deployment event           |
+--------------------------------------------------------------+
| Build and test evidence                                       |
| Test report | SBOM | Artifact reference                       |
+--------------------------------------------------------------+
| Security evidence                                             |
| Trivy | ZAP | SonarQube | Cosign | Provenance                  |
+--------------------------------------------------------------+
| Policy and compliance evidence                                |
| OPA result | Policy version | Evidence artifact               |
+--------------------------------------------------------------+
| Deployment and change history                                 |
| Approval record | Outcome | Rollback reference                |
+--------------------------------------------------------------+
| Evidence retention | Collection timestamp | Source links      |
+--------------------------------------------------------------+
```

Audit panels should link to original evidence artifacts rather than replace them.

This dashboard is an evidence-navigation and reporting design. It is not a claim of compliance with a particular regulation or certification.

## 6. Alerting and escalation strategy

### 6.1 Severity classification

| Severity | Meaning | Response target | Notification |
|---|---|---|---|
| SEV-1 Critical | Customer-facing outage, severe security event or loss of service | Immediate acknowledgement; initiate incident response | On-call page and incident channel |
| SEV-2 High | Significant degradation or release failure with material impact | Acknowledge within 15 minutes | On-call notification and team channel |
| SEV-3 Medium | Limited degradation, elevated latency or non-critical control failure | Review within 4 business hours | Team channel or ticket |
| SEV-4 Low | Informational event or improvement opportunity | Review in next business day | Dashboard or backlog |

These are proposed project response targets, not regulatory or contractual deadlines.

### 6.2 Routing design

```text
Prometheus alert rules
        |
        v
   Alertmanager
        |
        +---- SEV-1 ----> On-call paging integration
        |                 + incident channel
        |
        +---- SEV-2 ----> On-call notification
        |                 + engineering channel
        |
        +---- SEV-3 ----> Team channel / ticket
        |
        +---- SEV-4 ----> Dashboard / backlog
```

Potential notification integrations include PagerDuty, Slack and Opsgenie. The current demo uses Alertmanager configuration and a rollback-controller webhook; external paging and chat integrations are not yet configured.

### 6.3 Alert quality rules

- Group related alerts by service, namespace and alert name.
- Set a meaningful `for` duration to reduce transient noise.
- Use inhibition to prevent lower-severity duplicate alerts during a major incident.
- Include a summary, impact description and runbook reference.
- Separate warning alerts from automatic rollback eligibility.
- Require authentication for webhook integrations.
- Keep rollback allowlists and safety checks explicit.
- Test notification delivery and recovery notifications.
- Review alert frequency and false positives regularly.

### 6.4 Active AWS Prometheus alert rules

The following four rules were confirmed loaded in the AWS Prometheus rule configuration:

| Alert | Severity | Trigger condition |
|---|---|---|
| `NovaPayDemoHigh5xxRate` | Critical | HTTP 5xx ratio above 5% for 1 minute |
| `NovaPayDemoNoReadyReplicas` | Critical | Blue or Green available replicas below 1 for 30 seconds |
| `NovaPayDemoPodCrashLooping` | Critical | Container in CrashLoopBackOff for 1 minute |
| `NovaPayDemoGreenHighP99Latency` | Warning | Green p99 latency above 1,000 ms for 2 minutes |

These rules were loaded and validated; none was firing during the last recorded validation. Alert thresholds are demo configuration, not approved production SLOs.

### 6.5 Current automated rollback boundary

The AWS demo has demonstrated a direct synthetic Alertmanager alert reaching the authenticated rollback controller and causing an Istio Blue/Green route change.

The controller was returned to `DRY_RUN=true`, and the normal 90/10 route was restored after testing.

A Prometheus-generated alert triggering the complete chain has not yet been demonstrated. This distinction must remain visible in engineering and audit reporting.

## 7. SLO and error-budget approach

Define service-level indicators before committing to service-level objectives.

Candidate indicators:

- Successful request ratio.
- Request latency below an agreed threshold.
- Availability of the serving deployment.
- Payment completion ratio, after validating the relevant live counter series, calculation semantics and reporting window.

An illustrative 99.9% successful-request objective would allow an error ratio of 0.1%. This is an example only and is not an approved NovaPay SLO.

Before adopting an SLO:
1. Collect representative baseline data.
2. Define the user-visible success condition.
3. Select an appropriate measurement window.
4. Agree on the objective with service owners.
5. Calculate and review error-budget consumption.
6. Document exclusions and maintenance treatment.

Sloth and Pyrra are candidates for generating and managing Prometheus-based SLO rules and dashboards. They should be evaluated after the underlying SLIs and objectives have been agreed. Neither is currently deployed in this project.

## 8. Anomaly detection for pipeline metrics

Begin with explainable statistical detection before adopting machine-learning systems.

Proposed approach:
- Establish rolling historical baselines for build duration and test duration.
- Compare current values against a rolling median and median absolute deviation.
- Detect unusual increases in vulnerability counts and policy failures.
- Compare canary error rate and latency with the stable release.
- Require a minimum sample size before triggering statistical conclusions.
- Annotate deployments and workflow runs on trend panels.
- Keep anomaly detection advisory until false-positive behaviour is understood.

A statistical deviation should trigger investigation, not automatically trigger a rollback. Critical rollback decisions must continue to use explicit safety rules.

## 9. Data collection and implementation roadmap

| Phase | Work | Completion evidence |
|---|---|---|
| 1 | Validate existing Istio and Kubernetes metric names and labels | Prometheus query evidence |
| 2 | Extend and validate application Prometheus scraping across deployment versions | Per-version scrape annotations, target health and endpoint evidence |
| 3 | Validate payment metric coverage and add/verify database-pool metrics | Tests, live Prometheus series and validated calculation rules |
| 4 | Collect GitHub Actions workflow/job events | Run records with IDs, timestamps and outcomes |
| 5 | Record deployment and incident events | Versioned event schema and sample records |
| 6 | Create the three Grafana dashboards | Dashboard JSON and screenshots |
| 7 | Define and validate SLOs | Approved SLI/SLO definitions and error-budget rules |
| 8 | Integrate notification destinations | Delivery tests and routing evidence |
| 9 | Evaluate anomaly detection and SLO tooling | Evaluation results and operational runbooks |

### Security and reliability controls

- Keep Prometheus and Grafana internal unless controlled access is explicitly required.
- Do not expose Prometheus, Grafana or actuator management endpoints publicly.
- Use authentication and least-privilege access for dashboards and integrations.
- Do not put tokens, passwords or sensitive customer/payment data into labels.
- Avoid high-cardinality labels such as payment IDs, session IDs or raw customer identifiers.
- Restrict audit access to authorized reviewers.
- Document retention, backup and recovery limitations of the single-node environment.
- Version-control dashboard definitions and alert rules.

## 10. Known limitations and honest reporting

1. Payment instrumentation was verified in AWS Green and Prometheus; do not assume that every code-defined payment metric has been independently verified as a live series.
2. The current Engineering dashboard JSON contains live infrastructure, Istio traffic, latency and scrape-health panels, but no dedicated payment-metric query panels.
3. Payment completion and failure rates must not be presented as validated dashboard KPIs until their live series, calculation semantics and reporting windows are checked.
4. CI workflow metrics are available in GitHub but are not yet ingested into Prometheus.
5. Deployment event history is insufficient for production DORA reporting.
6. The current Kubernetes and monitoring deployment is single-node and non-HA.
7. External PagerDuty, Slack and Opsgenie integrations are not configured.
8. Sloth and Pyrra have not been deployed.
9. The complete Prometheus-generated alert-to-live-traffic-rollback path has not been demonstrated; the direct synthetic Alertmanager rollback test is documented separately.
10. All three dashboard JSON files have been imported into Grafana and visually checked. Engineering includes live AWS infrastructure and traffic telemetry; Management and Regulatory dashboards provide limited evidence/governance views, not integrated reporting systems.
11. DORA event ingestion, centralized regulatory evidence ingestion and retention remain outstanding.

## 11. References

- DORA — Software delivery performance: https://dora.dev/
- Google SRE Workbook — Alerting on SLOs: https://sre.google/workbook/alerting-on-slos/
- Prometheus documentation: https://prometheus.io/docs/
- Alertmanager documentation: https://prometheus.io/docs/alerting/latest/alertmanager/
- Grafana documentation: https://grafana.com/docs/grafana/latest/
- Sloth documentation: https://sloth.dev/
- Pyrra documentation: https://pyrra.dev/
- NIST Secure Software Development Framework: https://csrc.nist.gov/Projects/ssdf

---

**Document status:** Initial observability strategy and design baseline.
**Completed dashboard deliverable:** Three version-controlled Grafana dashboards imported and visually checked. Payment instrumentation was deployed on AWS Green and verified through Prometheus. Dedicated payment panels, DORA event ingestion and centralized regulatory evidence integration remain outstanding.

## AI Assistance and Attribution

AI tools assisted with technical research, documentation drafting,
troubleshooting and review. The learner is responsible for the
design decisions, implementation, execution, validation and
understanding of the work presented here. All implementation
claims are subject to the evidence and limitations documented
in this repository.

## Related documents

- [Pipeline architecture](../01-pipeline-architecture/architecture.md)
- [Deployment strategy](../02-deployment-strategies/deployment-strategy.md)
- [Blue-Green deployment strategy](../02-deployment-strategies/blue-green.md)
- [Canary deployment strategy](../02-deployment-strategies/canary.md)
- [Rollback specification](../06-rollback-specification/rollback-specification.md)
- [AWS monitoring and automated rollback evidence](../06-aws-deployment/monitoring-and-automated-rollback.md)
- [Incident playbook](../../runbooks/incident-playbook.md)
