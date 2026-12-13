# NovaPay AWS Environment Deployment

This directory contains Day 7 (D5) Kubernetes manifests for the AWS K3s
environment-promotion implementation.

## Environments

- novapay-dev
- novapay-staging
- novapay-preprod
- novapay-prod

The original Day 4 Blue-Green/Istio demonstration remains separate in
the novapay-demo namespace. These manifests must not replace it.

## Architecture

Each application environment has its own namespace, API Deployment,
ClusterIP Service, ResourceQuota, LimitRange, ServiceAccount, namespace-
scoped RBAC, ConfigMap, and separately provisioned credentials.

The deployer Role does not grant access to Secrets or cluster-wide
resources.

PostgreSQL and Redis are shared data services in the novapay-data
namespace.

PostgreSQL uses separate databases:

- novapay_dev
- novapay_staging
- novapay_preprod
- novapay_prod

Applications connect through:

novapay-postgres.novapay-data.svc.cluster.local:5432

Redis is one shared server. Spring Session uses separate logical
namespaces:

- novapay:dev:sessions
- novapay:staging:sessions
- novapay:preprod:sessions
- novapay:prod:sessions

This is logical session separation, not four separate Redis servers.

## Files

| File | Purpose |
|---|---|
| namespaces.yaml | Four application namespaces |
| environment-resources.yaml | Quotas, limits, ServiceAccounts, RBAC and ConfigMaps |
| applications.yaml | Four application Deployments and Services |

## Prerequisites

Before deploying workloads, verify:

1. AWS K3s is healthy.
2. The novapay-data namespace and shared PostgreSQL and Redis services exist.
3. The four application namespaces exist.
4. Each application namespace has the ghcr-pull image pull Secret.
5. Each namespace has novapay-database-credentials with DB_URL,
   DB_USERNAME and DB_PASSWORD keys.
6. Each namespace has novapay-redis-auth with a REDIS_PASSWORD key.
7. The referenced GHCR image digests are accessible.

Secrets are intentionally excluded from Git. Provision them securely
on the cluster. Never commit credentials, tokens or encoded Secret data.

The database URL follows this pattern:

jdbc:postgresql://novapay-postgres.novapay-data.svc.cluster.local:5432/novapay_<environment>

## Deployment order

These are instructions for the AWS K3s administrative context only.
Do not run them against Minikube.

First verify the active context and cluster:

kubectl config current-context
kubectl cluster-info

Then review the manifests and prerequisites before applying:

kubectl apply -f k8s/aws/environments/namespaces.yaml
kubectl apply -f k8s/aws/environments/environment-resources.yaml

# Provision or verify the required Secrets separately.

kubectl apply -f k8s/aws/environments/applications.yaml

The AWS environments already exist according to the implementation
work. Review the live AWS resources before applying these manifests.
Do not apply them blindly or use them to replace the Day 4 demo.

## Verification

Check namespaces:

kubectl get namespaces

Check policies and deployment identity:

kubectl get resourcequota,limitrange,serviceaccount -n novapay-dev
kubectl get role,rolebinding -n novapay-dev

Check workloads in each environment:

kubectl get deployments,pods,services -n novapay-dev
kubectl get deployments,pods,services -n novapay-staging
kubectl get deployments,pods,services -n novapay-preprod
kubectl get deployments,pods,services -n novapay-prod

## Image promotion

The manifests record the image digests currently assigned to each
environment. Dev references a newer digest than Staging, Preprod and
Prod.

Promotion currently means manually selecting a previously validated
immutable image digest and updating the target environment Deployment.
The same artifact should move through the environments rather than
being rebuilt independently.

Verify tests, image identity, rollout health and required approvals
before promoting to the next environment.

CI/CD-driven promotion and approval enforcement are not implemented.

## Security and operational notes

- Secrets are provisioned separately and are not committed.
- Deployment RBAC is namespace-scoped and excludes Secret access.
- Application ServiceAccount token automount is disabled.
- Containers run as non-root and drop Linux capabilities.
- Resource requests, limits, health probes and graceful termination
  are configured.
- SESSION_COOKIE_SECURE=false is for the current HTTP demonstration
  only. Production must use HTTPS/TLS and secure cookies.
- Shared PostgreSQL and Redis are a demonstration topology. Production
  needs appropriate availability, backups, recovery and isolation.
- The current local-path storage configuration is not a production
  multi-node disaster-recovery design.

## Implementation boundaries

Implemented and represented by the AWS environment setup:

- Four application environments
- Environment-specific PostgreSQL databases
- Separate Redis session namespaces
- Namespace resource controls and deployment RBAC
- Environment configuration and separately provisioned Secrets
- Immutable image references and health probes

Not yet automated or enforced:

- CI/CD environment promotion
- Protected environment approval gates
- Automated promotion policy checks
- Vault or AWS Secrets Manager integration
- Automated production rollback
- Production-grade highly available data services and storage

These limitations are documented intentionally. A configuration example
or manual process does not imply automation.

## AI Assistance and Attribution

AI tools assisted with technical research, documentation drafting,
troubleshooting and review. The learner is responsible for the
design decisions, implementation, execution, validation and
understanding of the work presented here. All implementation
claims are subject to the evidence and limitations documented
in this repository.
