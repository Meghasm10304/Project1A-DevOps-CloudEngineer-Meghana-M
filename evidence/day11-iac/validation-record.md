# Day 11 — Infrastructure as Code Validation Evidence



**Date:** 12 December 2026



## Terraform



- Read-only inventory module created for two existing NovaPay EC2 instances.

- `terraform fmt -check -recursive`: passed.

- `terraform validate`: passed.

- Read-only `terraform plan`: inspected successfully.

- No infrastructure was provisioned or modified.



## Helm



Chart: `pipeline/helm/novapay/`



| Environment | `helm lint` | `helm template` |

|---|---|---|

| dev | PASS | PASS |

| staging | PASS | PASS |

| preprod | PASS | PASS |

| prod | PASS | PASS |



Production rendering also confirmed:



- Redis session namespace: `novapay:prod:sessions`

- `SESSION_COOKIE_SECURE`: `true`



## ArgoCD



- Four Application manifests created for dev, staging, preprod and prod.

- YAML and intended manual-sync configuration checks passed.

- ArgoCD is not installed or synchronized with AWS.

- Private repository authentication has not been demonstrated.



## Outstanding integration checks



- Confirm the shared Redis Service exists in `novapay-data`.

- Review Helm-generated resource names against existing environment resources.

- Reconcile the remaining presentation content checks against the assessment evidence.



## Execution boundaries



All evidence in this record describes local configuration and validation. It does not demonstrate a live Terraform deployment, Helm installation or ArgoCD synchronization on AWS.


## Final evidence validation

- 18-page TRC presentation PDF saved at `evidence/trc-presentation.pdf`.
- PDF structural validation passed and the PDF was visually reviewed.
- 17 source YAML files parsed successfully.
- Helm manifests rendered and parsed successfully for dev, staging, preprod and prod.
- Final validation log: `evidence/day11-iac/final-validation.log`.
- Rendered manifests: `evidence/day11-iac/rendered/`.

The presentation's detailed control mapping and implementation-claim review remain subject to content verification.
