# Stage 6: Dynamic Analysis & DAST

## Purpose
To test the running application for runtime vulnerabilities (e.g., XSS, SQLi) in a staging environment.

## Tool
*   **OWASP ZAP** (Zed Attack Proxy)

## Why This Tool?
ZAP is the industry standard for automated DAST. It simulates real-world attacks against the live staging instance.

## Specification
*   **Input:** Deployed Staging Instance URL.
*   **Output:** DAST Scan Report.
*   **Quality Gates:**
    *   0 Critical/High findings from OWASP Top 10.
*   **Failure Path:** Pipeline blocked. Security team notified for manual verification.
*   **Duration:** ~10 minutes.