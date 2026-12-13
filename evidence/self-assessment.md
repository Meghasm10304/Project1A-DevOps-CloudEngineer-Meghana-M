# NovaPay Day 10 — Observability Self-Assessment

**Review date:** 12 December 2026

## Completed and evidenced

- [x] Observability strategy and 28 pipeline-specific metrics documented.
- [x] DORA metrics and measurement methodology documented.
- [x] Severity-based alerting strategy and routing/escalation guidance documented.
- [x] Four AWS Prometheus alert rules loaded.
- [x] Three Grafana dashboards imported and visually validated.
- [x] Engineering dashboard saved with verified live infrastructure, traffic, latency and scrape-health panels; payment metric verification is documented in the dashboard's coverage notes, not presented as dedicated payment visualizations.
- [x] Management dashboard imported and visually validated with live Blue/Green success-rate, p95 latency and replica panels; DORA integration gaps are documented.
- [x] Payment Micrometer instrumentation deployed on AWS Green and verified through Prometheus.
- [x] Synthetic authenticated payment used to verify payment-attempt, pending-payment and creation-duration metrics.
- [x] Prometheus-generated alert path through Alertmanager to the rollback controller validated in dry-run.
- [x] Separate manual synthetic Alertmanager alert demonstrated controller-driven Istio routing change from 90/10 to 100/0, followed by restoration to 90/10 and DRY_RUN=true.

## Evidence retained

- `evidence/day10-observability/live-engineering-operations.png`
- `evidence/day10-observability/management-dashboard.png`
- `evidence/day10-observability/Regulatory and Audit Evidence.png`
- `monitoring/grafana/dashboards/engineering-live.json`
- `monitoring/grafana/dashboards/management-delivery.json`
- `monitoring/grafana/dashboards/regulatory-audit.json`
- `monitoring/prometheus/novapay-rollback-alerts.yaml`
- `docs/07-observability/observability-strategy.md`

## Outstanding enhancements and limitations

- [ ] Demonstrate a live traffic rollback triggered specifically by a Prometheus-generated alert.
- [ ] Implement DORA event ingestion and automated metric calculation.
- [ ] Obtain approval for production SLO baselines.
- [ ] Add host CPU/memory exporter metrics.
- [ ] Validate multi-node high availability and sustained production-scale load.

## Overall status

**Day 10 core observability deliverables: substantially complete.**

This is not a claim of production-complete observability or production-grade high availability. Management and Regulatory dashboards have been imported and visually validated, but their evidence and governance content does not imply centralized audit integration. Production SLOs are not approved, DORA event ingestion is not implemented, and a Prometheus-triggered live traffic rollback has not yet been demonstrated.

## AI Assistance and Attribution

AI tools assisted with technical research, documentation drafting,
troubleshooting and review. The learner is responsible for the
design decisions, implementation, execution, validation and
understanding of the work presented here. All implementation
claims are subject to the evidence and limitations documented
in this repository.
