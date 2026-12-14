# ERRATA — NovaPay DevOps Assessment

This document records the three deliberate technical errors identified in the assessment, as required by Section A8. The locations and corrections below are based on the assessment document and the cited authoritative reference.

## 1. Part A — Incorrect RBI Master Direction references

**Location:** Part A, Section A4.1 — RBI Master Direction on IT Risk.

**Issue:** The table assigns incorrect paragraph numbers to the listed RBI requirements. The cited RBI Master Direction on Information Technology Governance, Risk, Controls and Assurance Practices, 2023 does not place these requirements at Sections 4.2, 4.3, 5.1, 5.4, 6.1, 6.3 and 7.2 as shown in the assessment.

**Correction:** The relevant provisions in the RBI Master Direction are:

| Requirement in the assessment | Relevant RBI provision |
|---|---|
| Change and patch management | Paragraph 13 |
| Segregation of duties / role conflicts | Paragraph 9(b) for segregation in IT service management; paragraph 23(b) for identifying and managing role conflicts |
| Vulnerability assessment and penetration testing | Paragraph 26 |
| Cryptographic controls | Paragraph 16 |
| Audit trails | Paragraph 15 |
| Cyber incident response and recovery | Paragraph 27 |
| Business continuity and disaster recovery | Paragraphs 28–29 |
| Third-party arrangements | Paragraph 10 |

The original paragraph references in Section A4.1 should therefore be corrected before they are used as regulatory mappings. Where the assessment's summary combines more than one control (for example, incident management and business continuity), the mapping should cite both relevant provisions rather than force them into a single paragraph.

**Authoritative source:** Reserve Bank of India, *Master Direction on Information Technology Governance, Risk, Controls and Assurance Practices*, dated 7 November 2023:
https://www.rbi.org.in/Scripts/BS_ViewMasterDirections.aspx?id=12562

## 2. Part C — Incorrect Cloudflare outage duration

**Location:** Part C, Case Study 3 — Cloudflare Global Outage (Worldwide, July 2019).

**Issue:** The original version of the assessment stated that the outage lasted 21 minutes.

**Correction:** The actual duration stated in the corrected case study is **27 minutes**. The case-study description and rollback analysis should consistently use 27 minutes. The assessment's own note explicitly identifies this correction.

## 3. Part D — Incorrect project time calculation

**Location:** Part D, Section D1 — Project Structure Overview.

**Issue:** The assessment specifies three daily sessions:
- Morning: 4 hours
- Afternoon: 3 hours
- Evening: 1–2 hours

It then states a total expected commitment of 6–9 hours per day and 100–135 hours over 15 days. Those totals do not agree with the session durations.

**Correction:**

- Daily minimum: 4 + 3 + 1 = **8 hours**.
- Daily maximum: 4 + 3 + 2 = **9 hours**.
- 15-day minimum: 8 × 15 = **120 hours**.
- 15-day maximum: 9 × 15 = **135 hours**.

The consistent total is therefore **8–9 hours per day, or 120–135 hours over 15 days**, rather than 6–9 hours per day and 100–135 hours.

---

**Summary:** Three findings are documented, one each in Part A, Part C and Part D, as specified in Section A8.
