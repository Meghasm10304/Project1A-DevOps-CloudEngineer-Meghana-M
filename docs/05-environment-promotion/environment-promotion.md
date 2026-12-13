# NovaPay Environment Promotion Strategy

## 1. Purpose

This document defines how NovaPay application releases move through four environments:

1. Development (Dev)
2. Staging
3. Pre-Production (Pre-Prod)
4. Production (Prod)

The objective is to promote the same validated application artifact through each environment while applying environment-specific configuration, security controls, testing, and approvals.

This document describes the promotion strategy and its implementation boundaries. Four application environments have been deployed on the AWS K3s cluster. Environment deployment and image promotion are currently manual; the GitHub Actions workflow does not yet automate multi-environment promotion.

## 2. Promotion Principles

- Build once and promote the same immutable artifact.
- Do not rebuild the application separately for each environment.
- Require automated validation before promotion.
- Require appropriate human approval for sensitive environments.
- Apply least-privilege access.
- Keep secrets outside source code and container images.
- Maintain an auditable record of each promotion.
- Provide rollback procedures for unsuccessful releases.
- Keep environment configurations consistent where practical.

## 3. Environment Definitions

| Environment | Purpose | Data | Access | Deployment trigger |
|---|---|---|---|---|
| Development | Developer integration and early testing | Synthetic test data | Developers and CI | Successful development branch CI |
| Staging | Integration, regression, and acceptance testing | Synthetic or masked data | Developers, QA, CI | Approved promotion from Dev |
| Pre-Production | Production-like release validation | Masked or synthetic data | QA, SRE, release manager | Successful staging gates and approval |
| Production | Live payment processing | Authorised production data | Restricted operations and release personnel | Explicit release approval |

Production data must not be copied into lower environments without an approved data-masking and access-control process.

## 4. Promotion Workflow

### 4.1 Development to Staging

Required checks:

- Application build succeeds.
- Unit and integration tests pass.
- Code quality gate passes.
- Container image builds successfully.
- Container security scan completes.
- Software Bill of Materials (SBOM) is generated.
- Deployment configuration passes validation.

Approval: Development or release owner.

### 4.2 Staging to Pre-Production

Required checks:

- Integration and regression tests pass.
- API contract and compatibility checks are completed where applicable.
- Database migration compatibility is reviewed.
- Security and policy checks pass.
- Application health and readiness checks pass.
- Test evidence is recorded.

Approval: QA lead and release manager.

### 4.3 Pre-Production to Production

Required checks:

- Production release artifact is verified against the approved artifact digest.
- Pre-production validation is successful.
- Database migration and rollback plans are reviewed.
- Monitoring and alerting are available.
- Operational runbooks are ready.
- Required change approval is recorded.
- Release window and responsible personnel are confirmed.

Approval: Authorised release manager and production operations owner.

### 4.4 Post-Deployment Validation

After deployment:

- Verify application readiness and liveness.
- Verify database connectivity.
- Execute approved synthetic health checks.
- Check application logs and error rates.
- Monitor latency and availability.
- Confirm the deployed image digest and release version.
- Roll back or initiate incident response if critical checks fail.

## 5. Promotion Gates

A promotion must stop when a mandatory gate fails.

| Gate | Evidence required | Failure action |
|---|---|---|
| Build | Successful build result | Reject artifact |
| Tests | Unit and integration test results | Block promotion |
| Code quality | SonarQube quality gate | Block promotion |
| Container security | Image scan result and documented findings | Review or block according to release policy |
| Policy validation | Successful OPA policy checks | Block promotion |
| Environment validation | Valid configuration and deployment manifests | Reject configuration |
| Approval | Recorded authorised approval | Do not promote |
| Post-deployment checks | Health and smoke-test results | Roll back or investigate |

Security exceptions must be documented, justified, approved, and time-bound. A successful scan job must not be interpreted as proof that an image has zero vulnerabilities.

## 6. Roles and Responsibilities

| Role | Responsibility |
|---|---|
| Developer | Develops changes and resolves build or test failures |
| QA Engineer | Reviews test results and validates release quality |
| CI/CD Identity | Executes authorised automated pipeline operations |
| Release Manager | Coordinates promotion and records release approval |
| Security Team | Reviews security findings and approved exceptions |
| SRE / Operations | Validates operational readiness and monitors deployments |
| Emergency Responder | Coordinates incident response and authorised emergency rollback |

The same person should not independently create, approve, and release a production change where separation of duties is required.

## 7. Configuration Management

Configuration is separated from application code and follows this hierarchy:

1. Base configuration: common application defaults.
2. Environment configuration: Dev, Staging, Pre-Production, or Production overrides.
3. Service configuration: settings specific to an individual service.
4. Runtime secret injection: credentials and sensitive values supplied securely at runtime.

When the same setting is defined at multiple levels, the more specific service or environment configuration takes precedence according to the deployment configuration contract.

Example:

```text
configuration/
  base/
    application.yaml
  environments/
    dev.yaml
    staging.yaml
    preprod.yaml
    prod.yaml
  services/
    payments-api.yaml
```

## 8. Secrets Management

The target design uses a central secrets manager such as HashiCorp Vault or a cloud-native secrets manager.

Expected controls:

- Authenticate workloads using short-lived workload identity or OIDC.
- Avoid long-lived credentials stored in GitHub repository files.
- Grant each environment access only to its own secrets.
- Restrict production secret access to authorised workloads and operators.
- Rotate credentials according to the organisation's rotation policy.
- Record secret access in audit logs.
- Inject secrets at runtime rather than baking them into container images.
- Never print secret values in CI logs.

Illustrative secret references:

| Environment | Example secret reference |
|---|---|
| Dev | `secret/data/novapay/dev/payments-db` |
| Staging | `secret/data/novapay/staging/payments-db` |
| Pre-Production | `secret/data/novapay/preprod/payments-db` |
| Production | `secret/data/novapay/prod/payments-db` |

These are reference paths only. A Vault server and automated secret integration are not currently configured.

## 9. Test Data Management

| Environment | Permitted data |
|---|---|
| Dev | Synthetic data |
| Staging | Synthetic or masked data |
| Pre-Production | Synthetic or approved masked data |
| Production | Authorised live business data |

Controls:

- Use synthetic payment records for development and testing.
- Mask or anonymise sensitive fields before using approved production-derived data outside production.
- Restrict access to test datasets.
- Avoid real customer credentials and payment information in test fixtures.
- Apply retention and deletion policies to test data.
- Do not use production database backups in lower environments without formal approval and masking.

## 10. Promotion Audit Record

Every promotion should record:

- Application name and version.
- Git commit SHA.
- Container image and immutable digest.
- Source and destination environments.
- Pipeline run identifier.
- Test, scan, and policy results.
- Approver identities and approval timestamps.
- Deployment timestamp.
- Post-deployment validation results.
- Rollback decision and reason, if applicable.

This evidence supports traceability, release investigation, and compliance reviews.

## 11. Rollback Strategy

If deployment validation fails:

1. Stop further promotion.
2. Notify the responsible release and operations personnel.
3. Capture logs, deployment status, and relevant pipeline evidence.
4. Restore the last known-good application artifact.
5. Verify application health and database connectivity.
6. Confirm payment API functionality using approved synthetic checks.
7. Record the incident and rollback outcome.

Application rollback does not automatically reverse database schema changes. Database rollback must follow the separately reviewed database migration strategy.

## 12. Current Implementation Status

| Capability | Current status |
|---|---|
| GitHub Actions CI build and tests | Implemented |
| SonarQube quality gate | Implemented |
| OPA policy validation in CI | Implemented |
| Container build, smoke test, and SBOM | Implemented |
| Trivy vulnerability scan and report gate | Implemented; HIGH and CRITICAL findings block CI, while LOW, MEDIUM and UNKNOWN findings are report-only |
| OWASP ZAP API baseline and report gate | Implemented; High-risk findings block CI, while Informational, Low and Medium findings are report-only |
| Security report artifact retention | Implemented; SBOM and Trivy/ZAP reports retained for 30 days |
| Local Minikube Blue-Green demonstration | Implemented and tested |
| Four AWS application environments | Implemented manually on K3s using separate namespaces, Deployments and Services |
| Automated artifact promotion | Not implemented; image digest updates are manual |
| Environment-specific GitHub approval gates | Not implemented |
| Vault or cloud secrets-manager integration | Not implemented; Kubernetes Secrets are provisioned separately |
| Automated production deployment | Not implemented; AWS workloads are managed manually |
| Automated production rollback | Not implemented |

The AWS implementation now provides four application environments: novapay-dev, novapay-staging, novapay-preprod and novapay-prod. Each has its own application Deployment, Service, ResourceQuota, LimitRange, ServiceAccount, namespace-scoped RBAC and environment ConfigMap. The environments use separate PostgreSQL databases and separate Spring Session Redis namespaces on shared data services. Immutable image digests are recorded in the Kubernetes manifests. Promotion between environments remains a manual process; automated CI/CD promotion, protected approvals, central secrets-manager integration and automated rollback are not implemented.

## 13. Acceptance Checklist

- [x] Four deployment environments are defined.
- [x] Environment purpose, data, access, and triggers are documented.
- [x] Promotion criteria are defined for each transition.
- [x] Approval responsibilities are documented.
- [x] Configuration hierarchy is documented.
- [x] Secrets-management approach is documented.
- [x] Test-data handling rules are documented.
- [x] Promotion audit requirements are documented.
- [x] Current implementation gaps are identified.
- [x] Four AWS K3s application environments are deployed and represented by version-controlled manifests.
- [x] Namespace-scoped deployment RBAC and environment resource controls are configured.
- [x] Environment-specific database and Redis session configuration is implemented.
- [ ] Automated multi-environment deployment is implemented.
- [ ] Environment-specific approval gates are configured.
- [ ] Central secrets-manager integration is implemented.

## 14. References

- GitHub Actions Environments: https://docs.github.com/en/actions/concepts/workflows-and-actions/deployment-environments
- Kubernetes Secrets: https://kubernetes.io/docs/concepts/configuration/secret/
- Kubernetes RBAC: https://kubernetes.io/docs/reference/access-authn-authz/rbac/
- HashiCorp Vault documentation: https://developer.hashicorp.com/vault/docs

## AI Assistance and Attribution

AI tools assisted with technical research, documentation drafting,
troubleshooting and review. The learner is responsible for the
design decisions, implementation, execution, validation and
understanding of the work presented here. All implementation
claims are subject to the evidence and limitations documented
in this repository.
