import json
import re
from datetime import datetime, timezone
from pathlib import Path

from exception_validator import (
    NON_WAIVABLE_POLICIES,
    validate_document,
)

ROOT = Path(__file__).resolve().parents[3]
EXCEPTIONS_PATH = ROOT / "pipeline/policies/exceptions/approved-exceptions.json"
EXCEPTION_SCHEMA_PATH = ROOT / "pipeline/policies/exceptions/exception.schema.json"


# Explicit OPA message patterns. Unknown messages are never waivable.
POLICY_PATTERNS = [
    ("C01", re.compile(r"^Container '([^']+)' must set securityContext\.runAsNonRoot: true$"), "container"),
    ("C02", re.compile(r"^Container '([^']+)' must set allowPrivilegeEscalation: false$"), "container"),
    ("C03", re.compile(r"^Container '([^']+)' must not run in privileged mode$"), "container"),
    ("C04", re.compile(r"^Container '([^']+)' must drop ALL Linux capabilities$"), "container"),
    ("C05", re.compile(r"^Pod must use seccompProfile\.type: RuntimeDefault$"), "pod"),

    ("R01", re.compile(r"^Container '([^']+)' must define a CPU request$"), "container"),
    ("R02", re.compile(r"^Container '([^']+)' must define a memory request$"), "container"),
    ("R03", re.compile(r"^Container '([^']+)' must define a CPU limit$"), "container"),
    ("R04", re.compile(r"^Container '([^']+)' must define a memory limit$"), "container"),

    ("H01", re.compile(r"^Container '([^']+)' must define a startup probe$"), "container"),
    ("H02", re.compile(r"^Container '([^']+)' must define a readiness probe$"), "container"),
    ("H03", re.compile(r"^Container '([^']+)' must define a liveness probe$"), "container"),

    ("I01", re.compile(r"^Container '([^']+)' uses an image from an unapproved registry$"), "container"),
    ("I02", re.compile(r"^Production container '([^']+)' must use an immutable sha256 image digest$"), "container"),

    ("P01", re.compile(r"^Pod must set automountServiceAccountToken: false$"), "pod"),
    ("P02", re.compile(r"^Pod must not use hostNetwork$"), "pod"),
    ("P03", re.compile(r"^Pod must not use hostPID$"), "pod"),
    ("P04", re.compile(r"^Pod must not use hostIPC$"), "pod"),
    ("P05", re.compile(r"^Pod volume '([^']+)' must not use hostPath$"), "volume"),

    ("T01", re.compile(r"^Container '([^']+)' CPU request must be at least 250m$"), "container"),
    ("T02", re.compile(r"^Container '([^']+)' CPU limit must not exceed 1 core$"), "container"),
    ("T03", re.compile(r"^Container '([^']+)' memory request must be at least 256Mi$"), "container"),
    ("T04", re.compile(r"^Container '([^']+)' memory limit must not exceed 768Mi$"), "container"),
    ("T05", re.compile(r"^Container '([^']+)' has an unsupported or invalid CPU request quantity$"), "container"),
    ("T06", re.compile(r"^Container '([^']+)' has an unsupported or invalid CPU limit quantity$"), "container"),
    ("T07", re.compile(r"^Container '([^']+)' has an unsupported or invalid memory request quantity$"), "container"),
    ("T08", re.compile(r"^Container '([^']+)' has an unsupported or invalid memory limit quantity$"), "container"),
]


def classify_violation(message):
    """Return policy ID and exact subject, or UNKNOWN for unrecognized text."""
    for policy_id, pattern, subject_type in POLICY_PATTERNS:
        match = pattern.fullmatch(message)
        if not match:
            continue

        if subject_type == "pod":
            subject = "pod"
        else:
            subject = f"{subject_type}:{match.group(1)}"

        return {
            "policy_id": policy_id,
            "subject": subject,
            "message": message,
        }

    return {
        "policy_id": "UNKNOWN",
        "subject": "unknown",
        "message": message,
    }


def exception_matches(exception, context, violation):
    """Require an exact match on policy ID and every scope field."""
    if not all(isinstance(item, dict) for item in (exception, context, violation)):
        return False

    policy_id = violation.get("policy_id")
    if not isinstance(policy_id, str):
        return False

    if policy_id in NON_WAIVABLE_POLICIES or policy_id == "UNKNOWN":
        return False

    if exception.get("status") != "approved":
        return False

    if exception.get("policy_id") != policy_id:
        return False

    required_context_fields = (
        "repository",
        "commit_sha",
        "environment",
        "namespace",
        "workload",
        "manifest",
    )
    if any(field not in context for field in required_context_fields):
        return False

    subject = violation.get("subject")
    if not isinstance(subject, str) or not subject:
        return False

    expected_scope = {
        "repository": context["repository"],
        "commit_sha": context["commit_sha"],
        "environment": context["environment"],
        "namespace": context["namespace"],
        "workload": context["workload"],
        "manifest": context["manifest"],
        "subject": subject,
    }

    return exception.get("scope") == expected_scope


def classify_and_match(violations, exceptions, context):
    waived = []
    unresolved = []

    for raw_message in violations:
        violation = classify_violation(str(raw_message))

        matches = [
            exception
            for exception in exceptions
            if exception_matches(exception, context, violation)
        ]

        if len(matches) == 1:
            waived.append({
                **violation,
                "exception_id": matches[0]["request_id"],
            })
        elif len(matches) > 1:
            unresolved.append({
                **violation,
                "reason": "Multiple approved exceptions match this violation.",
            })
        else:
            reason = (
                "Policy is non-waivable."
                if violation["policy_id"] in NON_WAIVABLE_POLICIES
                else "No exact approved exception matches this violation."
            )
            unresolved.append({
                **violation,
                "reason": reason,
            })

    return waived, unresolved


def utc_now():
    return datetime.now(timezone.utc)


def load_approved_exceptions(now=None):
    """Load only a fully valid exception registry; never use partial records."""
    try:
        document = json.loads(
            EXCEPTIONS_PATH.read_text(encoding="utf-8")
        )
        schema = json.loads(
            EXCEPTION_SCHEMA_PATH.read_text(encoding="utf-8")
        )
    except (OSError, json.JSONDecodeError) as error:
        return [], [f"Cannot load exception registry: {error}"]

    errors = validate_document(document, schema, now=now)

    if errors:
        return [], errors

    return document["exceptions"], []


def run_opa(manifest_name):
    """Run OPA against one generated manifest and return raw violations."""
    import os
    import subprocess

    generated_dir = ROOT / "pipeline/policies/.generated"
    manifest_path = generated_dir / f"{manifest_name}.json"

    if not manifest_path.is_file():
        return [], "Generated manifest input is missing."

    workspace = Path(
        os.environ.get("GITHUB_WORKSPACE", str(ROOT))
    ).resolve().as_posix()

    command = [
        "docker", "run", "--rm",
        "-v", f"{workspace}:/workspace",
        "-w", "/workspace",
        "openpolicyagent/opa:1.23.0",
        "eval", "--format", "json",
        "--data", "pipeline/policies/rego",
        "--input", f"pipeline/policies/.generated/{manifest_name}.json",
        "data.main.deny",
    ]

    try:
        result = subprocess.run(
            command,
            cwd=ROOT,
            capture_output=True,
            text=True,
            timeout=120,
        )
    except FileNotFoundError:
        return [], "Docker executable was not found."
    except subprocess.TimeoutExpired:
        return [], "OPA evaluation exceeded the 120-second timeout."
    except OSError as error:
        return [], f"Could not execute Docker/OPA: {error}"

    if result.returncode != 0:
        return [], result.stderr.strip() or "OPA evaluation failed."

    try:
        response = json.loads(result.stdout)
        violations = response["result"][0]["expressions"][0]["value"]
        if not isinstance(violations, list):
            raise ValueError("OPA deny result is not a list.")
        return [str(item) for item in violations], None
    except (json.JSONDecodeError, KeyError, IndexError, TypeError, ValueError):
        return [], "Could not parse the OPA evaluation response."
