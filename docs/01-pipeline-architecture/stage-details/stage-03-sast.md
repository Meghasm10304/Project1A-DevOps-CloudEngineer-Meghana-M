# Stage 3: Static Analysis & SAST

## Purpose
To identify security vulnerabilities and code quality issues in the source code before it is compiled.

## Tool
*   **Semgrep** (Primary)
*   **SonarQube** (Secondary/Quarterly Audit)

## Why This Tool?
Semgrep is lightweight and fast, making it ideal for CI feedback loops. It uses pattern matching to find specific banking-related flaws (e.g., SQL injection, PII handling).

## Specification
*   **Input:** Source Code.
*   **Output:** Security Report (JSON/XML).
*   **Quality Gates:**
    *   0 Critical vulnerabilities.
    *   ≤ 2 High vulnerabilities.
    *   Code Coverage ≥ 80%.
*   **Failure Path:** Pipeline blocked. Jira ticket auto-created for failures.
*   **Duration:** ~2 minutes.