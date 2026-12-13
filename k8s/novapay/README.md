# NovaPay Local Kubernetes Blue-Green Demo

## 1. Purpose

This directory contains the Kubernetes manifests used to deploy and demonstrate the NovaPay Payments API using a local Minikube cluster.

The demonstration implements two application deployments, Blue and Green, connected to a shared PostgreSQL database.

Traffic is switched through a Kubernetes Service selector.

## 2. Components

| Resource | Purpose |
|---|---|
| `namespace.yaml` | Creates the `novapay-demo` namespace |
| `postgres-config.yaml` | Stores non-sensitive database configuration |
| `postgres.yaml` | Creates PostgreSQL StatefulSet, Service and persistent volume claim |
| `novapay-blue.yaml` | Creates Blue application Deployment and active Service |
| `novapay-green.yaml` | Creates Green application Deployment and preview Service |

The PostgreSQL password is stored in a Kubernetes Secret created separately. Secret values must not be committed to Git.

## 3. Prerequisites

- Docker Desktop
- Minikube
- kubectl
- Local Blue image: novapay/payments-api:local
- Local Green image: novapay/payments-api:green-v2

## 4. Create the Local Environment

Start Minikube, build the separately tagged Green release, and load both images:

```bash
minikube start --driver=docker --cpus=2 --memory=2048 --disk-size=15g

docker build \
  --build-arg GIT_SHA=green-v2-demo \
  -t novapay/payments-api:green-v2 \
  ./app

minikube image load novapay/payments-api:local
minikube image load novapay/payments-api:green-v2
```

Create the namespace and configuration:

```bash
kubectl apply -f k8s/novapay/namespace.yaml
kubectl apply -f k8s/novapay/postgres-config.yaml
```

Create the local demo Secret. Replace the placeholder with a private local password:

```bash
kubectl create secret generic novapay-postgres-secret \
  --namespace=novapay-demo \
  --from-literal=POSTGRES_PASSWORD='<LOCAL_DEMO_PASSWORD>'
```

Deploy PostgreSQL:

```bash
kubectl apply -f k8s/novapay/postgres.yaml
kubectl rollout status statefulset/novapay-postgres -n novapay-demo
```

Deploy Blue and Green:

```bash
kubectl apply -f k8s/novapay/novapay-blue.yaml
kubectl apply -f k8s/novapay/novapay-green.yaml

kubectl rollout status deployment/novapay-blue -n novapay-demo
kubectl rollout status deployment/novapay-green -n novapay-demo
```

## 5. Verify Deployment

```bash
kubectl get deployments,pods,services -n novapay-demo
```

Both application deployments and PostgreSQL should be Ready before proceeding.

## 6. Test Application Health and Payment Persistence

Port-forward the active application Service:

```bash
kubectl port-forward service/novapay 18080:8080 -n novapay-demo
```

In another terminal, check readiness:

```bash
curl.exe http://127.0.0.1:18080/actuator/health/readiness
```

Create a synthetic payment using the documented API and verify that it can be retrieved.

Use synthetic account identifiers and test amounts only.

## 7. Blue-Green Traffic Switching

Promote Green:

```bash
kubectl patch service novapay -n novapay-demo \
  -p '{"spec":{"selector":{"app":"novapay","version":"green"}}}'
```

Verify the active selector:

```bash
kubectl get service novapay -n novapay-demo \
  -o jsonpath='{.spec.selector}{"\n"}'
```

Check the payment through the active Service to confirm shared database persistence.

## 8. Rollback Demonstration

Route traffic back to Blue:

```bash
kubectl patch service novapay -n novapay-demo \
  -p '{"spec":{"selector":{"app":"novapay","version":"blue"}}}'
```

Verify the existing synthetic payment through the active Service.

Restore Green:

```bash
kubectl patch service novapay -n novapay-demo \
  -p '{"spec":{"selector":{"app":"novapay","version":"green"}}}'
```

Verify the final routing and application health:

```bash
kubectl get service novapay -n novapay-demo \
  -o jsonpath='{.spec.selector}{"\n"}'

kubectl get deployments,pods -n novapay-demo
kubectl get endpointslices -n novapay-demo
```

## 9. Demonstrated Results

The local implementation has successfully demonstrated:

- PostgreSQL deployment with persistent storage.
- Blue and Green application deployments.
- Application readiness and liveness checks.
- Shared database connectivity.
- Creation and retrieval of a synthetic payment.
- Green traffic promotion through a Kubernetes Service selector.
- Rollback to Blue and restoration to Green.
- Payment persistence across traffic switches.
- Separate Blue and Green image tags.
- Green v2 release identity verified through `/actuator/info`.
- Main application Service confirmed routing to Green v2.
- Existing synthetic payment retrieved successfully through the main Service after promotion.

## 10. Scope and Limitations

This is a local Kubernetes demonstration, not a production deployment.

- Blue and Green use different image tags and release identifiers, but currently contain the same application source code. This demonstrates release-artifact separation, not a functional application-code upgrade.
- Traffic switching is performed manually through a Kubernetes Service selector.
- Istio, Redis, canary traffic percentages and automated rollback are not implemented in this demo.
- Sustained-load zero-downtime behaviour has not yet been validated.
- Kubernetes Secret values are not encrypted merely because they are base64-encoded. Production deployments require appropriate secret management and access controls.


## 11. Verification Record — 8 December 2026

A fresh Minikube test verified:
- Blue and Green deployments rolled out successfully.
- Both application pods reached Ready with zero restarts.
- Both readiness endpoints returned HTTP 200 with database status UP.
- A synthetic payment created through Blue returned HTTP 201.
- Green preview retrieved the same payment with HTTP 200.
- The active Service was switched to Green and its endpoint was verified.
- The same payment was retrieved through the active Green Service.
- The Service was rolled back to Blue and its endpoint was verified.
- The same payment remained available after rollback.
- Final active Service selector: app=novapay, version=blue.

Test payment ID: 975a0687-abf2-4b6f-8a8b-22803a5af374

Both application deployments now include a wait-for-postgres init container. It waits for PostgreSQL to accept connections before the application container starts.

Weighted Canary traffic and automated rollback remain unimplemented.

## AI Assistance and Attribution

AI tools assisted with technical research, documentation drafting,
troubleshooting and review. The learner is responsible for the
design decisions, implementation, execution, validation and
understanding of the work presented here. All implementation
claims are subject to the evidence and limitations documented
in this repository.
