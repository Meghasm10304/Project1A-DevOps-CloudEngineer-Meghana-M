import unittest


from pipeline.security.scripts.report_gate import (
    validate_trivy_report,
    validate_zap_report,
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


if __name__ == "__main__":
    unittest.main(verbosity=2)
