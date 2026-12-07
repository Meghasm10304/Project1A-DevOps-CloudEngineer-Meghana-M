#!/usr/bin/env python3
"""Fail-closed severity gates for Trivy and OWASP ZAP JSON reports."""

import argparse
import json
import sys
from pathlib import Path


BLOCKING_TRIVY_SEVERITIES = {"HIGH", "CRITICAL"}
VALID_TRIVY_SEVERITIES = {
    "UNKNOWN", "LOW", "MEDIUM", "HIGH", "CRITICAL"
}


def validate_trivy_report(report):
    """Return errors for malformed reports or HIGH/CRITICAL vulnerabilities."""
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

            if severity in BLOCKING_TRIVY_SEVERITIES:
                blocking_findings.append(
                    "{}: {} ({})".format(
                        severity,
                        vulnerability.get("VulnerabilityID", "unknown ID"),
                        target
                    )
                )

    if blocking_findings:
        errors.append(
            "Trivy blocking findings (HIGH/CRITICAL): {}".format(
                "; ".join(blocking_findings)
            )
        )

    if not errors:
        print(
            "PASS: Trivy report valid; {} vulnerabilities reviewed; "
            "no HIGH or CRITICAL findings.".format(vulnerability_count)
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


def main():
    parser = argparse.ArgumentParser(
        description="Validate Trivy or OWASP ZAP JSON security reports."
    )
    parser.add_argument(
        "scanner",
        choices=("trivy", "zap"),
        help="Scanner report format to validate."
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

    validator = (
        validate_trivy_report
        if args.scanner == "trivy"
        else validate_zap_report
    )

    errors = validator(report)

    if errors:
        for error in errors:
            print("FAIL: {}".format(error), file=sys.stderr)
        return 1

    return 0


if __name__ == "__main__":
    sys.exit(main())
