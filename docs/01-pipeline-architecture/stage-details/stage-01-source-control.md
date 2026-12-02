# Stage 1: Source Control & Trigger

## Purpose
To ensure that only verified, secure code enters the pipeline.

## Tool
*   **GitHub** (Enterprise)

## Why This Tool?
GitHub provides robust branch protection, GPG signing verification, and webhook integrations essential for triggering automated workflows.

## Specification
*   **Input:** Developer Push to Feature Branch.
*   **Output:** Webhook Event, Pull Request (PR).
*   **Quality Gates:**
    *   All commits must be GPG or SSH signed.
    *   Direct pushes to `main` are blocked.
    *   PR requires at least one approval.
*   **Failure Path:** PR is blocked from merging if signatures are invalid.
*   **Duration:** < 1 minute.