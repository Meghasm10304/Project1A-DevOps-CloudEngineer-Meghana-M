# NovaPay Helm Chart

## Overview

This chart deploys the NovaPay Payments API as a Kubernetes
Deployment and ClusterIP Service.

It provides reusable configuration for four environments:

- Development: values/dev.yaml
- Staging: values/staging.yaml
- Pre-production: values/preprod.yaml
- Production: values/prod.yaml

## Configuration

Environment values define the immutable application image digest,
application environment, Redis session namespace and other
deployment settings.

Database and Redis credentials are read from pre-existing
Kubernetes Secrets. No credentials are stored in this chart.

The chart expects the following prerequisites in each target
namespace:

- ServiceAccount: novapay-deployer
- Image pull Secret: ghcr-pull
- Database Secret: novapay-database-credentials
- Redis Secret: novapay-redis-auth
- Existing database and Redis services

The Redis endpoint currently references the novapay-data namespace.

## Deployment safety

The Deployment uses a rolling update strategy:

- maxSurge: 1
- maxUnavailable: 0

This permits a replacement pod to become available before an
existing pod is removed. The cluster must have sufficient spare
capacity, and readiness probes must succeed.

Each environment currently defaults to one replica. This chart
does not independently guarantee application-level zero downtime.

## Local validation

Run:

    helm lint pipeline/helm/novapay

Render each environment without deploying:

    helm template novapay-dev pipeline/helm/novapay \
      --namespace novapay-dev \
      -f pipeline/helm/novapay/values/dev.yaml

Repeat with staging, preprod and prod values.

## Important integration notes

The chart generates Helm-managed resource names and labels that
differ from the existing novapay-api deployments.

It must not be installed into an existing environment as an
assumed in-place replacement. Review resource naming, service
selectors, database connectivity, secrets and traffic routing
before any future adoption.

The existing environment manifests refer to shared PostgreSQL
and Redis services in novapay-data. The separate Day 4 demo
manifests place data services in novapay-demo. Keep these
configurations distinct.

The chart is a validated deployment template. It has not been
installed or upgraded in the AWS cluster as part of Day 11.

## AI Assistance and Attribution

AI tools assisted with technical research, documentation drafting,
troubleshooting and review. The learner is responsible for the
design decisions, implementation, execution, validation and
understanding of the work presented here. All implementation
claims are subject to the evidence and limitations documented
in this repository.
