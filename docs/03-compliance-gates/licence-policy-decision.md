# NovaPay Dependency Licence Policy – Decision Record

## 1. Background

As part of the NovaPay CI/CD security enforcement implementation, dependency licence analysis was introduced using a CycloneDX Software Bill of Materials (SBOM).

The pipeline successfully completed the Maven build, unit tests, Pact contract tests, integration tests and SBOM generation.

The initial licence policy gate identified four dependencies with licence metadata requiring additional review.

## 2. Pipeline Findings

The following dependencies were identified:

| Dependency | Reported licence metadata | Classification |
|---|---|---|
| logback-classic 1.5.38 | EPL-2.0; LGPL-2.1-only | REVIEW |
| logback-core 1.5.38 | EPL-2.0; LGPL-2.1-only | REVIEW |
| jakarta.annotation-api 3.0.0 | EPL-2.0; GPL-2.0-with-classpath-exception | REVIEW |
| jakarta.transaction-api 2.0.1 | EPL-2.0; GPL-2.0-with-classpath-exception | REVIEW |

These findings indicate that the reported licence metadata requires human assessment. They are not confirmed licence violations.

## 3. Policy Decision

The licence validator distinguishes three outcomes:

- **BLOCK:** Known prohibited licence identifiers, including GPL-only, AGPL and SSPL.
- **REVIEW:** Ambiguous, dual-licensed, exception-based or incomplete licence metadata.
- **PASS:** Recognised permissive licences.

Prohibited findings fail the automated policy check. Review-required findings are reported separately and do not fail unrelated CI activities when they are the only findings.

Review findings must not be silently ignored, automatically treated as approved or represented as legal clearance.

## 4. Implemented Controls

The following capabilities are implemented:

1. CycloneDX dependency SBOM generation.
2. Automated licence metadata classification.
3. Blocking of configured prohibited licence identifiers.
4. Separate reporting of review-required findings.
5. CLI handling that distinguishes blocking findings from review-only findings.
6. Automated regression tests for review-only, prohibited and invalid SBOM scenarios.

The security test suite currently passes 27 tests.

## 5. Approval Gate – Deferred

A protected GitHub Environment approval before image publishing was considered but is not being implemented in this project.

The reasons are:

- The GitHub repository must remain private.
- The current GitHub Free plan does not provide the required protected deployment-review functionality for this private repository.
- Purchasing a paid GitHub plan is outside the available project resources.
- Making the repository public is not an acceptable alternative.

Therefore, no protected licence-review approval gate is configured, and image publishing does not currently depend on an authenticated licence-review approval.

This is a documented implementation limitation, not a completed approval control.

## 6. Risk and Operational Limitation

The four review findings remain unresolved and require manual assessment of the applicable licence terms, exceptions and dependency usage.

The findings must not be described as confirmed violations or as legally approved dependencies.

The current automated policy can block configured prohibited identifiers and report review-required metadata, but it does not provide independent legal review or authenticated approval evidence.

Any release decision involving unresolved review findings remains subject to review outside the automated protected-publishing workflow.

## 7. Decision Rationale

The selected implementation provides useful software supply-chain visibility and automated enforcement without incorrectly treating ambiguous metadata as a confirmed violation.

The project explicitly distinguishes implemented automated checks from deferred governance controls.

No review-required dependency is silently whitelisted, and no protected approval capability is claimed.

## 8. Implementation Status

| Capability | Status |
|---|---|
| CycloneDX SBOM generation | Implemented |
| Prohibited licence detection and blocking | Implemented |
| Review-required licence detection | Implemented |
| Separate review reporting | Implemented |
| CLI regression tests | Implemented; 27 security tests pass |
| Manual assessment of the four findings | Outstanding |
| Protected GitHub Environment approval | Deferred; not implemented |
| Protected publishing dependency on licence approval | Not implemented |

## 9. Evidence

- GitHub Actions run: 47878157244
- Commit: 9d28ce2
- Dependency SBOM: `app/target/novapay-dependencies.json`
- Licence validator: `pipeline/security/scripts/report_gate.py`
- Licence policy tests: `pipeline/security/tests/test_report_gate.py`
- Current security test result: 27 tests passed

## AI Assistance and Attribution

AI tools assisted with technical research, documentation drafting,
troubleshooting and review. The learner is responsible for the
design decisions, implementation, execution, validation and
understanding of the work presented here. All implementation
claims are subject to the evidence and limitations documented
in this repository.
