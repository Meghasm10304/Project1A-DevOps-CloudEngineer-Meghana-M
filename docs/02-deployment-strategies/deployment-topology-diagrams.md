# NovaPay Deployment Topology Diagrams

## 1. Blue-Green Deployment Topology

Production traffic is routed to the active environment. The inactive environment receives validation traffic before promotion. Both environments use shared session storage and a compatible database.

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
    A[Approval and Health Validation] --> V
    GR --> A