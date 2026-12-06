
# Stage 7: Policy & Compliance Gates

## Objective
Enforce security, deployment, and compliance policies before allowing NovaPay to proceed to deployment.

## Tools
| Tool | Purpose |
|---|---|
| Open Policy Agent (OPA) | Evaluate infrastructure and Kubernetes policies using policy-as-code |
| Cosign | Verify container image signatures |
| GitHub Actions | Automate policy evaluation and enforce pipeline gates |

## Inputs
- Kubernetes manifests and deployment configuration.
- OPA policy files and approved policy definitions.
- Container image reference, digest, and signature.
- Trusted Cosign public key or identity verification configuration.
- Applicable RBI and PCI-DSS control mapping.
- Authorized production approval records.

## Process
1. Evaluate Kubernetes manifests against OPA policies.
2. Verify the container image signature using Cosign.
3. Check security controls such as privileged containers, root access, approved registries, and required resource limits.
4. Map applicable controls to relevant RBI and PCI-DSS requirements.
5. Record policy results and compliance evidence.
6. Require authorized approval for production deployment, maintaining separation of duties.

## Quality Gates
- All mandatory OPA policies must pass.
- Container image signature must be valid and trusted.
- Image digest must match the image being approved for deployment.
- No prohibited Kubernetes configurations, including privileged containers or unauthorized root access.
- Required resource limits and approved registries must be enforced.
- Applicable RBI and PCI-DSS control mappings must be documented as mappings, not claimed certifications.
- Production approval must come from an authorized reviewer who is independent of the change author.
- Policy violations block deployment.

## Failure Handling
- Policy violation: block deployment and correct the configuration.
- Invalid or missing image signature: reject the image.
- Missing compliance evidence: block progression until documented.
- Unauthorized approval: reject the deployment request.

## Retry and Skip Logic
- Retry transient policy-engine or verification-service failures once.
- Do not retry policy violations or invalid signatures without correcting the cause.
- Do not skip mandatory policy or signature verification for release images.
- Do not allow deployment when required approval or compliance evidence is missing.
- Approved exceptions must include documented justification, authorization, and review date.

## Output
- OPA policy evaluation report.
- Cosign image verification result.
- Compliance control mapping.
- Deployment approval and audit records.

## Implementation Status

- OPA 1.23.0 policy validation is implemented in the GitHub Actions `policy-gate` job.
- The job runs Python policy/evidence tests, validates the two NovaPay Deployment manifests, checks Rego syntax, runs OPA tests, generates JSON audit evidence, validates it against JSON Schema Draft 2020-12 and uploads the evidence for 90 days.
- The policy set covers container security context, pod hardening, resource requests/limits, probes and image registry/digest rules, with a demo-namespace exception for the local demonstrator.
- This is CI policy evaluation, not Kubernetes admission control. The manifest validator evaluates the two Deployment manifests, not every Kubernetes resource.
- Cosign signing/verification and authenticated independent production approval are not implemented. Exception records are validated as data; this is not an external identity or approval service.
- The policy job has no dependency on `docker-smoke` or `sonar-analysis`, and no deployment job consumes its result because automated deployment is not implemented.

## SLA
Design target: approximately 1 minute, depending on policy count and evaluation time. This is not a measured or enforced CI SLA.

## Audit Evidence
Git SHA, image digest, policy results, signature verification output, compliance mappings, approval records, and workflow run ID.

## Implementation Status and Verified Configuration

**Status: Partially implemented.**

### Verified implementation
- Open Policy Agent version: `1.23.0`.
- Policy definitions are maintained in:
  - `pipeline/policies/rego/novapay.rego`
  - `pipeline/policies/rego/pod_security.rego`
  - `pipeline/policies/rego/resource_thresholds.rego`
- The implemented rules cover:
  - Non-root execution, disabled privilege escalation, prohibition of privileged containers, dropping all Linux capabilities and the `RuntimeDefault` seccomp profile.
  - Disabled automatic ServiceAccount token mounting and prohibition of host networking, host PID, host IPC and hostPath volumes.
  - Required CPU and memory requests and limits.
  - Minimum CPU request of 250m and maximum CPU limit of one core.
  - Minimum memory request of 256Mi and maximum memory limit of 768Mi.
  - Required startup, readiness and liveness probes.
  - Approved production image registries and immutable SHA-256 image digests.
- Resource quantity parsing rejects unsupported or invalid CPU and memory quantities.
- The manifest preparation script selects exactly one Deployment from each of the Blue and Green YAML files and generates JSON inputs for policy evaluation.
- The Python policy evaluator invokes OPA 1.23.0, classifies known policy violations and treats unrecognized messages as `UNKNOWN`.
- Exception matching requires an exact match for policy ID, repository, commit SHA, environment, namespace, workload, manifest and subject.
- Exception validation checks timestamp format and UTC offset, requester/approver separation, approval chronology, expiry and maximum duration. Non-waivable policies and unknown violations cannot be waived.
- CI runs Python policy tests, manifest validation, `opa check --strict`, OPA tests, audit evidence generation and JSON Schema validation.
- The audit evidence schema uses JSON Schema Draft 2020-12 and records evaluation status, violations, waived and unresolved violations, exception registry status and execution metadata.
- The inspected local audit evidence records two passing evaluations: `novapay-blue.yaml` and `novapay-green.yaml`, with no recorded violations or exceptions.
- The CI workflow uploads policy audit evidence with a 90-day retention period.

### Scope and limitations
- The manifest validator currently evaluates only the Blue and Green Deployment resources. It does not validate every Kubernetes resource in the repository.
- The production registry and immutable image-digest checks are conditional on the namespace not being `novapay-demo`. The local demo evaluations therefore do not prove those production checks have passed.
- The current workflow evaluates manifests in CI. It is not a Kubernetes admission controller and does not enforce policy directly against a live cluster.
- Cosign image signature verification is not implemented.
- Exception records are validated for requester/approver separation, but the current implementation does not establish authenticated identity or an independent approval system.
- Exception expiry is validated during evaluation; automated expiry notifications and archival are not implemented.
- The policy-gate job is separate from the Docker smoke-test job and is not connected to a deployment job that consumes its result.
- The documented one-minute SLA is a design target, not an enforced or measured pipeline limit.

### Evidence and limitations
The local evidence demonstrates successful evaluation of the two demo Deployment manifests and generation of structured audit evidence. It does not establish production admission enforcement, image signature verification, authenticated approval or complete Kubernetes resource coverage.
