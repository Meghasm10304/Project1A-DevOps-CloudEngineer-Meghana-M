import copy
import json
import sys
import unittest
from datetime import datetime, timezone
from pathlib import Path

SCRIPT_DIR = Path(__file__).resolve().parents[1] / "scripts"
sys.path.insert(0, str(SCRIPT_DIR))

from exception_validator import validate_document


ROOT = Path(__file__).resolve().parents[3]
SCHEMA_PATH = (
    ROOT / "pipeline/policies/exceptions/exception.schema.json"
)

NOW = datetime(2026, 12, 6, 12, 0, tzinfo=timezone.utc)

VALID_EXCEPTION = {
    "request_id": "EX-NOVAPAY-0001",
    "policy_id": "R01",
    "status": "approved",
    "requested_by": "developer@example.com",
    "approved_by": "security-reviewer@example.com",
    "justification": (
        "Temporary resource configuration exception for a documented "
        "demo workload while measured capacity requirements are reviewed."
    ),
    "requested_at": "2026-12-06T09:00:00Z",
    "approved_at": "2026-12-06T10:00:00Z",
    "expires_at": "2026-12-10T10:00:00Z",
    "scope": {
        "repository": "Meghasm10304/Project1A-DevOps-CloudEngineer-Meghana-M",
        "commit_sha": "8e7f3697de807faac318a0a0d9425051d7082bf2",
        "environment": "demo",
        "namespace": "novapay-demo",
        "workload": "novapay-blue",
        "manifest": "novapay-blue.yaml",
        "subject": "container:novapay"
    }
}


class ExceptionValidatorTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.schema = json.loads(
            SCHEMA_PATH.read_text(encoding="utf-8")
        )

    def document_with(self, exception):
        return {
            "schema_version": "1.0",
            "exceptions": [copy.deepcopy(exception)]
        }

    def test_empty_registry_passes(self):
        document = {
            "schema_version": "1.0",
            "exceptions": []
        }
        self.assertEqual(
            validate_document(document, self.schema, NOW), []
        )

    def test_valid_approved_exception_passes(self):
        errors = validate_document(
            self.document_with(VALID_EXCEPTION),
            self.schema,
            NOW
        )
        self.assertEqual(errors, [])

    def test_self_approval_is_rejected(self):
        exception = copy.deepcopy(VALID_EXCEPTION)
        exception["approved_by"] = exception["requested_by"]

        errors = validate_document(
            self.document_with(exception), self.schema, NOW
        )
        self.assertTrue(any("must be different" in e for e in errors))

    def test_expired_exception_is_rejected(self):
        exception = copy.deepcopy(VALID_EXCEPTION)
        exception["expires_at"] = "2026-12-05T10:00:00Z"

        errors = validate_document(
            self.document_with(exception), self.schema, NOW
        )
        self.assertTrue(any("has expired" in e for e in errors))

    def test_duration_over_seven_days_is_rejected(self):
        exception = copy.deepcopy(VALID_EXCEPTION)
        exception["expires_at"] = "2026-12-14T10:00:00Z"

        errors = validate_document(
            self.document_with(exception), self.schema, NOW
        )
        self.assertTrue(any("cannot exceed 7 days" in e for e in errors))

    def test_future_approval_is_rejected(self):
        exception = copy.deepcopy(VALID_EXCEPTION)
        exception["approved_at"] = "2026-12-07T10:00:00Z"

        errors = validate_document(
            self.document_with(exception), self.schema, NOW
        )
        self.assertTrue(any("cannot be in the future" in e for e in errors))

    def test_request_after_approval_is_rejected(self):
        exception = copy.deepcopy(VALID_EXCEPTION)
        exception["requested_at"] = "2026-12-06T11:00:00Z"

        errors = validate_document(
            self.document_with(exception), self.schema, NOW
        )
        self.assertTrue(any("cannot precede the request" in e for e in errors))

    def test_missing_timezone_is_rejected(self):
        exception = copy.deepcopy(VALID_EXCEPTION)
        exception["expires_at"] = "2026-12-10T10:00:00"

        errors = validate_document(
            self.document_with(exception), self.schema, NOW
        )
        self.assertTrue(any("UTC offset" in e for e in errors))

    def test_privileged_container_policy_cannot_be_waived(self):
        exception = copy.deepcopy(VALID_EXCEPTION)
        exception["policy_id"] = "C03"

        errors = validate_document(
            self.document_with(exception), self.schema, NOW
        )
        self.assertTrue(any("non-waivable" in e for e in errors))

    def test_pending_exception_is_rejected(self):
        exception = copy.deepcopy(VALID_EXCEPTION)
        exception["status"] = "pending"

        errors = validate_document(
            self.document_with(exception), self.schema, NOW
        )
        self.assertTrue(errors)


if __name__ == "__main__":
    unittest.main(verbosity=2)
