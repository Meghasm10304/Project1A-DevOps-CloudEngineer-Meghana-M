# NovaPay Deployment Topology Diagrams

## 1. Blue-Green Deployment

Production traffic goes to the active environment. The inactive environment is validated before promotion.

```mermaid
flowchart TD
    U[Customer Requests] --> G[Istio Gateway]
    G --> V[Istio VirtualService]
    V -->|Production traffic| B[Active Blue Environment]
    V -.->|Validation traffic| GR[Inactive Green Environment]
    B --> R[(Shared Redis Cluster)]
    GR --> R
    B --> D[(Shared Database)]
    GR --> D
    GR --> A[Health Validation and Approval]
    A --> V
```

## 2. Canary Deployment

Canary traffic is gradually increased while the stable version continues serving the remaining production traffic.

```mermaid
flowchart TD
    U[Customer Requests] --> G[Istio Gateway]
    G --> V[Istio VirtualService]
    V -->|Canary percentage| C[Canary Version]
    V -->|Remaining traffic| S[Stable Version]
    C --> M[Prometheus Metrics]
    S --> M
    M --> A[Automated Analysis]
    A -->|Pass| P[Promote to Next Phase]
    A -->|Fail| R[Rollback to Stable]
```

## 3. Canary Traffic Progression

| Phase | Canary Traffic | Stable Traffic | Validation |
|---|---:|---:|---|
| 1 | 1–2% | 98–99% | Initial health and smoke tests |
| 2 | 5–10% | 90–95% | Error rate and latency |
| 3 | 25–50% | 50–75% | Payment success and resource usage |
| 4 | 100% | 0% | Final promotion and monitoring |

The rollout advances only when the current phase passes its health and statistical checks.

## 4. Rollback and Payment Safety

- Route production traffic back to the stable environment when rollback thresholds are breached.
- Keep database schema changes backward-compatible during deployment.
- Use idempotency keys to prevent duplicate payment processing.
- Allow in-progress payment transactions to complete or reach a safe recoverable state.
- Use graceful shutdown and connection draining before terminating old application instances.
- Keep Redis session data available across blue-green and canary versions.

## 5. Important Implementation Note

These diagrams describe the proposed NovaPay deployment architecture. Kubernetes, Istio, and Redis are target components in this design; the diagrams do not claim that these components have already been deployed.

## AI Assistance and Attribution

AI tools assisted with technical research, documentation drafting,
troubleshooting and review. The learner is responsible for the
design decisions, implementation, execution, validation and
understanding of the work presented here. All implementation
claims are subject to the evidence and limitations documented
in this repository.
