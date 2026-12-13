# NovaPay Compliance Control Mapping

## 1. Purpose and scope

This document cross-references NovaPay's proposed CI/CD security gates and Kubernetes policy controls with relevant regulatory and industry control objectives.

This is an engineering control mapping, not a compliance assessment, certification, legal interpretation, or claim of regulatory compliance.

The project uses synthetic payment data and a local Kubernetes demonstration. Actual regulatory applicability depends on the institution, systems, data flows, environment, and assessment scope.

**Identifier convention:**
- G1–G6 identify the six compliance gates in `compliance-gate-specification.md`.
- C, P, R, H, and I identifiers refer to Kubernetes policy control families described in `remediation-catalogue.md`.
- These are different identifier sets and must not be used interchangeably.

## 2. Reference frameworks

### RBI

Primary reference for the fictional commercial-bank scenario:

Reserve Bank of India (Commercial Banks – Cybersecurity, Technology: Risk, Resilience and Assurance Framework) Directions, 2026.

Official source:

https://www.rbi.org.in/scripts/BS_ViewMasDirections.aspx?id=13643

Relevant control themes include secure configuration, access control, change and patch management, capacity management, vulnerability management, resilience, and audit trails.

### PCI DSS

Reference: Payment Card Industry Data Security Standard, version 4.0.1.

Official document library:

https://www.pcisecuritystandards.org/document_library/

PCI DSS applicability depends on whether an entity stores, processes, or transmits cardholder or sensitive authentication data, or can affect the security of the cardholder data environment.

This fictional project does not establish PCI DSS applicability or compliance.

## 3. Compliance gate mapping

The following table maps the six compliance gates to relevant control objectives.

| Compliance gate | NovaPay control objective | RBI control themes | PCI DSS relationship |
|---|---|---|---|
| G1 – SAST | Detect application source-code security weaknesses before release | Secure development and application security lifecycle | Supports secure software development; assess Requirement 6 where applicable |
| G2 – DAST | Test the running API for exploitable application weaknesses | Application security testing and vulnerability management | Supports security testing; ZAP does not fulfil the runtime protection objective in Requirement 6.4.2 |
| G3 – Dependency vulnerability and SBOM | Identify vulnerable dependencies and preserve software component inventories | Patch management, vulnerability management, and third-party technology risk | Supports Requirements 6.3.1–6.3.3 where applicable |
| G4 – Licence compliance | Identify prohibited, unknown, or legally reviewable open-source licence expressions | Third-party and technology risk governance | Supports software governance; PCI DSS does not prescribe NovaPay's licence deny-list |
| G5 – Kubernetes policy and workload security | Enforce workload hardening, resource, health-probe, and image-reference rules | Secure configuration, access control, and operational resilience | Supports secure configuration and controlled deployment where applicable |
| G6 – Infrastructure-as-Code and deployment configuration | Detect insecure cloud, infrastructure, network, identity, and deployment configuration | Secure configuration, network management, change management, and resilience | Supports applicable infrastructure and change-control objectives |

## 4. Kubernetes policy control-family mapping

The following identifiers describe policy families, not the six compliance gates.

| Policy family | Example controls | RBI control themes | PCI DSS relationship |
|---|---|---|---|
| C01–C05 – Container security | Non-root execution, no privileged containers, no privilege escalation, drop Linux capabilities | Secure configuration and system hardening | Supports system hardening; assess Requirement 2 where applicable |
| P01–P05 – Pod security | RuntimeDefault seccomp, prohibit host networking/PID/IPC and hostPath, restrict automatic service-account token mounting | Secure configuration and access control | Supports hardening and access restriction; not a standalone PCI requirement |
| R01–R04 – Resource governance | Require CPU and memory requests and limits; enforce configured resource bounds | Capacity management and operational resilience | No direct one-to-one PCI DSS requirement identified |
| H01–H03 – Application reliability | Require startup, readiness, and liveness probes | Resilience, availability, and recovery | Supports operational reliability; no direct one-to-one PCI DSS requirement identified |
| I01–I02 – Image provenance | Approved production registries and immutable SHA-256 image digests | Secure configuration, change management, and vulnerability management | Supports software and change integrity; digest pinning alone does not establish PCI compliance |

Deployment approval, independent release authorization, and audit accountability are separate pipeline-governance objectives. They are not claimed as enforced Kubernetes Rego controls in the current implementation.

## 5. Implementation status and evidence boundaries

### Implemented and evaluated in CI

- Three Rego policy modules cover container security, pod security, and resource thresholds.
- Policy rules also define application probe and production image-reference checks.
- Python tooling prepares Kubernetes Deployment inputs and evaluates OPA results.
- CI evaluates the Blue and Green Deployment manifests from `k8s/novapay/novapay-blue.yaml` and `k8s/novapay/novapay-green.yaml`.
- The evaluated workloads use the `novapay-demo` namespace.
- Exception registry validation and scoped violation classification are integrated.
- JSON audit evidence is generated and validated against its JSON Schema.
- Rego and Python policy tests run in CI.

### Important image-policy limitation

The production registry and immutable-digest checks are deliberately exempted for the `novapay-demo` namespace.

Consequently, the current CI evaluation of the two demo Deployments does **not** demonstrate enforcement of production image provenance rules. The presence of these rules in the Rego source must not be represented as proof that production workloads are currently evaluated against them.

Production image-policy behavior requires separate tests using non-demo namespaces and representative production image references.

### Supply-chain signing evidence

- Cosign image signing and signature verification passed in GitHub Actions Run #45.
- SLSA provenance signing and verification passed in GitHub Actions Run #45.

These CI results provide supply-chain evidence for the tested workflow. They do not mean Kubernetes admission enforcement of image signatures is deployed.

### Not yet implemented

- Independent production deployment approval enforcement.
- Authenticated policy-exception submission and approval workflow.
- Scheduled exception-expiry notifications and archival.
- Kubernetes admission enforcement of image signatures and policy decisions.
- Dedicated Checkov/Terraform scanning in CI.
- Complete RBI or PCI DSS compliance assessment.

The exception validator checks entries in a manually maintained registry. It enforces configured scope and expiry rules, but it is not an authenticated approval system. Expired or pending entries are rejected during validation; no scheduled notification service is implemented.

## 6. Mapping interpretation

- These are control-theme cross-references, not claims that a particular technical gate satisfies an entire regulatory requirement.
- Container and Kubernetes hardening controls support broader security objectives.
- CPU/memory thresholds and health probes are project-defined engineering guardrails, not regulatory thresholds.
- Image digest pinning supports release integrity but does not, by itself, prove an image is secure or trusted.
- A successful OPA evaluation proves only that the evaluated inputs passed the policies that applied to them.
- A successful CI run does not prove regulatory compliance or production admission enforcement.
- Exact clause applicability must be confirmed against authoritative framework text and the actual assessment scope.

## 7. Review and maintenance

Review this mapping when the policies, deployment architecture, regulatory references, or project scope change.

Any future production implementation must validate applicable regulatory requirements with the responsible compliance and security teams.

## AI Assistance and Attribution

AI tools assisted with technical research, documentation drafting,
troubleshooting and review. The learner is responsible for the
design decisions, implementation, execution, validation and
understanding of the work presented here. All implementation
claims are subject to the evidence and limitations documented
in this repository.
