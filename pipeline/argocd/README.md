# NovaPay ArgoCD Applications

## Purpose

This directory contains four ArgoCD Application manifests for the
NovaPay Helm chart:

- `novapay-dev.yaml`
- `novapay-staging.yaml`
- `novapay-preprod.yaml`
- `novapay-prod.yaml`

Each Application references the Helm chart at
`pipeline/helm/novapay` and selects its corresponding environment
values file.

## Deployment mapping

| Application | Destination namespace | Helm values |
|---|---|---|
| novapay-dev | novapay-dev | values/dev.yaml |
| novapay-staging | novapay-staging | values/staging.yaml |
| novapay-preprod | novapay-preprod | values/preprod.yaml |
| novapay-prod | novapay-prod | values/prod.yaml |

## Prerequisites

Before using these manifests:

1. Install and configure ArgoCD in the target Kubernetes cluster.
2. Configure access to the private GitHub repository using
   ArgoCD repository credentials.
3. Store credentials securely outside Git. Never commit PATs,
   passwords, or Kubernetes secrets containing credentials.
4. Confirm that the destination namespaces already exist.
5. Review the rendered Helm output and obtain the required
   environment deployment approvals.

## Synchronization and safety

These manifests intentionally omit `syncPolicy`.

Consequently, automated synchronization, pruning, and self-healing
are not enabled by these definitions. Synchronization requires an
explicit operator action through ArgoCD.

Do not apply these manifests to an existing environment without
reviewing the resources they would create or manage. The Helm chart
uses its own resource naming and labels and may create resources
alongside existing deployments rather than adopt them.

## Current implementation status

These are repository configuration artifacts. Their creation does
not establish that ArgoCD is installed, that the private repository
is connected, or that any Application has been synchronized.

No live AWS ArgoCD deployment is performed by this repository work.

## AI Assistance and Attribution

AI tools assisted with technical research, documentation drafting,
troubleshooting and review. The learner is responsible for the
design decisions, implementation, execution, validation and
understanding of the work presented here. All implementation
claims are subject to the evidence and limitations documented
in this repository.
