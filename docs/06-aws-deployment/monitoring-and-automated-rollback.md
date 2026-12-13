# NovaPay AWS Monitoring and Automated Rollback

## 1. Purpose

This document records the live monitoring and controlled automated rollback
implementation deployed on the separate NovaPay AWS EC2-hosted K3s cluster.

It extends the rollback design in
`docs/06-rollback-specification/rollback-specification.md`.

The implementation is a single-node demonstration. It is not a claim of
production-grade high availability or a fully production-qualified SLO system.

## 2. Deployment architecture

The monitoring components run in the Kubernetes `monitoring` namespace.

| Component | Implementation |
|---|---|
| Metrics collection and query | Prometheus |
| Alert evaluation and routing | Prometheus rules and Alertmanager |
| Kubernetes workload metrics | kube-state-metrics |
| Rollback automation | NovaPay Python rollback controller |
| Deployment target | Istio VirtualService `novapay-routing` |
| Application namespace | `novapay-demo` |
| Stable release | `novapay-blue` |
| Candidate release | `novapay-green` |

Prometheus discovers annotated NovaPay pods in `novapay-demo` and scrapes
the configured Kubernetes and Prometheus targets. kube-state-metrics is
scoped to the demonstration namespace.

The Prometheus server uses a 2 GiB local-path persistent volume and a
three-day retention period. This storage is node-local and does not provide
monitoring high availability or resilience to loss of the EC2 node.

## 3. Live monitoring configuration

The deployed monitoring stack includes:

- Prometheus server using `prom/prometheus:v3.5.0`.
- Alertmanager using `prom/alertmanager:v0.28.1`.
- kube-state-metrics using `v2.15.0`.
- Prometheus scrape and rule configuration.
- Alertmanager webhook routing to the rollback controller.
- Namespace-scoped Kubernetes permissions for monitoring components.

The exported deployment, service and ConfigMap configurations are retained
under `evidence/day8-aws-monitoring/live-config/`.

The reproducible monitoring manifest is maintained at
`monitoring/aws/novapay-monitoring-stack.yaml`.

The Alertmanager configuration is maintained at
`monitoring/alertmanager/alertmanager.yml`. It sends firing alerts to the
internal rollback-controller Service and uses a bearer token loaded from
a Kubernetes Secret file. The token value is intentionally not stored in
the repository.

## 4. Live Prometheus alert rules

Four live rules were loaded into Prometheus for the NovaPay demonstration:

| Alert | Purpose | Severity |
|---|---|---|
| NovaPayDemoHigh5xxRate | Detect elevated HTTP 5xx responses | Critical |
| NovaPayDemoNoReadyReplicas | Detect loss of required application capacity | Critical |
| NovaPayDemoPodCrashLooping | Detect application CrashLoopBackOff | Critical |
| NovaPayDemoGreenHighP99Latency | Detect elevated Green release tail latency | Warning |

The live rule definitions are retained in the exported Prometheus
ConfigMap evidence.

The separate reference rule file
`monitoring/prometheus/novapay-rollback-alerts.yaml` contains broader
Category A and Category B examples. Its metric names and label selectors
must be validated against the deployed scrape targets before those
example rules are used in another environment.

Prometheus targets were verified healthy during the demonstration.
The four live rules loaded successfully and were inactive when checked.
An inactive rule means its expression was not firing at that observation
time; it does not prove every possible failure condition has been tested.

NovaPay-specific payment business metrics and approved production SLO
baselines are not claimed as implemented.

## 5. Rollback controller

The controller source is maintained at
`monitoring/rollback-controller/controller.py`.

It runs as a Kubernetes Deployment in the `monitoring` namespace and
receives Alertmanager webhook requests through an internal ClusterIP
Service.

Security and safety controls include:

- Bearer-token authentication for webhook requests.
- An allowlist of supported critical Category A alerts.
- Rejection of unsupported alerts and warning-severity alerts.
- Checks for the expected NovaPay service and namespace.
- Verification that Blue has an available replica before rollback.
- Kubernetes permissions scoped to the named Blue Deployment and
  `novapay-routing` VirtualService.
- No permission to patch the Green Deployment.
- Non-root execution, read-only root filesystem and dropped Linux
  capabilities.
- `DRY_RUN=true` as the safe operating mode.

The controller only changes Istio routing. It does not delete the Green
Deployment or modify database state.

## 6. Controlled live rollback validation

A controlled test was completed on the AWS K3s cluster.

### Initial state

- Blue available replicas: 1.
- Green available replicas: 1.
- Istio routing: Blue 90%, Green 10%.
- Controller health: Ready.
- Controller mode was temporarily changed to `DRY_RUN=false` for the
  explicitly approved test.

### Test action

A synthetic `NovaPayDemoHigh5xxRate` firing alert was submitted directly
to the Alertmanager API.

Alertmanager accepted the alert with HTTP 200. The controller received
the webhook and logged the following sequence:

1. The alert qualified against the controller allowlist.
2. Blue availability was checked and confirmed as one available replica.
3. The Kubernetes API accepted the VirtualService patch with HTTP 200.
4. The controller logged `ROLLBACK APPLIED: Blue=100%, Green=0%.`

The resulting VirtualService was inspected and confirmed Blue 100%,
Green 0%.

### Recovery and safe-state restoration

After the rollback test:

- Both Blue and Green deployments were verified healthy.
- Istio routing was restored to Blue 90%, Green 10%.
- The controller was returned to `DRY_RUN=true`.
- The controller rollout completed and its pod returned Ready.

The final state was verified as Blue 90%, Green 10%, both application
deployments available, and the controller in dry-run mode.

### Scope of this test

This validates the Alertmanager-to-controller webhook path and the
controller's live Istio routing change.

The synthetic alert was sent directly to Alertmanager. This test does
not demonstrate a Prometheus rule firing and automatically propagating
through Alertmanager to the controller. That complete signal chain
remains a separate validation item.

The test also does not establish a measured sub-60-second rollback SLO,
sustained-load recovery, or production incident performance.

## 7. Browser access

Prometheus was accessed securely using Kubernetes port forwarding on
the EC2 host and an SSH local tunnel from the Windows workstation.

The Prometheus UI was available at:

`http://localhost:9090`

The Kubernetes Service is not exposed as a public NodePort for this
browser workflow.

Grafana dashboards are a separate observability deliverable and are
not claimed as deployed by this document.

## 8. Evidence and reproducibility

Repository evidence is organized as follows:

- `monitoring/aws/novapay-monitoring-stack.yaml`
- `monitoring/alertmanager/alertmanager.yml`
- `monitoring/rollback-controller/controller.py`
- `monitoring/prometheus/novapay-rollback-alerts.yaml`
- `evidence/day8-aws-monitoring/live-config/monitoring-configmaps.yaml`
- `evidence/day8-aws-monitoring/live-config/monitoring-deployments.yaml`
- `evidence/day8-aws-monitoring/live-config/monitoring-services.yaml`

The live configuration exports contain Kubernetes resource configuration,
not the Secret values used by the cluster. Review exported files for
environment-specific details before publishing them.

## 9. Limitations and remaining work

The following capabilities are not claimed as complete:

- Prometheus-generated alert through the entire live webhook rollback path.
- Grafana dashboards and dashboard provisioning.
- NovaPay payment business metrics instrumentation.
- Approved production SLOs and measured error-budget baselines.
- Production-grade monitoring persistence and high availability.
- Multi-node Kubernetes resilience.
- Automated progressive canary promotion and statistical analysis.
- Sustained-load rollback and recovery testing.
- TLS-secured public ingress and production secrets management.

The controller is intentionally restored to `DRY_RUN=true` after the
controlled live test. Do not leave automatic routing changes enabled
without an approved operational policy and suitable alert validation.

## 10. Related documentation

- `docs/06-rollback-specification/rollback-specification.md`
- `docs/06-aws-deployment/aws-k3s-istio-canary.md`
- `monitoring/prometheus/novapay-rollback-alerts.yaml`
- `monitoring/alertmanager/alertmanager-routing.example.yaml`


## VirtualService routing patch assumption

The demonstrated rollback controller replaces the VirtualService `spec.http`
array with a single Blue/Green routing rule. The live `novapay-routing`
VirtualService was inspected and confirmed to contain exactly one HTTP route
entry with two destinations: Blue and Green.

This patch is appropriate for the current demonstration configuration.
It is not a general-purpose patch for VirtualServices containing multiple
HTTP route entries. Before adding path-based, host-based, or other HTTP
routing rules, update the controller to modify only the intended Blue/Green
destination weights while preserving unrelated routes, and validate that
behaviour before enabling automated rollback.

## AI Assistance and Attribution

AI tools assisted with technical research, documentation drafting,
troubleshooting and review. The learner is responsible for the
design decisions, implementation, execution, validation and
understanding of the work presented here. All implementation
claims are subject to the evidence and limitations documented
in this repository.
