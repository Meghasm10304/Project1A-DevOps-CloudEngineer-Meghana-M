# NovaPay AWS Terraform

## Purpose

This Terraform configuration provides a read-only inventory of the
existing NovaPay AWS EC2 environment.

It deliberately discovers the two existing EC2 instances instead of
provisioning replacement infrastructure.

## Existing infrastructure

| Purpose | Instance ID | Instance type | Region |
|---|---|---|---|
| SonarQube | i-0843a7c9acdf436b9 | m7i-flex.large | ap-south-1 |
| NovaPay Deployment Lab | i-0d0072134c4669715 | m7i-flex.large | ap-south-1 |

## Architecture

- Root Terraform configuration declares the AWS provider and region.
- `modules/novapay` looks up existing EC2 instances using
  `data "aws_instance"`.
- Root outputs expose instance IDs, types, IP addresses, availability
  zones, subnet IDs, key names and security group IDs.
- No EC2, security group, network, storage or Kubernetes resources
  are provisioned or modified by this configuration.

## Directory structure

```text
terraform/
├── .gitignore
├── .terraform.lock.hcl
├── README.md
├── main.tf
├── outputs.tf
├── providers.tf
├── variables.tf
├── versions.tf
└── modules/
    └── novapay/
        ├── main.tf
        ├── outputs.tf
        └── variables.tf
```

## Prerequisites

- Terraform >= 1.5
- AWS provider credentials configured locally
- Read permission for EC2 instance descriptions in ap-south-1

## Validation

Run from this directory:

```bash
terraform init -backend=false
terraform fmt -check -recursive
terraform validate
terraform plan
```

The plan reads the two configured EC2 instances and reports output
values. It should not propose infrastructure resource creation,
updates or deletion.

Do not apply this read-only inventory plan merely to inspect the
environment.

## Safety boundary

This module is an infrastructure inventory and discovery module.
It is not an EC2 provisioning or full infrastructure-management
module.

The existing EC2 instances and their attached resources are managed
outside this Terraform configuration. No Terraform import or
ownership transfer has been performed.

Any future infrastructure-management work must begin with a separate
resource inventory, state strategy, reviewed plan and explicit
approval. Do not create replacement EC2 instances or security groups.

## AI Assistance and Attribution

AI tools assisted with technical research, documentation drafting,
troubleshooting and review. The learner is responsible for the
design decisions, implementation, execution, validation and
understanding of the work presented here. All implementation
claims are subject to the evidence and limitations documented
in this repository.
