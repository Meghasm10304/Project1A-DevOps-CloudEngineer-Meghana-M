# NovaPay Compliance Gate Remediation Catalogue

## 1. Purpose

This catalogue explains how to remediate violations raised by the NovaPay
OPA/Rego policies.

Severity classifications are project-defined engineering priorities.
They are not regulatory severity classifications.

A policy violation must be corrected in the source Kubernetes manifest,
then re-evaluated through the policy gate.

## 2. Severity definitions

| Severity | Meaning | Expected action |
|---|---|---|
| Critical | Directly weakens a major security boundary or permits highly privileged execution | Block deployment; remediate before retry |
| High | Creates significant security, integrity, or operational risk | Block deployment; remediate before retry |
| Medium | Creates resource governance or application reliability risk | Block deployment; correct and re-evaluate |

All current deny rules are blocking rules. Severity does not make a violation
automatically waivable.

## 3. Container security

### C01 – Non-root execution

Policy message:
`Container '<name>' must set securityContext.runAsNonRoot: true`

Severity: High

Risk:
A container running as root has greater potential impact if compromised.

Remediation:
- Set `runAsNonRoot: true`.
- Use an image that supports a non-root user.
- Set a compatible `runAsUser` when the image requires an explicit UID.
- Verify that mounted volumes and application directories are writable by
  the selected user where required.

Example:

    securityContext:
      runAsNonRoot: true
      runAsUser: 10001

### C02 – Privilege escalation

Policy message:
`Container '<name>' must set allowPrivilegeEscalation: false`

Severity: High

Risk:
A process may gain additional privileges through executable or process
behavior that permits privilege escalation.

Remediation:
Set `allowPrivilegeEscalation: false` in the container security context.

Example:

    securityContext:
      allowPrivilegeEscalation: false

### C03 – Privileged container

Policy message:
`Container '<name>' must not run in privileged mode`

Severity: Critical

Risk:
Privileged containers can obtain extensive host-level capabilities and
weaken isolation between the workload and its Kubernetes node.

Remediation:
- Remove `privileged: true`.
- Use a non-privileged container.
- If a specific operation requires a capability, request only the minimum
  required capability and review the design.

Example:

    securityContext:
      privileged: false

### C04 – Linux capabilities

Policy message:
`Container '<name>' must drop ALL Linux capabilities`

Severity: High

Risk:
Unnecessary Linux capabilities increase the permissions available to a
compromised process.

Remediation:
Drop all capabilities. Add an individual capability only after a documented
security review and a corresponding policy change, if permitted.

Example:

    securityContext:
      capabilities:
        drop:
          - ALL

### C05 – Seccomp profile

Policy message:
`Pod must use seccompProfile.type: RuntimeDefault`

Severity: High

Risk:
Without the required seccomp profile, system-call restrictions may not match
the project's container security baseline.

Remediation:
Set the Pod-level seccomp profile to RuntimeDefault.

Example:

    spec:
      securityContext:
        seccompProfile:
          type: RuntimeDefault

## 4. Resource declarations

### R01 – CPU request missing

Policy message:
`Container '<name>' must define a CPU request`

Severity: Medium

Remediation:
Define `resources.requests.cpu` with a valid Kubernetes CPU quantity.

### R02 – Memory request missing

Policy message:
`Container '<name>' must define a memory request`

Severity: Medium

Remediation:
Define `resources.requests.memory` with a valid Kubernetes memory quantity.

### R03 – CPU limit missing

Policy message:
`Container '<name>' must define a CPU limit`

Severity: Medium

Remediation:
Define `resources.limits.cpu` with a valid Kubernetes CPU quantity.

### R04 – Memory limit missing

Policy message:
`Container '<name>' must define a memory limit`

Severity: Medium

Remediation:
Define `resources.limits.memory` with a valid Kubernetes memory quantity.

Example resource declaration:

    resources:
      requests:
        cpu: "250m"
        memory: "256Mi"
      limits:
        cpu: "1000m"
        memory: "768Mi"

Choose actual values using workload measurements and capacity planning.
The example values are NovaPay project guardrails, not universal Kubernetes
recommendations.

## 5. Application health probes

### H01 – Startup probe missing

Policy message:
`Container '<name>' must define a startup probe`

Severity: Medium

Risk:
The workload may not have an explicit mechanism to distinguish application
startup from a failed or unresponsive process.

Remediation:
Configure a startup probe suitable for the application's startup time.

Example:

    startupProbe:
      httpGet:
        path: /actuator/health/liveness
        port: 8080
      periodSeconds: 10
      failureThreshold: 30

### H02 – Readiness probe missing

Policy message:
`Container '<name>' must define a readiness probe`

Severity: High

Risk:
Traffic may be sent to a container before it is ready to serve requests.

Remediation:
Configure a readiness probe that checks whether the application can accept
traffic.

Example:

    readinessProbe:
      httpGet:
        path: /actuator/health/readiness
        port: 8080
      periodSeconds: 10

### H03 – Liveness probe missing

Policy message:
`Container '<name>' must define a liveness probe`

Severity: Medium

Risk:
An unhealthy application process may remain running without Kubernetes
detecting the failure.

Remediation:
Configure a liveness probe to detect an application that needs restarting.

Example:

    livenessProbe:
      httpGet:
        path: /actuator/health/liveness
        port: 8080
      periodSeconds: 20

Probe paths and ports must match the actual application configuration.

## 6. Production image provenance

These checks are exempted for the `novapay-demo` namespace by the current
Rego implementation. They apply to non-demo Deployment inputs.

### I01 – Unapproved image registry

Policy message:
`Container '<name>' uses an image from an unapproved registry`

Severity: High

Remediation:
- Publish the image to an approved GitHub Container Registry or Amazon ECR
  repository.
- Update the Deployment image reference.
- Verify that the repository and registry are trusted.

Accepted registry patterns currently include:
- `ghcr.io/`
- AWS ECR registry hostnames matching the policy expression.

### I02 – Mutable production image reference

Policy message:
`Production container '<name>' must use an immutable sha256 image digest`

Severity: High

Remediation:
- Resolve the image to its SHA-256 digest.
- Pin the Deployment image using `image@sha256:<digest>`.
- Verify that the digest belongs to the intended image.

Example:

    image: ghcr.io/example/novapay@sha256:<verified-digest>

Do not use a mutable tag alone for production deployment.

Digest pinning does not itself verify an image signature. The CI pipeline
signs images with Cosign and verifies their signatures (validated in GitHub
Actions Run #45). Kubernetes admission enforcement of those signatures is not
yet implemented.

## 7. Pod security

### P01 – Automatic ServiceAccount token mounting

Policy message:
`Pod must set automountServiceAccountToken: false`

Severity: High

Remediation:
Set the field in the Pod template specification:

    automountServiceAccountToken: false

If Kubernetes API access is required, design and review the required
ServiceAccount permissions separately.

### P02 – Host networking

Policy message:
`Pod must not use hostNetwork`

Severity: High

Remediation:
Remove `hostNetwork: true`. Use Kubernetes Services and normal Pod
networking for application communication.

### P03 – Host process namespace

Policy message:
`Pod must not use hostPID`

Severity: High

Remediation:
Remove `hostPID: true`. Keep the workload isolated from the node's process
namespace.

### P04 – Host IPC namespace

Policy message:
`Pod must not use hostIPC`

Severity: High

Remediation:
Remove `hostIPC: true`. Use application-level communication mechanisms
instead of sharing the host IPC namespace.

### P05 – HostPath volume

Policy message:
`Pod volume '<name>' must not use hostPath`

Severity: High

Remediation:
- Remove the hostPath volume.
- Use a PersistentVolumeClaim for persistent application data.
- Use an appropriate Kubernetes-managed volume for temporary data.

Example:

    volumes:
      - name: application-data
        persistentVolumeClaim:
          claimName: novapay-data

## 8. Numeric resource thresholds

These thresholds are project-defined guardrails currently enforced by
`resource_thresholds.rego`.

### T01 – CPU request below minimum

Policy message:
`Container '<name>' CPU request must be at least 250m`

Severity: Medium

Remediation:
Set the CPU request to at least `250m`, based on workload requirements.

### T02 – CPU limit above maximum

Policy message:
`Container '<name>' CPU limit must not exceed 1 core`

Severity: Medium

Remediation:
Set the CPU limit to `1000m` or less, after validating application
performance and capacity requirements.

### T03 – Memory request below minimum

Policy message:
`Container '<name>' memory request must be at least 256Mi`

Severity: Medium

Remediation:
Set the memory request to at least `256Mi`, based on measured workload
requirements.

### T04 – Memory limit above maximum

Policy message:
`Container '<name>' memory limit must not exceed 768Mi`

Severity: Medium

Remediation:
Set the memory limit to `768Mi` or less, after testing application memory
consumption and avoiding out-of-memory failures.

### T05 – Invalid CPU request quantity

Policy message:
`Container '<name>' has an unsupported or invalid CPU request quantity`

Severity: Medium

Remediation:
Use a valid CPU quantity supported by the current policy parser, such as
`250m` or `0.5`.

### T06 – Invalid CPU limit quantity

Policy message:
`Container '<name>' has an unsupported or invalid CPU limit quantity`

Severity: Medium

Remediation:
Use a valid CPU quantity supported by the current policy parser, such as
`1000m` or `1`.

### T07 – Invalid memory request quantity

Policy message:
`Container '<name>' has an unsupported or invalid memory request quantity`

Severity: Medium

Remediation:
Use a supported memory quantity such as `256Mi` or `512Mi`.

### T08 – Invalid memory limit quantity

Policy message:
`Container '<name>' has an unsupported or invalid memory limit quantity`

Severity: Medium

Remediation:
Use a supported memory quantity such as `512Mi` or `768Mi`.

Note:
The current Rego quantity parser supports a defined subset of Kubernetes
quantity formats. It is not a complete implementation of the Kubernetes
resource quantity grammar. Unsupported formats must be rejected rather
than assumed to be valid.

## 9. Remediation and re-evaluation procedure

1. Identify the failing manifest, container, and policy message.
2. Locate the relevant Kubernetes Deployment template.
3. Apply the recommended correction.
4. Review the manifest diff to ensure no unrelated changes were introduced.
5. Regenerate the OPA JSON inputs.
6. Run OPA policy tests.
7. Re-evaluate both Blue and Green Deployment manifests.
8. Regenerate and validate audit evidence.
9. Record the corrected commit and policy evaluation result.

A failed security gate must not be bypassed by simply suppressing its output.

## 10. Implementation limitations

- The current policies evaluate Kubernetes Deployments, not every Kubernetes
  resource kind.
- Registry and digest restrictions are exempted for `novapay-demo`.
- The current policy parser supports only a subset of Kubernetes resource
  quantity syntax.
- Policy severity is documented here; severity is not yet emitted as
  structured metadata in audit evidence.
- Remediation is currently documented guidance, not automated manifest
  rewriting.
- A formal request and independent approval workflow is not implemented.
  Expired exceptions are rejected during registry validation, but scheduled
  expiry notifications and archival are not implemented.
- Cosign image signing and signature verification are implemented in CI;
  Kubernetes admission enforcement and production deployment approval are not
  yet implemented.

## AI Assistance and Attribution

AI tools assisted with technical research, documentation drafting,
troubleshooting and review. The learner is responsible for the
design decisions, implementation, execution, validation and
understanding of the work presented here. All implementation
claims are subject to the evidence and limitations documented
in this repository.
