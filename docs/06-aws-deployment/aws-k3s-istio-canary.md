# NovaPay AWS K3s and Istio Canary Deployment

## 1. Objective

Deploy NovaPay to a separate AWS EC2-hosted K3s Kubernetes environment.
Use Istio for ingress and weighted Blue-Green traffic routing.

This deployment is a separate implementation from the existing local
Minikube Blue-Green demonstration.

## 2. Environment

- Platform: AWS EC2
- Operating system: Ubuntu 24.04.5 LTS
- Kubernetes distribution: K3s
- Service mesh: Istio 1.32.1
- Container registry: Private GitHub Container Registry (GHCR)
- Application runtime: Spring Boot 4 and Java 21
- Database: PostgreSQL 16
- Session store: Redis 7
- Namespace: novapay-demo
- Storage: K3s local-path persistent volumes
- Ingress: Istio Gateway through NodePort 30854

This is a single-node demonstration environment, not a highly available
production Kubernetes cluster.

## 3. Blue and Green application releases

Two Kubernetes Deployments are maintained:

- novapay-blue: previous baseline application image
- novapay-green: distinct canary-v2 application release

The deployments use different immutable GHCR image digests.

| Deployment | Environment | Image digest |
|---|---|---|
| novapay-blue | aws-blue | d9075425464f2137079267fd4569371e57b6578c762c8dc9e6ec80d5a07978e4 |
| novapay-green | aws-green | e550888410fe37ce9e4ebf7ce051dd47255709366f653065f492bbed494a4244 |

The Green image was built from commit
`0dad438c3808107a0749b28f8f9f1285048865be`.

The Green application reports `release-track: canary-v2` through
`/actuator/info`. Its live response was checked inside the Green
application container after the Kubernetes rollout completed.

This demonstrates traffic routing between two distinct application
image releases. The current demonstration uses a manually configured
90/10 traffic split; it does not implement an automated multi-phase
progressive delivery controller.

## 4. Data services

PostgreSQL is deployed as a StatefulSet with persistent volume storage.

Redis is deployed as a StatefulSet with persistent volume storage and
password authentication. Redis-backed Spring sessions were verified
across the Blue and Green application deployments.

The session demonstration verified session creation, retrieval from the
other deployment, invalidation, and the expected not-found response
after invalidation.

The Redis deployment is a single StatefulSet instance and is not
claimed to be a highly available Redis cluster.

## 5. Istio traffic management

Istio Gateway provides HTTP ingress to the application service.

The VirtualService routes traffic using the following configured weights:

| Subset | Weight |
|---|---:|
| Blue | 90% |
| Green | 10% |

The DestinationRule defines the Blue and Green subsets using Kubernetes
pod labels.

A fresh sequential sample of 100 requests through the Istio ingress
gateway returned:

- Blue responses: 91
- Green responses: 9
- Failed requests: 0
- Unknown responses: 0

The observed distribution is consistent with a probabilistic 90/10
routing configuration. A finite 100-request sample is not expected to
match the configured percentages exactly.

An earlier 100-request sample returned 88 Blue and 12 Green responses,
also with zero failures. Both samples are retained in the traffic
evidence file.

The weights can be changed to direct traffic to Blue only during a
manual rollback demonstration, then restored to the normal 90/10 split.

## 6. Health and release validation

The following checks were completed:

- Blue and Green Kubernetes Deployments reported ready replicas.
- Green rollout completed successfully after its image update.
- Green pod reported 2/2 containers ready and zero restarts since rollout.
- Green `/actuator/health/readiness` returned overall status `UP`.
- The readiness response reported database status `UP`.
- Green `/actuator/info` reported environment `aws-green`, the expected
  commit SHA, and release track `canary-v2`.
- A 100-request ingress sample returned 91 Blue and 9 Green responses,
  with zero failed or unknown responses.
- PostgreSQL connectivity and Flyway migration status were checked.
- Redis authenticated connectivity and cross-colour session sharing
  were validated.
- Istio Gateway, VirtualService and DestinationRule configuration
  were inspected.
- Blue-only routing was tested as a manual rollback demonstration.
- Istio configuration analysis was captured.

The traffic sample validates routing and successful HTTP responses;
it is not a sustained-load, latency, error-rate confidence-interval,
or performance comparison.

Supporting command output is stored in `evidence/day4-aws`.

## 7. Manual rollback procedure

For a manual rollback to Blue, update the VirtualService route weights
so Blue receives 100% and Green receives 0%.

Verify application responses through the Istio ingress gateway.
After the rollback demonstration, restore the intended 90/10 weights
if the canary configuration is to remain active.

The recorded Blue-only test returned 20 Blue responses out of 20
requests. This validates the manual traffic-shift configuration.

This is a manual traffic-shift procedure, not an automated
health-based rollback controller.

## 8. Security and operational limitations

- The GHCR package remains private and Kubernetes uses an image pull secret.
- Database and Redis credentials are referenced through Kubernetes Secrets.
- Application containers run as a non-root user.
- Persistent volumes use the K3s local-path storage provisioner.
- This is a single-node demonstration environment, not a highly
  available production Kubernetes cluster.
- HTTP ingress is used for this demonstration. Production deployment
  requires TLS and secure session cookies.
- The current Blue and Green deployments use distinct immutable images.
- Automated canary analysis and promotion are not implemented.
- Automated health-based rollback is not implemented.
- The four-phase canary progression and statistical promotion criteria
  remain design requirements, not completed automation.
- Welch's t-test latency comparison, chi-squared error-rate analysis,
  95% confidence intervals, rolling seven-day baselines, and composite
  multi-metric promotion scoring have not been implemented or validated.
- Prometheus/Grafana-based production SLO monitoring is not claimed.
- Sustained-load availability and measured in-flight request draining
  have not been validated.
- Multi-node resilience, high availability, and production-scale
  validation remain outstanding.

## 9. Evidence

The `evidence/day4-aws` directory contains deployment and pod status,
service and storage information, Istio configuration, image references,
traffic validation, rollback results, and Green release health evidence.

The latest Green release identity and readiness output are recorded in
`11-green-release-health.txt`.

## AI Assistance and Attribution

AI tools assisted with technical research, documentation drafting,
troubleshooting and review. The learner is responsible for the
design decisions, implementation, execution, validation and
understanding of the work presented here. All implementation
claims are subject to the evidence and limitations documented
in this repository.
