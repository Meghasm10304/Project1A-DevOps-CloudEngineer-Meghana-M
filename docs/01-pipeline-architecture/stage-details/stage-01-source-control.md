
# Stage 1: Source Control & Trigger

## Objective
Ensure that every pipeline execution starts from traceable, reviewed, and authenticated source code.

## Tools
- **Git** for version control and commit signing.
- **GitHub** for repository hosting, pull requests, branch controls, and event generation.
- **GitHub Actions** for receiving repository events and starting the pipeline.

## Tool Selection Rationale
GitHub provides source management, pull-request reviews, repository settings, and Actions triggers in one platform. Git and GitHub support signed commits, but signed-commit verification and enforcement are not currently configured in the inspected workflow. Repository governance controls must be verified independently in GitHub settings.

## Branching Strategy
Target branching strategy:
- `main`: intended protected production-ready branch; protection must be independently verified in GitHub settings.
- `feature/<name>`: application or infrastructure changes; intended to be merged through pull requests.
- `release/<version>`: intended for stabilization and release-candidate fixes.
- `hotfix/<name>`: intended for urgent fixes created from the production release baseline and merged back into maintained branches.
- Version tags use semantic versioning, for example `v1.2.0`, to identify release builds. Automated tag-triggered release processing is not currently configured in the inspected workflow.

## Inputs
- Git commits pushed to feature, release, or hotfix branches.
- Pull-request creation, update, or synchronization events.
- Version tags matching `v*`.

## Trigger Configuration
Target design:
- Start validation on pushes to relevant branches.
- Start validation and review checks when a pull request targets `main` or a release branch.
- Start the release pipeline when a semantic-version tag is pushed.
- In the monorepo, use path filters so application changes trigger application validation and pipeline/infrastructure changes trigger their relevant checks. Changes to shared configuration or workflow files must not be skipped.

Currently verified workflow behavior:
- Push triggers are configured for `main`, `fix/spring-boot-4-security-upgrade`, and `feature/zero-downtime-db-migration`, subject to path filters.
- Pull-request validation targets `main`.
- Manual workflow dispatch is enabled.
- Automated release-tag and release-branch PR triggers are not established by the inspected workflow.

## Quality Gates

Target repository governance requirements:
- Commits should be signed using GPG or SSH, with signatures verified.
- Direct pushes to `main` should be blocked; changes should arrive through approved pull requests.
- At least one approving review should be required before merge.
- Required CI and security status checks should pass before merge.
- Stale approvals should be dismissed when new commits are pushed, where repository settings support this control.
- Release tags should point to approved, reviewed commits.

Implementation limitation:
These governance requirements are not enforced by the inspected workflow YAML. Their actual enforcement must be independently verified in GitHub repository settings.

## Outputs
- Verified commit SHA and branch/tag reference.
- Pull request metadata and review decision.
- GitHub event payload consumed by the CI workflow.
- Pipeline run associated with the triggering commit and event.

## Failure Handling
- Invalid or missing commit signature: reject the commit or block the pull request from merging; the contributor must sign and push a corrected commit.
- Missing approval or failed required check: block merge until the requirement is satisfied.
- Invalid or unexpected tag: stop release processing and require a valid version tag.
- Incorrect path-filter match: correct the workflow filters and rerun validation for the affected commit.

## Retry and Skip Logic
- Repository events are handled by GitHub Actions; transient workflow startup failures may be rerun against the same commit.
- Do not retry policy failures such as invalid signatures, missing approvals, or failed required checks without correcting the cause.
- Skip unrelated monorepo jobs only when path filters establish that their inputs are unchanged. Never skip shared workflow or security configuration validation.

## Implementation Status

- The workflow starts on pushes to `main`, `fix/spring-boot-4-security-upgrade`, and `feature/zero-downtime-db-migration`, subject to path filters; manual dispatch is also enabled.
- Pull-request validation is configured for pull requests targeting `main` only.
- The workflow YAML does not enforce signed commits, branch protection, required reviewers, stale-approval dismissal or direct-push restrictions. Those settings must be checked separately in GitHub repository settings.
- No signed-commit verification step is present in the inspected workflow.

## SLA
Design target: under 1 minute for event detection and workflow initiation. This is an estimate, not a measured or enforced CI SLA.

## Audit Evidence
Retain the commit SHA, author, signature-verification result, branch or tag, pull-request URL, reviewer approvals, required-check results, triggering event, workflow run ID, and timestamps. These records provide traceability from the source change to subsequent pipeline stages.

## Implementation Status and Verified Configuration

**Status:** Partially implemented; repository governance controls remain to be verified.

### Verified configuration
- Repository: GitHub repository `Meghasm10304/Project1A-DevOps-CloudEngineer-Meghana-M`.
- Active working branch at the time of this review: `main`.
- Remote name: `origin`.
- CI orchestration: GitHub Actions.
- The workflow is stored at `.github/workflows/novapay-ci.yml`.

### Controls requiring independent verification
The presence of a Git remote and workflow does not prove that repository governance settings are enforced. The following are target requirements until repository settings and evidence confirm them:
- Protected `main` and release branches.
- Required pull-request reviews and status checks.
- Signed-commit verification and enforcement.
- Dismissal of stale approvals after new commits.
- Restrictions on direct pushes and release-tag creation.

Do not report these controls as enabled based only on this design document.

### Operational evidence
For each run, retain the triggering event, branch or tag, commit SHA, workflow run ID, timestamps and available pull-request review/check evidence. Repository protection settings should be captured separately when verified.

### Current limitation
The active feature branch is used for development and validation. A branch name or successful workflow run alone does not establish that the production branch is protected.

## AI Assistance and Attribution

AI tools assisted with technical research, documentation drafting,
troubleshooting and review. The learner is responsible for the
design decisions, implementation, execution, validation and
understanding of the work presented here. All implementation
claims are subject to the evidence and limitations documented
in this repository.
