import unittest
import json
import subprocess
import sys
import tempfile
from pathlib import Path

from pipeline.security.scripts.report_gate import (
    validate_trivy_report,
    validate_zap_report,
    validate_license_report,
)


class TrivyReportGateTests(unittest.TestCase):

    def clean_report(self):
        return {
            "Results": [
                {
                    "Target": "alpine:3.24",
                    "Vulnerabilities": []
                },
                {
                    "Target": "novapay-payments-api",
                    "Vulnerabilities": [
                        {
                            "VulnerabilityID": "CVE-TEST-LOW",
                            "Severity": "LOW"
                        },
                        {
                            "VulnerabilityID": "CVE-TEST-MEDIUM",
                            "Severity": "MEDIUM"
                        },
                        {
                            "VulnerabilityID": "CVE-TEST-UNKNOWN",
                            "Severity": "UNKNOWN"
                        }
                    ]
                }
            ]
        }

    def test_clean_and_nonblocking_findings_pass(self):
        self.assertEqual(validate_trivy_report(self.clean_report()), [])

    def test_high_vulnerability_is_blocked(self):
        report = self.clean_report()
        report["Results"][0]["Vulnerabilities"] = [
            {
                "VulnerabilityID": "CVE-TEST-HIGH",
                "Severity": "HIGH"
            }
        ]

        errors = validate_trivy_report(report)
        self.assertTrue(any("HIGH" in error for error in errors))

    def test_critical_vulnerability_is_blocked(self):
        report = self.clean_report()
        report["Results"][0]["Vulnerabilities"] = [
            {
                "VulnerabilityID": "CVE-TEST-CRITICAL",
                "Severity": "CRITICAL"
            }
        ]

        errors = validate_trivy_report(report)
        self.assertTrue(any("CRITICAL" in error for error in errors))

    def test_invalid_root_is_rejected(self):
        self.assertTrue(validate_trivy_report([]))

    def test_missing_results_is_rejected(self):
        self.assertTrue(validate_trivy_report({}))

    def test_invalid_vulnerability_severity_is_rejected(self):
        report = self.clean_report()
        report["Results"][0]["Vulnerabilities"] = [
            {
                "VulnerabilityID": "CVE-TEST-INVALID",
                "Severity": "SEVERE"
            }
        ]

        self.assertTrue(validate_trivy_report(report))

    def test_empty_results_is_rejected(self):
        self.assertTrue(validate_trivy_report({"Results": []}))


class ZapReportGateTests(unittest.TestCase):

    def clean_report(self):
        return {
            "site": [
                {
                    "@name": "http://127.0.0.1:8080",
                    "alerts": [
                        {
                            "alert": "Informational example",
                            "riskcode": "0"
                        },
                        {
                            "alert": "Low example",
                            "riskcode": "1"
                        },
                        {
                            "alert": "Medium example",
                            "riskcode": "2"
                        }
                    ]
                }
            ]
        }

    def test_informational_low_and_medium_alerts_pass(self):
        self.assertEqual(validate_zap_report(self.clean_report()), [])

    def test_high_risk_alert_is_blocked(self):
        report = self.clean_report()
        report["site"][0]["alerts"].append(
            {
                "alert": "High-risk test finding",
                "riskcode": "3"
            }
        )

        errors = validate_zap_report(report)
        self.assertTrue(any("High-risk" in error for error in errors))

    def test_invalid_root_is_rejected(self):
        self.assertTrue(validate_zap_report([]))

    def test_missing_site_is_rejected(self):
        self.assertTrue(validate_zap_report({}))

    def test_missing_alerts_array_is_rejected(self):
        self.assertTrue(
            validate_zap_report({"site": [{"@name": "test"}]})
        )

    def test_invalid_riskcode_is_rejected(self):
        report = self.clean_report()
        report["site"][0]["alerts"][0]["riskcode"] = "unknown"

        self.assertTrue(validate_zap_report(report))

    def test_empty_sites_is_rejected(self):
        self.assertTrue(validate_zap_report({"site": []}))


class LicenseReportGateTests(unittest.TestCase):

    def report(self, *licenses):
        return {
            "bomFormat": "CycloneDX",
            "specVersion": "1.6",
            "components": [
                {
                    "group": "com.example",
                    "name": "test-library",
                    "version": "1.0.0",
                    "licenses": [
                        {"license": {"id": license_id}}
                        for license_id in licenses
                    ]
                }
            ]
        }

    def test_permissive_license_passes(self):
        self.assertEqual(
            validate_license_report(self.report("Apache-2.0")), []
        )

    def test_gpl_only_is_blocked(self):
        errors = validate_license_report(self.report("GPL-2.0-only"))
        self.assertTrue(any("prohibited" in error for error in errors))

    def test_agpl_is_blocked(self):
        errors = validate_license_report(self.report("AGPL-3.0-only"))
        self.assertTrue(any("prohibited" in error for error in errors))

    def test_sspl_is_blocked(self):
        errors = validate_license_report(self.report("SSPL-1.0"))
        self.assertTrue(any("prohibited" in error for error in errors))

    def test_gpl_classpath_exception_requires_review(self):
        errors = validate_license_report(
            self.report("GPL-2.0-with-classpath-exception")
        )
        self.assertTrue(any("legal review" in error for error in errors))
        self.assertFalse(any("prohibited" in error for error in errors))

    def test_dual_licensed_dependency_requires_review(self):
        errors = validate_license_report(
            self.report("EPL-2.0", "LGPL-2.1-only")
        )
        self.assertTrue(any("legal review" in error for error in errors))

    def test_missing_license_metadata_requires_review(self):
        report = self.report("Apache-2.0")
        del report["components"][0]["licenses"]

        errors = validate_license_report(report)
        self.assertTrue(any("legal review" in error for error in errors))

    def test_invalid_root_is_rejected(self):
        self.assertTrue(validate_license_report([]))

    def test_missing_components_is_rejected(self):
        self.assertTrue(validate_license_report({"bomFormat": "CycloneDX"}))

    def test_four_review_findings_are_reported(self):
        report = {
            "components": [
                {"name": "logback-classic", "licenses": [
                    {"license": {"id": "EPL-2.0"}},
                    {"license": {"id": "LGPL-2.1-only"}}
                ]},
                {"name": "logback-core", "licenses": [
                    {"license": {"id": "EPL-2.0"}},
                    {"license": {"id": "LGPL-2.1-only"}}
                ]},
                {"name": "jakarta-annotation", "licenses": [
                    {"license": {"id": "EPL-2.0"}},
                    {"license": {"id": "GPL-2.0-with-classpath-exception"}}
                ]},
                {"name": "jakarta-transaction", "licenses": [
                    {"license": {"id": "EPL-2.0"}},
                    {"license": {"id": "GPL-2.0-with-classpath-exception"}}
                ]}
            ]
        }

        errors = validate_license_report(report)
        self.assertEqual(len(errors), 1)
        self.assertIn("4 component(s) require legal review", errors[0])
        self.assertFalse(any("prohibited licences" in e for e in errors))

class LicenseGateCliTests(unittest.TestCase):

    def run_gate(self, report):
        with tempfile.TemporaryDirectory() as directory:
            report_path = Path(directory) / "test-sbom.json"
            report_path.write_text(json.dumps(report), encoding="utf-8")

            return subprocess.run(
                [
                    sys.executable,
                    "pipeline/security/scripts/report_gate.py",
                    "license",
                    str(report_path)
                ],
                capture_output=True,
                text=True,
                check=False
            )

    def test_review_only_findings_exit_successfully(self):
        report = {
            "components": [{
                "name": "review-library",
                "licenses": [
                    {"license": {"id": "EPL-2.0"}},
                    {"license": {"id": "LGPL-2.1-only"}}
                ]
            }]
        }
        result = self.run_gate(report)
        self.assertEqual(result.returncode, 0)
        self.assertIn(
            "REVIEW REQUIRED: Manual licence review remains outstanding; "
            "no protected approval gate is configured.",
            result.stdout,
        )

    def test_prohibited_license_exits_with_failure(self):
        report = {
            "components": [{
                "name": "blocked-library",
                "licenses": [{"license": {"id": "GPL-2.0-only"}}]
            }]
        }
        result = self.run_gate(report)
        self.assertEqual(result.returncode, 1)
        self.assertIn("FAIL:", result.stderr)

    def test_invalid_sbom_exits_with_failure(self):
        result = self.run_gate({"bomFormat": "CycloneDX"})
        self.assertEqual(result.returncode, 1)
        self.assertIn("FAIL:", result.stderr)

    def test_missing_report_file_exits_with_failure(self):
        with tempfile.TemporaryDirectory() as directory:
            report_path = Path(directory) / "missing-sbom.json"

            result = subprocess.run(
                [
                    sys.executable,
                    "pipeline/security/scripts/report_gate.py",
                    "license",
                    str(report_path)
                ],
                capture_output=True,
                text=True,
                check=False
            )

        self.assertEqual(result.returncode, 1)
        self.assertIn("ERROR:", result.stderr)

    def test_malformed_json_report_exits_with_failure(self):
        with tempfile.TemporaryDirectory() as directory:
            report_path = Path(directory) / "malformed-sbom.json"
            report_path.write_text("{ invalid json", encoding="utf-8")

            result = subprocess.run(
                [
                    sys.executable,
                    "pipeline/security/scripts/report_gate.py",
                    "license",
                    str(report_path)
                ],
                capture_output=True,
                text=True,
                check=False
            )

        self.assertEqual(result.returncode, 1)
        self.assertIn("ERROR:", result.stderr)


if __name__ == "__main__":
    unittest.main(verbosity=2)
