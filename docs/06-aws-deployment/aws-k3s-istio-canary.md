# NovaPay AWS K3s and Istio Canary Deployment

## 1. Objective

Deploy NovaPay to a separate AWS EC2-hosted K3s Kubernetes environment.
Use Istio for ingress and weighted Blue-Green traffic routing.

This deployment is a separate implementation from the existing local
Minikube Blue-Green demonstration.

## 2. Environment

- Platform: AWS EC2
- Operating system: Ubuntu 24.04 LTS
- Kubernetes distribution: K3s
- Service mesh: Istio 1.32.1
- Container registry: Private GitHub Container Registry (GHCR)
- Application runtime: Spring Boot 4 and Java 21
- Database: PostgreSQL 16
- Session store: Redis 7
- Namespace: novapay-demo

## 3. Application deployments

Two Kubernetes deployments are maintained:

- novapay-blue
- novapay-green

Both deployments use the same immutable GHCR image digest for this
demonstration. The APP_ENVIRONMENT values distinguish the two deployments
for routing verification.

This validates weighted traffic routing, but does not demonstrate a
progressive rollout between two different application releases.

## 4. Data services

PostgreSQL is deployed as a StatefulSet with persistent volume storage.

Redis is deployed as a StatefulSet with persistent volume storage and
password authentication. Redis-backed Spring sessions were verified
across the Blue and Green application deployments.

The session demonstration verified session creation, retrieval from the
other deployment, invalidation, and the expected not-found response
after invalidation.

## 5. Istio traffic management

Istio Gateway provides HTTP ingress to the application service.

The VirtualService routes traffic using the following canary weights:

| Subset | Weight |
|---|---:|
| Blue | 90% |
| Green | 10% |

The DestinationRule defines the Blue and Green subsets using Kubernetes
pod labels.

The weights can be changed to direct traffic to Blue only during a
manual rollback demonstration, then restored to the normal 90/10 split.

## 6. Health and validation

Validation includes:

- Kubernetes deployment and pod readiness
- PostgreSQL connectivity and Flyway migration status
- Redis authenticated connectivity
- Redis-backed session sharing between Blue and Green
- Istio Gateway, VirtualService and DestinationRule configuration
- Weighted traffic routing through the ingress gateway
- Blue-only routing as a manual rollback demonstration
- Istio configuration analysis

Supporting command output is stored in the Day 4 AWS evidence directory.

## 7. Rollback procedure

For a manual rollback to Blue, update the VirtualService route weights
so Blue receives 100% and Green receives 0%.

Verify application responses through the Istio ingress gateway.
After the rollback demonstration, restore the intended 90/10 weights
if the canary configuration is to remain active.

This is a manual traffic-shift procedure, not an automated health-based
rollback controller.

## 8. Security and operational limitations

- The GHCR package remains private and Kubernetes uses an image pull secret.
- Database and Redis credentials are referenced through Kubernetes Secrets.
- Application containers run as a non-root user.
- Persistent volumes use the K3s local-path storage provisioner.
- This is a single-node demonstration environment, not a highly available
  production Kubernetes cluster.
- HTTP ingress is used for this demonstration. Production deployment
  requires TLS and secure session cookies.
- The current Blue and Green deployments use the same application image.
- Automated canary analysis, automated rollback, multi-node resilience,
  and production-scale load testing are not claimed as completed.

## 9. Evidence

The `evidence/day4-aws` directory contains deployment status,
storage and service information, Istio configuration, image references,
traffic validation output, and final health checks.
