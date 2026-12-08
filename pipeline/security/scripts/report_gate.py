
#!/usr/bin/env python3
"""Fail-closed severity gates for Trivy and OWASP ZAP JSON reports."""

import json
import subprocess
import sys
import tempfile
import unittest
import argparse
import re
from pathlib import Path

CVSS_HIGH_THRESHOLD = 8.0
VALID_TRIVY_SEVERITIES = {
    "UNKNOWN", "LOW", "MEDIUM", "HIGH", "CRITICAL"
}


def get_cvss_score(vulnerability):
    """Return the highest available CVSS v3 score, or None."""
    cvss_data = vulnerability.get("CVSS")

    if not isinstance(cvss_data, dict) or not cvss_data:
        return None

    scores = []

    for source_data in cvss_data.values():
        if not isinstance(source_data, dict):
            continue

        score = source_data.get("V3Score")
        if score is None:
            continue

        try:
            score = float(score)
        except (TypeError, ValueError):
            continue

        if 0.0 <= score <= 10.0:
            scores.append(score)

    return max(scores) if scores else None


def validate_trivy_report(report):
    """Block Critical and High vulnerabilities above CVSS 8.0."""
    errors = []

    if not isinstance(report, dict):
        return ["Trivy report root must be a JSON object."]

    results = report.get("Results")
    if not isinstance(results, list):
        return ["Trivy report must contain a Results array."]

    if not results:
        return ["Trivy report contains no scan results."]

    vulnerability_count = 0
    blocking_findings = []

    for result_index, result in enumerate(results):
        if not isinstance(result, dict):
            errors.append(
                "Trivy Results entry {} must be an object.".format(
                    result_index
                )
            )
            continue

        vulnerabilities = result.get("Vulnerabilities", [])
        if vulnerabilities is None:
            vulnerabilities = []

        if not isinstance(vulnerabilities, list):
            errors.append(
                "Trivy Results entry {} has an invalid Vulnerabilities "
                "value.".format(result_index)
            )
            continue

        target = result.get("Target", "unknown target")

        for vulnerability_index, vulnerability in enumerate(vulnerabilities):
            vulnerability_count += 1

            if not isinstance(vulnerability, dict):
                errors.append(
                    "Trivy vulnerability entry {} in result {} must be "
                    "an object.".format(
                        vulnerability_index, result_index
                    )
                )
                continue

            severity = vulnerability.get("Severity")
            if not isinstance(severity, str):
                errors.append(
                    "Trivy vulnerability in {} has no valid Severity.".format(
                        target
                    )
                )
                continue

            severity = severity.upper()
            if severity not in VALID_TRIVY_SEVERITIES:
                errors.append(
                    "Trivy vulnerability in {} has unsupported severity "
                    "'{}'.".format(target, severity)
                )
                continue

            vulnerability_id = vulnerability.get(
                "VulnerabilityID", "unknown ID"
            )

            if severity == "CRITICAL":
                blocking_findings.append(
                    "CRITICAL: {} ({})".format(
                        vulnerability_id, target
                    )
                )

            elif severity == "HIGH":
                cvss_score = get_cvss_score(vulnerability)

                if cvss_score is None:
                    blocking_findings.append(
                        "HIGH: {} ({}) - missing valid CVSS v3 score".format(
                            vulnerability_id, target
                        )
                    )
                elif cvss_score > CVSS_HIGH_THRESHOLD:
                    blocking_findings.append(
                        "HIGH: {} ({}) - CVSS {:.1f} > {:.1f}".format(
                            vulnerability_id,
                            target,
                            cvss_score,
                            CVSS_HIGH_THRESHOLD
                        )
                    )

    if blocking_findings:
        errors.append(
            "Trivy blocking findings: {}".format(
                "; ".join(blocking_findings)
            )
        )

    if not errors:
        print(
            "PASS: Trivy report valid; {} vulnerabilities reviewed; "
            "no Critical or High findings above CVSS {:.1f}.".format(
                vulnerability_count, CVSS_HIGH_THRESHOLD
            )
        )

    return errors


def validate_zap_report(report):
    """Return errors for malformed reports or ZAP High-risk alerts."""
    errors = []

    if not isinstance(report, dict):
        return ["ZAP report root must be a JSON object."]

    sites = report.get("site")
    if not isinstance(sites, list):
        return ["ZAP report must contain a site array."]

    if not sites:
        return ["ZAP report contains no scanned sites."]

    alert_count = 0
    high_findings = []

    for site_index, site in enumerate(sites):
        if not isinstance(site, dict):
            errors.append(
                "ZAP site entry {} must be an object.".format(site_index)
            )
            continue

        alerts = site.get("alerts")
        if not isinstance(alerts, list):
            errors.append(
                "ZAP site entry {} must contain an alerts array.".format(
                    site_index
                )
            )
            continue

        for alert_index, alert in enumerate(alerts):
            if not isinstance(alert, dict):
                errors.append(
                    "ZAP alert entry {} in site {} must be an object.".format(
                        alert_index, site_index
                    )
                )
                continue

            riskcode = alert.get("riskcode")
            try:
                riskcode = int(riskcode)
            except (TypeError, ValueError):
                errors.append(
                    "ZAP alert in site {} has an invalid riskcode.".format(
                        site_index
                    )
                )
                continue

            if riskcode not in (0, 1, 2, 3):
                errors.append(
                    "ZAP alert in site {} has unsupported riskcode {}.".format(
                        site_index, riskcode
                    )
                )
                continue

            alert_count += 1

            if riskcode == 3:
                high_findings.append(
                    "{} (riskcode 3)".format(
                        alert.get("alert", "Unnamed High-risk alert")
                    )
                )

    if high_findings:
        errors.append(
            "ZAP blocking findings (High risk): {}".format(
                "; ".join(high_findings)
            )
        )

    if not errors:
        print(
            "PASS: ZAP report valid; {} alerts reviewed; "
            "no High-risk findings.".format(alert_count)
        )

    return errors



REVIEW_LICENSE_PREFIXES = ("LGPL-",)


def validate_license_report(report):
    """Block prohibited licences and flag ambiguous or dual licences."""
    if not isinstance(report, dict):
        return ["CycloneDX report root must be a JSON object."]

    components = report.get("components")
    if not isinstance(components, list) or not components:
        return ["CycloneDX report must contain a non-empty components array."]

    blocking = []
    review = []

    for component in components:
        if not isinstance(component, dict):
            review.append("Invalid component entry")
            continue

        name = "{}:{}:{}".format(
            component.get("group", "unknown"),
            component.get("name", "unknown"),
            component.get("version", "unknown")
        )

        entries = component.get("licenses")

        if not isinstance(entries, list) or not entries:
            review.append("{} - missing licence metadata".format(name))
            continue

        identifiers = []
        invalid_metadata = False

        for entry in entries:
            if not isinstance(entry, dict):
                invalid_metadata = True
                continue

            license_data = entry.get("license")
            expression = entry.get("expression")

            if isinstance(license_data, dict):
                value = license_data.get("id") or license_data.get("name")
            elif isinstance(expression, str):
                value = expression
            else:
                value = None

            if not isinstance(value, str) or not value.strip():
                invalid_metadata = True
                continue

            identifiers.append(value.strip())

        if invalid_metadata or not identifiers:
            review.append("{} - incomplete or unrecognized licence metadata".format(name))
            continue

        normalized = [value.upper() for value in identifiers]
        combined = " ".join(normalized)

        if "NOASSERTION" in combined or "UNKNOWN" in combined:
            review.append("{} - unknown licence".format(name))
            continue

        has_sspl_or_agpl = any(
            re.search(r"\b(?:SSPL-1\.0|AGPL-[A-Z0-9.-]+)\b", value)
            for value in normalized
        )

        if has_sspl_or_agpl:
            blocking.append("{} - {}".format(name, "; ".join(identifiers)))
            continue

        gpl_entries = [
            value for value in normalized
            if re.search(r"\bGPL-[A-Z0-9.-]+\b", value)
        ]

        if gpl_entries:
            has_exception = any(
                "CLASSPATH-EXCEPTION" in value or "WITH " in value
                for value in gpl_entries
            )
            has_alternative = len(identifiers) > 1

            if has_exception or has_alternative:
                review.append("{} - {}".format(name, "; ".join(identifiers)))
            else:
                blocking.append("{} - {}".format(name, "; ".join(identifiers)))
            continue

        if any(
            any(value.startswith(prefix) for prefix in REVIEW_LICENSE_PREFIXES)
            for value in normalized
        ):
            review.append("{} - {}".format(name, "; ".join(identifiers)))

    for item in blocking:
        print("BLOCK: {}".format(item))

    for item in review:
        print("REVIEW: {}".format(item))

    if blocking or review:
        errors = []
        if blocking:
            errors.append(
                "{} component(s) use prohibited licences.".format(len(blocking))
            )
        if review:
            errors.append(
                "{} component(s) require legal review.".format(len(review))
            )
        return errors

    print(
        "PASS: {} components reviewed; no prohibited or review-needed "
        "licences found.".format(len(components))
    )
    return []


def main():
    parser = argparse.ArgumentParser(
        description="Validate Trivy, ZAP and CycloneDX security reports."
    )
    parser.add_argument(
        "scanner",
        choices=("trivy", "zap", "license"),
        help="Scanner or SBOM report format to validate."
    )
    parser.add_argument(
        "report",
        type=Path,
        help="Path to the scanner JSON report."
    )
    args = parser.parse_args()

    if not args.report.is_file():
        print(
            "ERROR: Security report is missing: {}".format(args.report),
            file=sys.stderr
        )
        return 1

    try:
        with args.report.open(encoding="utf-8") as report_file:
            report = json.load(report_file)
    except (OSError, json.JSONDecodeError) as exc:
        print(
            "ERROR: Cannot read valid JSON report {}: {}".format(
                args.report, exc
            ),
            file=sys.stderr
        )
        return 1

    validators = {
        "trivy": validate_trivy_report,
        "zap": validate_zap_report,
        "license": validate_license_report,
    }
    validator = validators[args.scanner]

    errors = validator(report)

    if errors:
        blocking_errors = [
            error for error in errors
            if "require legal review" not in error
        ]
        review_errors = [
            error for error in errors
            if "require legal review" in error
        ]

        for error in blocking_errors:
            print("FAIL: {}".format(error), file=sys.stderr)

        for error in review_errors:
            print("WARNING: {}".format(error))

        if blocking_errors:
            return 1

        if review_errors:
            print(
                "REVIEW REQUIRED: Manual licence review remains outstanding; "
                "no protected approval gate is configured."
            )

    return 0

class LicenseGateCliTests(unittest.TestCase):

    def run_gate(self, report):
        with tempfile.TemporaryDirectory() as directory:
            report_path = Path(directory) / "test-sbom.json"
            report_path.write_text(
                json.dumps(report),
                encoding="utf-8"
            )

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
            "components": [
                {
                    "name": "review-library",
                    "licenses": [
                        {"license": {"id": "EPL-2.0"}},
                        {"license": {"id": "LGPL-2.1-only"}}
                    ]
                }
            ]
        }

        result = self.run_gate(report)

        self.assertEqual(result.returncode, 0)
        self.assertIn("WARNING:", result.stdout)
        self.assertIn("REVIEW REQUIRED:", result.stdout)

    def test_prohibited_license_exits_with_failure(self):
        report = {
            "components": [
                {
                    "name": "blocked-library",
                    "licenses": [
                        {"license": {"id": "GPL-2.0-only"}}
                    ]
                }
            ]
        }

        result = self.run_gate(report)

        self.assertEqual(result.returncode, 1)
        self.assertIn("FAIL:", result.stderr)

    def test_invalid_sbom_exits_with_failure(self):
        result = self.run_gate({"bomFormat": "CycloneDX"})

        self.assertEqual(result.returncode, 1)
        self.assertIn("FAIL:", result.stderr)

if __name__ == "__main__":
    sys.exit(main())
