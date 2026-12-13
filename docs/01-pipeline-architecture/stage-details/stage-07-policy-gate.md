# Stage 7: Policy & Compliance Gates

## Objective

Evaluate application deployment manifests against security and operational policies, retain structured policy evidence, and ensure that the image-publishing pipeline depends on successful policy evaluation.

The current implementation provides CI policy evaluation. It does not provide live Kubernetes admission enforcement or an authenticated production approval service.

## Tools

| Tool | Purpose |
|---|---|
| Open Policy Agent (OPA) | Evaluate Kubernetes Deployment manifests using policy-as-code |
| Python | Prepare manifests, run policy/evidence tests and generate audit evidence |
| PyYAML | Parse Kubernetes YAML manifests |
| JSON Schema | Validate the generated policy audit evidence |
| Cosign | Sign and verify the published container image in the separate image-publishing job |
| GitHub Actions | Run policy checks, retain evidence and enforce job dependencies |

## Inputs

- Blue and Green Kubernetes Deployment manifests.
- OPA policy files and policy test definitions.
- Python policy evaluator and manifest preparation scripts.
- Policy audit evidence schema.
- Published image digest and Cosign verification identity for the separate publishing workflow.
- Applicable RBI and PCI-DSS control mappings.
- Documented approval and exception requirements.

## Process

1. Check out the repository.
2. Install the pinned Python policy-validation dependencies.
3. Run Python policy and audit-evidence unit tests.
4. Run security report-gate unit tests.
5. Prepare the Blue and Green Deployment manifests for policy evaluation.
6. Validate OPA policy syntax using OPA 1.23.0.
7. Execute OPA policy unit tests.
8. Generate structured policy audit evidence.
9. Validate the generated evidence against JSON Schema Draft 2020-12.
10. Upload the policy audit evidence as a GitHub Actions artifact.
11. Require the policy-gate job to succeed before the `publish-image` job can proceed.

## Quality Gates

- Python policy and audit-evidence tests must pass.
- Security report-gate unit tests must pass.
- Manifest preparation and validation must succeed.
- OPA strict syntax validation must pass.
- OPA policy unit tests must pass.
- Policy audit evidence must be generated and conform to the configured JSON Schema.
- Unresolved mandatory policy violations must not be silently accepted.
- Published image signing and signature verification must succeed in the separate `publish-image` job.
- Policy evaluation and image publication must not be represented as production admission enforcement.
- RBI and PCI-DSS references must be described as control mappings, not certifications.

## Failure Handling

- Policy violation: investigate and correct the relevant manifest or policy input.
- Invalid manifest: correct the YAML or manifest preparation issue.
- OPA syntax or test failure: correct the policy or test before accepting the pipeline.
- Missing or invalid audit evidence: investigate the evidence-generation or schema-validation failure.
- Invalid image signature: fail the image-publishing job's signature verification step.
- Missing compliance documentation: record the gap and do not claim compliance certification.
- Unauthorized or unverified approval: do not represent it as an accepted production approval.

## Retry and Skip Logic

- Retry transient runner, container or policy-engine infrastructure failures only after checking the underlying cause.
- Do not retry confirmed policy violations without correcting the cause.
- Do not skip mandatory policy tests or evidence validation.
- Do not treat a successful local demo-namespace evaluation as proof that production-only policy conditions have passed.
- Do not treat a validated exception record as proof of an authenticated external approval.
- Do not treat successful image signing as proof that Kubernetes admission enforcement is active.

## Output

- OPA policy evaluation results.
- Python policy and security report-gate test results.
- Structured policy audit evidence.
- JSON Schema validation result.
- GitHub Actions policy artifact.
- Separate Cosign image-signing and verification results from the image-publishing job.

## Implementation Status

**Status: CI policy evaluation and audit evidence are implemented. Image signing and verification are implemented separately in the `publish-image` job. Production admission enforcement and authenticated independent approval are not implemented.**

### Verified policy implementation

- OPA version: `1.23.0`.
- Policy definitions are maintained in:
  - `pipeline/policies/rego/novapay.rego`
  - `pipeline/policies/rego/pod_security.rego`
  - `pipeline/policies/rego/resource_thresholds.rego`
- The implemented rules cover:
  - Non-root execution, disabled privilege escalation, prohibition of privileged containers, dropping Linux capabilities and the `RuntimeDefault` seccomp profile.
  - Disabled automatic ServiceAccount token mounting and prohibition of host networking, host PID, host IPC and hostPath volumes.
  - Required CPU and memory requests and limits.
  - Minimum CPU request of 250m and maximum CPU limit of one core.
  - Minimum memory request of 256Mi and maximum memory limit of 768Mi.
  - Required startup, readiness and liveness probes.
  - Approved production image registries and immutable SHA-256 image digests.
- Resource quantity parsing rejects unsupported or invalid CPU and memory quantities.
- The manifest preparation script selects exactly one Deployment from each of the Blue and Green YAML files and generates JSON inputs for policy evaluation.
- The Python policy evaluator invokes OPA 1.23.0, classifies known policy violations and treats unrecognised messages as `UNKNOWN`.
- Exception matching requires an exact match for policy ID, repository, commit SHA, environment, namespace, workload, manifest and subject.
- Exception validation checks timestamp format and UTC offset, requester/approver separation, approval chronology, expiry and maximum duration. Non-waivable policies and unknown violations cannot be waived.
- CI runs Python policy tests, manifest validation, `opa check --strict`, OPA tests, audit evidence generation and JSON Schema validation.
- The audit evidence schema uses JSON Schema Draft 2020-12 and records evaluation status, violations, waived and unresolved violations, exception registry status and execution metadata.
- The inspected local audit evidence records two passing evaluations: `novapay-blue.yaml` and `novapay-green.yaml`, with no recorded violations or exceptions.
- The CI workflow uploads policy audit evidence with a 90-day retention period.

### Image signing and verification

- The `publish-image` job depends on successful completion of `build-test`, `docker-smoke`, `policy-gate` and `sonar-analysis`.
- The job publishes the commit-tagged image to GHCR and records its immutable digest.
- Cosign signs the published image using GitHub Actions OIDC identity.
- The workflow verifies the image signature against the expected GitHub Actions workflow identity and OIDC issuer.
- The workflow generates and signs SLSA provenance using Cosign.
- The workflow verifies the provenance attestation.
- These signing and verification operations are implemented in `publish-image`; they are not steps inside the `policy-gate` job.

### Scope and limitations

- The manifest validator currently evaluates only the Blue and Green Deployment resources. It does not validate every Kubernetes resource in the repository.
- Production registry and immutable image-digest checks are conditional on the namespace not being `novapay-demo`. The local demo evaluations therefore do not prove those production checks have passed.
- The current workflow evaluates manifests in CI. It is not a Kubernetes admission controller and does not enforce policy directly against a live cluster.
- Cosign signing and verification are implemented in the image-publishing job, but the policy evaluator does not independently verify a signature before a live cluster deployment.
- Exception records are validated for requester/approver separation, but the current implementation does not establish authenticated identity or an independent approval system.
- Exception expiry is validated during evaluation; automated expiry notifications and archival are not implemented.
- Protected licence-review approval remains deferred. Four dependencies require manual licence assessment; they are not confirmed licence violations.
- The policy-gate job runs independently in the workflow. The `publish-image` job consumes its success through the `needs` dependency.
- Automated deployment and production Kubernetes admission enforcement are not implemented.
- The documented one-minute SLA is a design target, not an enforced or measured pipeline limit.

## SLA

Design target: approximately 1 minute, depending on policy count and evaluation time. This is not a measured or enforced CI SLA.

## Audit Evidence

Retain the Git SHA, workflow run ID, policy versions, manifest evaluation results, unresolved and waived violations, exception-registry status, JSON Schema validation result and policy artifact reference. Retain image digest, Cosign signature-verification output and provenance-verification output from the separate `publish-image` job.

## AI Assistance and Attribution

AI tools assisted with technical research, documentation drafting,
troubleshooting and review. The learner is responsible for the
design decisions, implementation, execution, validation and
understanding of the work presented here. All implementation
claims are subject to the evidence and limitations documented
in this repository.
