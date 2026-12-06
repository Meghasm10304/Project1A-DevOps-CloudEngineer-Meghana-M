import copy
import sys
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[3]
sys.path.insert(0, str(ROOT / "pipeline/policies/scripts"))

from policy_evaluator import (
    POLICY_PATTERNS,
    classify_violation,
    classify_and_match,
    exception_matches,
)


CONTEXT = {
    "repository": "Meghasm10304/Project1A-DevOps-CloudEngineer-Meghana-M",
    "commit_sha": "8e7f3697de807faac318a0a0d9425051d7082bf2",
    "environment": "demo",
    "namespace": "novapay-demo",
    "workload": "novapay-blue",
    "manifest": "novapay-blue.yaml",
}

VALID_EXCEPTION = {
    "request_id": "EX-NOVAPAY-0001",
    "policy_id": "R01",
    "status": "approved",
    "scope": {
        **CONTEXT,
        "subject": "container:novapay",
    },
}


class PolicyEvaluatorTests(unittest.TestCase):

    def test_all_27_policy_patterns_are_unique(self):
        policy_ids = [item[0] for item in POLICY_PATTERNS]
        self.assertEqual(len(policy_ids), 27)
        self.assertEqual(len(set(policy_ids)), 27)

    def test_container_violation_classification(self):
        result = classify_violation(
            "Container 'novapay' must define a CPU request"
        )
        self.assertEqual(result["policy_id"], "R01")
        self.assertEqual(result["subject"], "container:novapay")

    def test_pod_violation_classification(self):
        result = classify_violation(
            "Pod must not use hostNetwork"
        )
        self.assertEqual(result["policy_id"], "P02")
        self.assertEqual(result["subject"], "pod")

    def test_volume_violation_classification(self):
        result = classify_violation(
            "Pod volume 'shared-data' must not use hostPath"
        )
        self.assertEqual(result["policy_id"], "P05")
        self.assertEqual(result["subject"], "volume:shared-data")

    def test_unknown_message_is_not_classified_as_waivable(self):
        result = classify_violation("Unexpected OPA violation")
        self.assertEqual(result["policy_id"], "UNKNOWN")

    def test_exact_scope_exception_matches(self):
        violation = classify_violation(
            "Container 'novapay' must define a CPU request"
        )
        self.assertTrue(
            exception_matches(VALID_EXCEPTION, CONTEXT, violation)
        )

    def test_wrong_commit_does_not_match(self):
        violation = classify_violation(
            "Container 'novapay' must define a CPU request"
        )
        changed_context = {**CONTEXT, "commit_sha": "a" * 40}
        self.assertFalse(
            exception_matches(VALID_EXCEPTION, changed_context, violation)
        )

    def test_wrong_subject_does_not_match(self):
        violation = classify_violation(
            "Container 'another-container' must define a CPU request"
        )
        self.assertFalse(
            exception_matches(VALID_EXCEPTION, CONTEXT, violation)
        )

    def test_c03_is_never_waived(self):
        exception = copy.deepcopy(VALID_EXCEPTION)
        exception["policy_id"] = "C03"
        violation = classify_violation(
            "Container 'novapay' must not run in privileged mode"
        )
        self.assertFalse(
            exception_matches(exception, CONTEXT, violation)
        )

    def test_unknown_violation_remains_unresolved(self):
        waived, unresolved = classify_and_match(
            ["Unexpected OPA violation"],
            [VALID_EXCEPTION],
            CONTEXT,
        )
        self.assertEqual(waived, [])
        self.assertEqual(len(unresolved), 1)
        self.assertEqual(unresolved[0]["policy_id"], "UNKNOWN")

    def test_matching_exception_waives_only_its_violation(self):
        waived, unresolved = classify_and_match(
            [
                "Container 'novapay' must define a CPU request",
                "Container 'novapay' must define a memory limit",
            ],
            [VALID_EXCEPTION],
            CONTEXT,
        )
        self.assertEqual(len(waived), 1)
        self.assertEqual(waived[0]["exception_id"], "EX-NOVAPAY-0001")
        self.assertEqual(len(unresolved), 1)
        self.assertEqual(unresolved[0]["policy_id"], "R04")

    def test_duplicate_matching_exceptions_do_not_waive(self):
        duplicate = copy.deepcopy(VALID_EXCEPTION)
        duplicate["request_id"] = "EX-NOVAPAY-0002"

        waived, unresolved = classify_and_match(
            ["Container 'novapay' must define a CPU request"],
            [VALID_EXCEPTION, duplicate],
            CONTEXT,
        )
        self.assertEqual(waived, [])
        self.assertEqual(len(unresolved), 1)
        self.assertIn("Multiple", unresolved[0]["reason"])


    def test_every_scope_dimension_must_match(self):
        violation = classify_violation(
            "Container 'novapay' must define a CPU request"
        )

        changed_fields = {
            "repository": "another/repository",
            "commit_sha": "a" * 40,
            "environment": "staging",
            "namespace": "another-namespace",
            "workload": "another-workload",
            "manifest": "another.yaml",
        }

        for field, value in changed_fields.items():
            with self.subTest(field=field):
                changed_context = {**CONTEXT, field: value}
                self.assertFalse(
                    exception_matches(
                        VALID_EXCEPTION, changed_context, violation
                    )
                )

    def test_wrong_policy_id_does_not_match(self):
        exception = copy.deepcopy(VALID_EXCEPTION)
        exception["policy_id"] = "R02"
        violation = classify_violation(
            "Container 'novapay' must define a CPU request"
        )
        self.assertFalse(exception_matches(exception, CONTEXT, violation))

    def test_unapproved_exception_does_not_match(self):
        exception = copy.deepcopy(VALID_EXCEPTION)
        exception["status"] = "pending"
        violation = classify_violation(
            "Container 'novapay' must define a CPU request"
        )
        self.assertFalse(exception_matches(exception, CONTEXT, violation))

    def test_extra_scope_field_does_not_match(self):
        exception = copy.deepcopy(VALID_EXCEPTION)
        exception["scope"]["extra"] = "unexpected"
        violation = classify_violation(
            "Container 'novapay' must define a CPU request"
        )
        self.assertFalse(exception_matches(exception, CONTEXT, violation))

    def test_missing_context_field_fails_closed(self):
        incomplete_context = dict(CONTEXT)
        del incomplete_context["repository"]
        violation = classify_violation(
            "Container 'novapay' must define a CPU request"
        )
        self.assertFalse(
            exception_matches(VALID_EXCEPTION, incomplete_context, violation)
        )

    def test_malformed_inputs_fail_closed(self):
        violation = classify_violation(
            "Container 'novapay' must define a CPU request"
        )
        self.assertFalse(exception_matches(None, CONTEXT, violation))
        self.assertFalse(exception_matches(VALID_EXCEPTION, None, violation))
        self.assertFalse(exception_matches(VALID_EXCEPTION, CONTEXT, None))


if __name__ == "__main__":
    unittest.main()
