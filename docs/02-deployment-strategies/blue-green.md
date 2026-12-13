
# Blue-Green Deployment Runbook

## 1. Purpose

This runbook describes NovaPay's Blue-Green deployment strategy and distinguishes between the two environments used for implementation:

1. Local Minikube: manual Kubernetes Service selector switching.
2. AWS EC2-hosted K3s: Istio Gateway and VirtualService-based routing between Blue and Green subsets.

The environments are separate demonstrations. Their capabilities and evidence must not be treated as interchangeable.

## 2. Implementation status

| Capability | Local Minikube | AWS K3s |
|---|---|---|
| Blue deployment | Implemented and tested | Implemented and tested |
| Green deployment | Implemented and tested | Implemented and tested |
| Shared PostgreSQL | Implemented and tested | Implemented and tested |
| Persistent database storage | 1 GiB PVC | 2 GiB PVC |
| Redis-backed Spring sessions | Application and Compose integration tested | Kubernetes Redis and cross-colour session sharing tested |
| Traffic switching | Manual Kubernetes Service selector | Istio VirtualService |
| Weighted traffic routing | Not implemented | Manual 90/10 routing tested |
| Manual Blue rollback | Tested | Tested |
| Controller-driven rollback via synthetic Alertmanager alert | Not implemented | Demonstrated in AWS; Prometheus-generated alert triggering the complete chain not yet demonstrated |
| Different application releases in Blue and Green | Different tags used; distinct source versions not established | Implemented and validated using different immutable GHCR image digests; Green canary-v2 release identity verified |
| Multi-node high availability | Not implemented | Not implemented |

## 3. Architecture

### 3.1 Local Minikube

The local demonstration runs in the `novapay-demo` namespace.

Components:

- `novapay-blue` Deployment.
- `novapay-green` Deployment.
- `novapay` Service selecting the active colour.
- `novapay-green-preview` Service for direct Green validation.
- PostgreSQL StatefulSet with persistent storage.

The active Service selector is changed manually to switch traffic between Blue and Green.

Redis-backed sessions are implemented in the application and Docker Compose integration. This does not mean the local Minikube deployment has a shared Kubernetes Redis instance.

### 3.2 AWS K3s

The AWS demonstration runs on a separate EC2-hosted K3s cluster.

Components:

- Blue and Green application Deployments.
- Kubernetes Service `novapay`.
- Istio Gateway `novapay-gateway`.
- Istio DestinationRule `novapay-destination`.
- Istio VirtualService `novapay-routing`.
- PostgreSQL StatefulSet and persistent volume.
- Redis StatefulSet and persistent volume.

Istio routes ingress traffic to the Blue and Green subsets according to the configured VirtualService weights.

The AWS implementation used different immutable GHCR image digests for Blue and Green:

- Blue: `d9075425464f2137079267fd4569371e57b6578c762c8dc9e6ec80d5a07978e4`
- Green: `e550888410fe37ce9e4ebf7ce051dd47255709366f653065f492bbed494a4244`

The Green release was identified as `canary-v2`, associated with commit `0dad438c3808107a0749b28f8f9f1285048865be`. The deployment's release identity and application readiness were verified.

This demonstrates traffic distribution between two distinct application image releases. It does not demonstrate automated promotion or automated rollback.

## 4. Preconditions

Before a production Blue-Green release:

- Build and verify the application image.
- Publish and record an immutable image digest.
- Confirm the candidate Deployment is healthy and Ready.
- Verify database connectivity and migration compatibility.
- Confirm secrets and configuration are available.
- Verify shared session-store connectivity where sessions are required.
- Run health, smoke, and payment API tests.
- Confirm monitoring and rollback procedures are available.
- Obtain the required release approval.

Database changes must follow an expand-migrate-contract approach so that both application versions can safely operate during a transition.

## 5. Local Minikube deployment procedure

1. Deploy or update the inactive colour.
2. Wait for the Deployment rollout to complete.
3. Verify the candidate pods are Ready.
4. Test the candidate through its preview Service.
5. Verify payment and database behaviour.
6. Change the active `novapay` Service selector to the candidate colour.
7. Test the application through the active Service.
8. Observe health and application responses.
9. If validation fails, restore the Service selector to the previous colour.

The local demonstration uses manual Service selector changes. It does not use an Istio VirtualService.

## 6. AWS K3s deployment procedure

1. Deploy the candidate application Deployment.
2. Verify pod readiness and sidecar readiness.
3. Verify PostgreSQL and Redis connectivity.
4. Validate application health through the Istio ingress gateway.
5. Confirm DestinationRule subsets match the application pod labels.
6. Change VirtualService weights to direct traffic to the intended colour.
7. Validate the response identity and error rate.
8. Observe traffic distribution.
9. If validation fails, route 100% of traffic to the previous stable colour.

The demonstrated AWS configuration uses a 90/10 Blue/Green split. The rollback demonstration changes the weights to 100/0 in favour of Blue.

These are manual configuration changes, not an automated rollout controller.

## 7. Graceful shutdown and connection draining

NovaPay configures Spring Boot graceful shutdown.

A production rollout must additionally validate:

- Readiness is removed before the application process exits.
- New requests stop reaching the terminating pod.
- Existing HTTP requests are allowed to finish.
- In-flight payment operations are protected against duplicate processing.
- Durable payment state is committed before shutdown.
- Session state is stored outside the application pod.
- Kubernetes termination grace periods exceed the tested shutdown duration.

The strategy target is to allow approximately 30–60 seconds for ordinary HTTP requests and up to five minutes for long-running payment operations where required.

The exact termination grace period must be based on measured application shutdown and request-draining behaviour. The current AWS application manifests configure 45 seconds; the local manifests configure 40 seconds. Neither value proves that five-minute payment draining has been validated.

## 8. Rollback

### Local Minikube

- Restore the `novapay` Service selector to the previous colour.
- Verify the Service endpoints.
- Check application health.
- Verify previously created payment data remains accessible.

### AWS K3s

- Set the previous stable subset to 100%.
- Set the candidate subset to 0%.
- Verify responses through the Istio ingress gateway.
- Confirm the response identity is the expected colour.
- Inspect application and pod health.
- Restore the intended canary weights only after the rollback demonstration is complete and the candidate is considered safe.

Rollback of application traffic does not automatically reverse database migrations. Database rollback compatibility must be designed and tested independently.

## 9. Local Minikube verification evidence

### Blue-Green and PostgreSQL validation

The local demonstration verified:

- PostgreSQL 16 StatefulSet running with a bound 1 GiB PVC.
- Blue and Green Deployments successfully rolled out.
- Both colours became Ready.
- Readiness and liveness endpoints returned successful responses.
- A synthetic payment was created through Blue.
- The same payment was retrieved through Green.
- The active Service selector was switched to Green.
- The same payment remained accessible through the active Service.
- The selector was restored to Blue.
- The payment remained accessible after rollback.

The local Blue and Green images used different tags, but this demonstration did not establish that they contained different application source versions.

### Redis session integration

The application implements Redis-backed Spring sessions.

The Docker Compose and Testcontainers integration covers Redis-backed session behaviour. The local Minikube Blue-Green deployment does not have a shared Kubernetes Redis instance configured.

The session demonstration uses synthetic data only and does not store real customer credentials or payment information in the session.

## 10. AWS K3s and Istio verification evidence

The separate AWS implementation verified:

- K3s and Istio installed on an EC2-hosted cluster.
- Istio Gateway, DestinationRule and VirtualService configured.
- Blue and Green application Deployments running.
- PostgreSQL StatefulSet running with a bound 2 GiB PVC.
- Redis StatefulSet running with a bound 1 GiB PVC.
- Both application colours connected to the shared PostgreSQL and Redis services.
- A Redis-backed session created through Blue and retrieved through Green.
- Session invalidation returned the expected result.
- Application health was accessible through the Istio ingress gateway.
- Configured traffic weights were Blue 90% and Green 10%.
- A 100-request sample returned 88 Blue responses and 12 Green responses.
- All 100 requests succeeded; there were no unknown responses.
- A separate Blue-only rollback test returned 20 Blue responses out of 20 requests.
- The final VirtualService configuration was restored to Blue 90% and Green 10%.

The observed 88/12 distribution is consistent with probabilistic routing at configured 90/10 weights. A finite sample is not expected to match the configured weights exactly.

The AWS Blue and Green colours used different immutable GHCR image digests. The Green `canary-v2` release identity was verified through application information and readiness checks. This validates routing and session continuity across distinct application image releases; it does not establish automated promotion or sustained-load availability.

## 11. Current limitations

The following capabilities remain outstanding:

- Automated Blue-Green deployment orchestration.
- Automated health-based rollback.
- Automated promotion between different application image releases.
- Sustained-load and statistically meaningful availability testing.
- Measured graceful draining of long-running payment requests.
- Multi-node Kubernetes resilience.
- Highly available PostgreSQL and Redis.
- Production TLS and secure session-cookie configuration on the AWS demonstration ingress.
- Production monitoring and alerting integration.

The current AWS environment is a single-node demonstration cluster using K3s local-path persistent storage. It must not be represented as a highly available production environment.

## 12. Acceptance criteria

- [x] Local Blue and Green Deployments created.
- [x] Local shared PostgreSQL storage validated.
- [x] Local payment data retrieved across colours.
- [x] Local manual Service switching and rollback tested.
- [x] Redis-backed application session integration tested.
- [x] AWS Blue and Green Deployments created.
- [x] AWS PostgreSQL and Redis StatefulSets deployed with persistent volumes.
- [x] AWS Redis session sharing across colours tested.
- [x] Istio Gateway and weighted routing configured.
- [x] AWS 90/10 traffic distribution sampled.
- [x] AWS manual Blue-only rollback tested.
- [x] Different immutable application image releases validated across AWS colours.
- [ ] Automated rollback implemented and tested.
- [ ] Sustained-load zero-interruption validation completed.
- [ ] Production multi-node resilience validated.

## AI Assistance and Attribution

AI tools assisted with technical research, documentation drafting,
troubleshooting and review. The learner is responsible for the
design decisions, implementation, execution, validation and
understanding of the work presented here. All implementation
claims are subject to the evidence and limitations documented
in this repository.

## Related documents

- [Pipeline architecture](../01-pipeline-architecture/architecture.md)
- [Stage 8: Deployment and verification](../01-pipeline-architecture/stage-details/stage-08-deployment.md)
- [Canary deployment strategy](canary.md)
- [Rollback specification](../06-rollback-specification/rollback-specification.md)
- [AWS monitoring and automated rollback evidence](../06-aws-deployment/monitoring-and-automated-rollback.md)