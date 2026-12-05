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
- Local NovaPay application image: `novapay/payments-api:local`

## 4. Create the Local Environment

Start Minikube and load the application image:

```bash
minikube start --driver=docker --cpus=2 --memory=2048 --disk-size=15g
minikube image load novapay/payments-api:local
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

## 10. Scope and Limitations

This is a local Kubernetes demonstration, not a production deployment.

- Blue and Green currently use the same application image and release metadata.
- Traffic switching is performed manually through a Kubernetes Service selector.
- Istio, Redis, canary traffic percentages and automated rollback are not implemented in this demo.
- Sustained-load zero-downtime behaviour has not yet been validated.
- Kubernetes Secret values are not encrypted merely because they are base64-encoded. Production deployments require appropriate secret management and access controls.
