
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

## SLA
Approximately 1 minute, depending on policy count and evaluation time.

## Audit Evidence
Git SHA, image digest, policy results, signature verification output, compliance mappings, approval records, and workflow run ID.
