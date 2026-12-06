import json
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

ROOT = Path(__file__).resolve().parents[3]
sys.path.insert(0, str(ROOT / "pipeline/policies/scripts"))

import generate_audit_evidence as generator


class AuditEvidenceFailureTests(unittest.TestCase):

    def setUp(self):
        self.temp_dir = tempfile.TemporaryDirectory()
        self.generated_dir = Path(self.temp_dir.name)
        self.repository = "example/novapay"
        self.commit_sha = "8e7f3697de807faac318a0a0d9425051d7082bf2"

    def tearDown(self):
        self.temp_dir.cleanup()

    def write_manifest(self, name, content=None):
        path = self.generated_dir / f"{name}.json"
        if content is None:
            content = {
                "apiVersion": "apps/v1",
                "kind": "Deployment",
                "metadata": {
                    "name": name,
                    "namespace": "novapay-demo",
                },
            }
        path.write_text(json.dumps(content), encoding="utf-8")
        return path

    def evaluate(self, name="novapay-blue"):
        with patch.object(generator, "GENERATED_DIR", self.generated_dir):
            return generator.evaluate_manifest(
                name,
                [],
                [],
                self.repository,
                self.commit_sha,
            )

    def test_missing_manifest_fails_with_safe_evidence_fields(self):
        result = self.evaluate()

        self.assertEqual(result["status"], "failed")
        self.assertEqual(result["namespace"], "unknown")
        self.assertEqual(result["workload"], "novapay-blue")
        self.assertTrue(result["errors"])

    def test_malformed_manifest_fails(self):
        path = self.generated_dir / "novapay-blue.json"
        path.write_text("{ invalid json", encoding="utf-8")

        result = self.evaluate()

        self.assertEqual(result["status"], "failed")
        self.assertTrue(result["errors"])

    def test_docker_unavailable_fails_evaluation(self):
        self.write_manifest("novapay-blue")

        with patch.object(
            generator,
            "run_opa",
            return_value=([], "Docker executable was not found."),
        ):
            result = self.evaluate()

        self.assertEqual(result["status"], "failed")
        self.assertIn(
            "Docker executable was not found.",
            result["errors"],
        )

    def test_unknown_opa_violation_remains_unresolved(self):
        self.write_manifest("novapay-blue")

        with patch.object(
            generator,
            "run_opa",
            return_value=(["Unexpected OPA violation"], None),
        ):
            result = self.evaluate()

        self.assertEqual(result["status"], "failed")
        self.assertEqual(len(result["unresolved_violations"]), 1)
        self.assertEqual(
            result["unresolved_violations"][0]["policy_id"],
            "UNKNOWN",
        )

    def test_failure_evidence_conforms_to_json_schema(self):
        from jsonschema import Draft202012Validator, FormatChecker

        output_path = self.generated_dir / "policy-audit-evidence.json"
        schema_path = (
            ROOT / "pipeline/policies/evidence/audit-evidence.schema.json"
        )

        with open(schema_path, encoding="utf-8") as file:
            schema = json.load(file)

        with patch.object(generator, "GENERATED_DIR", self.generated_dir), \
             patch.object(generator, "OUTPUT", output_path), \
             patch.object(generator, "get_commit_sha", return_value=self.commit_sha), \
             patch.object(generator, "load_approved_exceptions", return_value=([], [])), \
             patch.dict("os.environ", {}, clear=True):

            exit_code = generator.main()

        self.assertEqual(exit_code, 1)

        with open(output_path, encoding="utf-8") as file:
            evidence = json.load(file)

        Draft202012Validator.check_schema(schema)
        Draft202012Validator(
            schema,
            format_checker=FormatChecker(),
        ).validate(evidence)

        self.assertEqual(evidence["policy_summary"]["failed"], 2)


if __name__ == "__main__":
    unittest.main()


class RunOpaExecutionTests(unittest.TestCase):

    def setUp(self):
        import policy_evaluator
        self.evaluator = policy_evaluator
        self.temp_dir = tempfile.TemporaryDirectory()
        self.root = Path(self.temp_dir.name)
        generated = self.root / "pipeline/policies/.generated"
        generated.mkdir(parents=True)
        (generated / "novapay-blue.json").write_text(
            '{"kind":"Deployment"}',
            encoding="utf-8",
        )

    def tearDown(self):
        self.temp_dir.cleanup()

    def call_with_mocked_docker(self, error):
        with patch.object(self.evaluator, "ROOT", self.root), \
             patch.dict("os.environ", {"GITHUB_WORKSPACE": str(self.root)}), \
             patch("subprocess.run", side_effect=error):
            return self.evaluator.run_opa("novapay-blue")

    def test_missing_docker_executable_returns_error(self):
        violations, error = self.call_with_mocked_docker(FileNotFoundError())

        self.assertEqual(violations, [])
        self.assertEqual(error, "Docker executable was not found.")

    def test_opa_timeout_returns_error(self):
        timeout = subprocess.TimeoutExpired(
            cmd="docker",
            timeout=120,
        )
        violations, error = self.call_with_mocked_docker(timeout)

        self.assertEqual(violations, [])
        self.assertEqual(
            error,
            "OPA evaluation exceeded the 120-second timeout.",
        )

    def test_docker_os_error_returns_error(self):
        violations, error = self.call_with_mocked_docker(
            OSError("simulated Docker failure")
        )

        self.assertEqual(violations, [])
        self.assertIn("Could not execute Docker/OPA:", error)
