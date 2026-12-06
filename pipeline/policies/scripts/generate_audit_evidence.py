import json
import os
import subprocess
import sys
from datetime import datetime, timezone
from pathlib import Path

from policy_evaluator import (
    classify_and_match,
    load_approved_exceptions,
    run_opa,
)

ROOT = Path(__file__).resolve().parents[3]
GENERATED_DIR = ROOT / "pipeline" / "policies" / ".generated"
OUTPUT = ROOT / "pipeline" / "policies" / "evidence" / "policy-audit-evidence.json"
MANIFEST_NAMES = ("novapay-blue", "novapay-green")


def get_commit_sha():
    sha = os.environ.get("GITHUB_SHA")
    if sha:
        return sha.lower()

    result = subprocess.run(
        ["git", "rev-parse", "HEAD"],
        cwd=ROOT,
        capture_output=True,
        text=True,
        check=True,
    )
    return result.stdout.strip().lower()


def evaluate_manifest(name, exceptions, registry_errors, repository, commit_sha):
    manifest_file = f"{name}.yaml"
    manifest_path = GENERATED_DIR / f"{name}.json"
    errors = list(registry_errors)
    raw_violations = []
    waived = []
    unresolved = []
    manifest = {}

    if not manifest_path.is_file():
        errors.append("Generated manifest input is missing.")
    else:
        try:
            manifest = json.loads(manifest_path.read_text(encoding="utf-8"))
            if not isinstance(manifest, dict) or not manifest:
                raise ValueError("Generated manifest must be a non-empty JSON object.")
        except (OSError, json.JSONDecodeError, ValueError) as error:
            errors.append(f"Cannot read generated manifest: {error}")
            manifest = {}

    metadata = manifest.get("metadata", {})
    if not isinstance(metadata, dict):
        errors.append("Generated manifest metadata must be a JSON object.")
        metadata = {}

    namespace = metadata.get("namespace")
    workload = metadata.get("name")

    if not isinstance(namespace, str) or not namespace.strip():
        errors.append("Generated manifest namespace is missing or invalid.")
        namespace = "unknown"

    if not isinstance(workload, str) or not workload.strip():
        errors.append("Generated manifest workload name is missing or invalid.")
        workload = name

    if manifest and not any(
        "Generated manifest" in error or "Cannot read generated manifest" in error
        for error in errors
    ):
        try:
            raw_violations, opa_error = run_opa(name)
            if opa_error:
                errors.append(opa_error)
        except Exception as error:
            errors.append(f"Unexpected OPA evaluation error: {error}")

        context = {
            "repository": repository,
            "commit_sha": commit_sha,
            "environment": "demo",
            "namespace": namespace,
            "workload": workload,
            "manifest": manifest_file,
        }

        waived, unresolved = classify_and_match(
            raw_violations,
            exceptions if not registry_errors else [],
            context,
        )

    status = "passed" if not errors and not unresolved else "failed"

    return {
        "manifest": manifest_file,
        "workload": workload,
        "namespace": namespace,
        "status": status,
        "violations": raw_violations,
        "waived_violations": waived,
        "unresolved_violations": unresolved,
        "errors": errors,
    }


def main():
    repository = os.environ.get("GITHUB_REPOSITORY", "local")
    commit_sha = get_commit_sha()
    exceptions, registry_errors = load_approved_exceptions()

    evaluations = [
        evaluate_manifest(
            name, exceptions, registry_errors, repository, commit_sha
        )
        for name in MANIFEST_NAMES
    ]

    passed = sum(item["status"] == "passed" for item in evaluations)
    failed = len(evaluations) - passed

    evidence = {
        "schema_version": "1.0",
        "generated_at": datetime.now(timezone.utc).isoformat(),
        "repository": repository,
        "commit_sha": commit_sha,
        "workflow_run_id": os.environ.get("GITHUB_RUN_ID", "local"),
        "environment": "demo",
        "policy_engine": {
            "name": "Open Policy Agent",
            "version": "1.23.0",
        },
        "exception_registry": {
            "status": "invalid" if registry_errors else "valid",
            "approved_exception_count": len(exceptions),
            "errors": registry_errors,
        },
        "policy_summary": {
            "total_evaluations": len(evaluations),
            "passed": passed,
            "failed": failed,
            "total_raw_violations": sum(
                len(item["violations"]) for item in evaluations
            ),
            "total_waived_violations": sum(
                len(item["waived_violations"]) for item in evaluations
            ),
            "total_unresolved_violations": sum(
                len(item["unresolved_violations"]) for item in evaluations
            ),
        },
        "evaluations": evaluations,
    }

    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    OUTPUT.write_text(json.dumps(evidence, indent=2) + "\n", encoding="utf-8")

    print(json.dumps(evidence, indent=2))
    print(f"Audit evidence written to: {OUTPUT}")

    if failed:
        print(f"Policy gate failed: {failed} evaluation(s) failed.")
        return 1

    print("Policy gate passed: all manifest evaluations succeeded.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
