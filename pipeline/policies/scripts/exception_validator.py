import argparse
import json
import sys
from datetime import datetime, timedelta, timezone
from pathlib import Path

from jsonschema import Draft202012Validator, FormatChecker


ROOT = Path(__file__).resolve().parents[3]

DEFAULT_EXCEPTIONS = (
    ROOT / "pipeline/policies/exceptions/approved-exceptions.json"
)
DEFAULT_SCHEMA = (
    ROOT / "pipeline/policies/exceptions/exception.schema.json"
)

MAX_DURATION = timedelta(days=7)

# C03 is included in the schema so this business rule can explicitly
# reject it. Privileged-container prevention cannot be waived.
NON_WAIVABLE_POLICIES = {"C03"}


def parse_timestamp(value, field_name):
    try:
        parsed = datetime.fromisoformat(value.replace("Z", "+00:00"))
    except (ValueError, AttributeError):
        raise ValueError(f"{field_name} must be a valid ISO-8601 timestamp")

    if parsed.tzinfo is None or parsed.utcoffset() is None:
        raise ValueError(f"{field_name} must include a UTC offset")

    return parsed.astimezone(timezone.utc)


def validate_business_rules(document, now=None):
    errors = []
    now = now or datetime.now(timezone.utc)

    for index, exception in enumerate(document.get("exceptions", [])):
        prefix = f"exceptions[{index}]"

        policy_id = exception.get("policy_id")
        if policy_id in NON_WAIVABLE_POLICIES:
            errors.append(
                f"{prefix}: policy {policy_id} is non-waivable"
            )

        requester = exception.get("requested_by", "").strip().casefold()
        approver = exception.get("approved_by", "").strip().casefold()

        if requester == approver:
            errors.append(
                f"{prefix}: requester and approver must be different"
            )

        try:
            requested_at = parse_timestamp(
                exception["requested_at"], "requested_at"
            )
            approved_at = parse_timestamp(
                exception["approved_at"], "approved_at"
            )
            expires_at = parse_timestamp(
                exception["expires_at"], "expires_at"
            )
        except (KeyError, ValueError) as error:
            errors.append(f"{prefix}: {error}")
            continue

        if requested_at > approved_at:
            errors.append(
                f"{prefix}: approval cannot precede the request"
            )

        if approved_at > now:
            errors.append(
                f"{prefix}: approval timestamp cannot be in the future"
            )

        if expires_at <= approved_at:
            errors.append(
                f"{prefix}: expiry must be after approval"
            )
        elif expires_at - approved_at > MAX_DURATION:
            errors.append(
                f"{prefix}: exception duration cannot exceed 7 days"
            )

        if expires_at <= now:
            errors.append(
                f"{prefix}: exception has expired"
            )

    return errors


def validate_document(document, schema, now=None):
    schema_errors = sorted(
        Draft202012Validator(
            schema,
            format_checker=FormatChecker()
        ).iter_errors(document),
        key=lambda error: list(error.path)
    )

    if schema_errors:
        return [
            f"Schema validation: {error.message}"
            for error in schema_errors
        ]

    return validate_business_rules(document, now=now)


def main():
    parser = argparse.ArgumentParser(
        description="Validate NovaPay policy exception records."
    )
    parser.add_argument(
        "--exceptions",
        type=Path,
        default=DEFAULT_EXCEPTIONS
    )
    parser.add_argument(
        "--schema",
        type=Path,
        default=DEFAULT_SCHEMA
    )
    args = parser.parse_args()

    try:
        document = json.loads(args.exceptions.read_text(encoding="utf-8"))
        schema = json.loads(args.schema.read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError) as error:
        print(f"ERROR: Cannot read exception data: {error}", file=sys.stderr)
        return 2

    errors = validate_document(document, schema)

    if errors:
        for error in errors:
            print(f"ERROR: {error}")
        print("Exception validation failed.")
        return 1

    print(
        f"PASS: Exception registry is valid "
        f"({len(document['exceptions'])} approved exception(s))."
    )
    return 0


if __name__ == "__main__":
    sys.exit(main())
