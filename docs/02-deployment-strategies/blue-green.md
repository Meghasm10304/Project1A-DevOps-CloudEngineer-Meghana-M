
# Blue-Green Deployment Runbook

## 1. Purpose and Scope

This document defines the proposed Blue-Green deployment procedure for NovaPay. It complements the main deployment strategy by describing the release sequence, validation checks, traffic switching and rollback actions.

**Implementation status:** Blue-Green application deployment, shared PostgreSQL and manual Service-selector switching are implemented and tested locally on Minikube. Redis-backed HTTP sessions are implemented and integration-tested in the application and local Docker Compose stack. A Redis service for the Minikube Blue-Green environment, Istio routing and production traffic management remain unimplemented.

## 2. Environment Architecture

| Component | Responsibility |
|---|---|
| Blue | Current stable application environment |
| Green | Inactive environment receiving the candidate release |
| Istio Gateway | Entry point for application traffic |
| Istio VirtualService | Controls traffic routing |
| Redis | Shared HTTP session storage; application and Compose integration implemented, Kubernetes deployment not yet implemented |
| PostgreSQL | Durable application and transaction data |

Only one colour normally receives production traffic. Both environments must use compatible database schemas and session formats.

## 3. Preconditions

Before starting a deployment, confirm:

- The candidate image is immutable and its digest is recorded.
- The candidate configuration and required secrets are available.
- Database migrations are backward-compatible with both application versions.
- Redis health and cross-version session compatibility are verified.
- Active and inactive environment versions and pod health are recorded.
- Smoke tests and synthetic payment tests use synthetic data only.
- The deployment blackout calendar and change approval are checked.
- A rollback operator and communication channel are identified.

If a precondition fails, do not begin the traffic switch.

## 4. Release Procedure

1. **Deploy to inactive colour:** Deploy the candidate image to Green while Blue continues serving production traffic.
2. **Verify deployment identity:** Check every Green pod's image digest, configuration version, readiness and dependency connectivity.
3. **Validate behaviour:** Run health checks, smoke tests and a synthetic payment flow. Verify that a session created through Blue can be read through Green.
4. **Approve the switch:** Review test evidence, active version inventory, blackout status and approval record.
5. **Drain and switch:** Stop sending new requests to Blue, allow existing operations to finish or enter a durable recovery state, then update the Istio VirtualService to route new traffic to Green.
6. **Observe:** Check error rate, latency, payment success, pod health, Redis and database connectivity. Keep Blue available as the rollback target until the release is accepted.

Confirm the effective route after the routing change rather than assuming that an API update proves traffic has moved.

## 5. Graceful Draining and Transaction Safety

- Mark old pods unready before termination so they stop receiving new work.
- Allow ordinary in-flight HTTP requests approximately 30–60 seconds to finish.
- Allow payment or settlement work up to 5 minutes where required. Otherwise, move it to a durable queue or recovery mechanism.
- Set and test a termination grace period of at least 5 minutes for the proposed workload.
- Use idempotency keys and durable transaction state.
- Never assume a timed-out payment failed without checking its recorded state.
- Do not reverse committed transactions during an application rollback.
- Redis is configured as the Spring Session store in the application and local Compose stack. Kubernetes cross-colour session continuity is not yet demonstrated. PostgreSQL remains the durable source of truth for financial records.

If an operation cannot finish safely, keep the old workload available or use a verified recovery path. Do not force termination merely to meet a deployment timer.

## 6. Rollback

Trigger rollback for failed smoke tests, critical payment-integrity issues, sustained health-check failures, image or configuration mismatch, or material error and latency regression.

1. Freeze further rollout activity and alert the responsible operator.
2. Restore the VirtualService route to the previous stable colour.
3. Verify effective routing and stable pod readiness.
4. Confirm payment processing and transaction state using synthetic test evidence.
5. Preserve logs, metrics, image digests, configuration versions and change records.
6. Investigate database compatibility separately. Application rollback does not automatically reverse schema changes.

## 7. Evidence to Retain

| Evidence | What it demonstrates |
|---|---|
| Release record | Candidate version, image digest and configuration version |
| Pod inventory | Actual versions and readiness in both colours |
| Test output | Health, smoke, session continuity and synthetic payment checks |
| Routing record | Before and after traffic destinations |
| Drain record | In-flight request and job handling |
| Monitoring snapshot | Error rate, latency, payment success and dependency health |
| Rollback record | Trigger, route restoration and recovery verification |

## 8. Acceptance Checklist

- [ ] Inactive colour deployed without interrupting active traffic.
- [ ] Image digest and configuration verified on every candidate pod.
- [ ] Health, smoke, session continuity and synthetic payment checks passed.
- [ ] Database compatibility and payment recovery controls reviewed.
- [ ] Old colour drained safely before termination.
- [ ] Traffic switch and effective route verified.
- [ ] Stable colour retained for rollback until acceptance.
- [ ] Evidence recorded and architecture status labelled accurately.

## 9. Local Minikube Implementation Evidence

**Test date:** 5 December 2026

The following components were deployed and verified in the local `novapay-demo` Kubernetes namespace:

- PostgreSQL 16 StatefulSet with a bound 1 GiB PersistentVolumeClaim.
- Blue and Green application Deployments, each with one Ready replica.
- Shared PostgreSQL connectivity from both application deployments.
- Application readiness and liveness endpoints returned HTTP 200.
- A synthetic payment was created through Blue and retrieved through Green using the same payment ID.
- The active Kubernetes Service selector was changed from Blue to Green.
- Traffic was switched back to Blue for a rollback test. Retrieving the existing synthetic payment returned HTTP 200 with the original payment data.
- The Service selector was restored to Green and verified.
- Both application deployments and PostgreSQL remained Ready after the tests.
- Kubernetes manifests passed `kubectl apply --dry-run=client`.

**Implementation limitations:**

- Blue uses `novapay/payments-api:local`, while Green uses `novapay/payments-api:green-v2`.
- Green's `green-v2-demo` release identifier was verified through `/actuator/info` via both the preview Service and the main application Service.
- The existing synthetic payment was successfully retrieved through the main Service after Green promotion, confirming shared database continuity.
- The two image artifacts currently contain the same application source code. This demonstrates release-artifact separation, not a functional application-code upgrade.
- Traffic switching and rollback were performed manually by changing the Kubernetes Service selector.
- No Istio VirtualService, Kubernetes Redis deployment, automated rollback policy or canary traffic progression was deployed. Redis-backed application sessions are implemented and tested separately through Docker Compose and Testcontainers.
- Sustained-load testing during traffic switching has not yet been performed. Therefore, production-grade zero-downtime behaviour is not claimed.
- The local test validates application and database continuity using synthetic payment data. It does not establish production or regulatory compliance.


## 10. Minikube Verification Evidence — 8 December 2026

A fresh Blue-Green deployment and rollback test was completed successfully in the novapay-demo namespace.

- Added a wait-for-postgres init container to both Blue and Green deployments.
- Both application deployments completed rollout successfully.
- Both application pods reached 1/1 Ready with zero restarts.
- PostgreSQL remained Running with its persistent storage.
- Blue readiness returned HTTP 200 with database status UP.
- Green readiness returned HTTP 200 with database status UP.
- A synthetic payment was created through Blue with HTTP 201.
- Payment ID: 975a0687-abf2-4b6f-8a8b-22803a5af374
- Green preview retrieved the same payment with HTTP 200.
- The active Service was switched to Green; its endpoint became 10.244.0.7:8080.
- The same payment was retrieved through the active Green Service.
- The Service was rolled back to Blue; its endpoint became 10.244.0.6:8080.
- The same payment remained retrievable after rollback.
- Final Service selector: app=novapay, version=blue.

The test used synthetic payment data only.

Limitations:
- Blue and Green use different image tags but currently contain the same application source code.
- Traffic switching and rollback were performed manually.
- Weighted Canary traffic, Istio routing, automated rollback and sustained-load testing are not implemented.
- Production-grade zero-downtime behaviour is not claimed.


## 11. Redis Session Implementation Evidence — 8 December 2026

The application now uses Spring Session with Redis as its HTTP session store.

Implemented application behaviour:

- `POST /api/v1/demo-session` creates a synthetic HTTP session and stores a generated identifier and creation timestamp.
- `GET /api/v1/demo-session` retrieves the existing session using the session cookie; it returns HTTP 404 when no valid demo session exists.
- `DELETE /api/v1/demo-session` invalidates the session and returns HTTP 204.
- The session cookie is configured as HTTP-only, with SameSite set to `lax`; the Secure flag is environment-configurable.
- The configured session timeout defaults to 30 minutes.
- Docker Compose includes Redis 7 with append-only persistence, a named volume, a health check and health-gated application startup.
- Integration tests use a Redis 7 Testcontainer and verify session creation, retrieval and invalidation. The health integration test also verifies Redis availability.
- `mvn clean verify` passed with 52 unit tests and 17 integration tests; JaCoCo coverage checks passed.

**Boundaries and limitations:**

- The demo session contains no authentication credentials, customer identity or sensitive payment data.
- The Compose configuration uses one Redis instance. It does not provide Redis clustering, replication, failover or high availability.
- Kubernetes Blue and Green deployments have not yet been configured to use a shared Redis service.
- Cross-colour session continuity, Redis failure recovery and production-scale session behaviour have not been validated.
- PostgreSQL remains the durable source of truth for payment records. Redis is used for HTTP session state only.
