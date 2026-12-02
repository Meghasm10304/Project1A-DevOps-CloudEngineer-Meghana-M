# Stage 2: Build & Compilation

## Purpose
To compile the application and create a reproducible, signed Docker artifact.

## Tool
*   **GitHub Actions** (CI Engine)
*   **Docker** (Containerization)

## Why This Tool?
Multi-stage Docker builds reduce image size and attack surface. Signing with Cosign ensures supply chain security.

## Specification
*   **Input:** Source Code from Git.
*   **Output:** Docker Image (Tagged with Git SHA + SemVer).
*   **Quality Gates:**
    *   Build must succeed.
    *   Image must be pushed to Registry (e.g., GitHub Container Registry).
    *   Image must be signed using Cosign.
*   **Failure Path:** Build fails; logs available in GitHub Actions UI; developer notified.
*   **Duration:** ~5 minutes.