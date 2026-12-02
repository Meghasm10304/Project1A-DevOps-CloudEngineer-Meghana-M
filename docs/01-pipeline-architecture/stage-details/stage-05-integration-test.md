# Stage 5: Integration & Contract Testing

## Purpose
To verify that microservices interact correctly with each other and the database.

## Tool
*   **Pact** (Consumer-Driven Contract Testing)
*   **Docker Compose** (Test Environment)

## Why This Tool?
Pact ensures that changes in one service do not break consumers. Ephemeral namespaces provide isolated test environments.

## Specification
*   **Input:** Docker Image, Test Data.
*   **Output:** Test Report (JUnit XML).
*   **Quality Gates:**
    *   100% Pass Rate.
    *   Contract matches between Consumer and Provider.
*   **Failure Path:** Pipeline fails. Retry logic (max 1 retry). If still failing, notify QA Lead.
*   **Duration:** ~5 minutes.