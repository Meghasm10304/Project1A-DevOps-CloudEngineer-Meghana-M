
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
