# Architecture Decision Records

An ADR records one structural decision: its context, the options considered, the decision and its consequences.
ADRs are written **when the decision is taken, before the code that depends on it**.

## Rules

- One file per decision: `ADR-NNN-short-title.md`, numbered in order, never renumbered.
- Start from [`template.md`](template.md).
- Status lifecycle: `Proposed` → `Accepted` → (`Superseded by ADR-NNN` | `Deprecated`).
- Never delete an ADR. When a decision changes, write a new ADR and mark the old one `Superseded`.
- ADRs are technical design decisions: Olawalé Saliman (Lead Developer) writes and approves them. Esther Muthiora is informed: each ADR keeps a plain-language Context and Consequences so that she can follow its impact.
- Each ADR is added through its own pull request, titled `docs(adr): <decision> (CA-xx)`.
- Definition of Done: any story that takes a structural decision is not done until its ADR is `Accepted`.

## Index

| ADR | Decision | Status | Jira |
|---|---|---|---|
| ADR-001 | Use an external Capture Hub rather than a 100% Salesforce solution | Accepted | CA-62 |
| ADR-002 | Use a hexagonal (ports and adapters) architecture in the hub | Accepted; port list and layout superseded by ADR-014 | CA-63 |
| ADR-003 | Connect the hub to each CRM with server-side credentials; no CRM credentials on devices | Accepted | CA-64 |
| ADR-004 | Make sync idempotent with a client-generated capture id, used as an External ID in the CRM | Accepted | CA-65 |
| ADR-005 | Store captures offline in an encrypted IndexedDB queue and sync on app events | Accepted | CA-66 |
| ADR-006 | Choose the technology stack (PWA, hub, database) | Accepted | CA-68 |
| ADR-007 | Host the PWA, hub and database on free tiers | Accepted; hub host superseded by ADR-013 | CA-69 |
| ADR-008 | Sign in administrators with a magic link and scanners with an event invitation link | Accepted | CA-82 |
| ADR-009 | Keep a simple domain model (organisation, event, scanner, capture) | Accepted | CA-92 |
| ADR-010 | Put the scan app and the web console in one Angular workspace (`web/`) | Accepted | CA-97 |
| ADR-011 | Store hub data in PostgreSQL with encrypted secrets and limited retention of personal data | Accepted | CA-98 |
| ADR-012 | Read business cards on the phone, offline, with Tesseract.js | Accepted | CA-99 |
| ADR-013 | Host the Capture Hub on a Render free web service instead of Cloud Run | Accepted | CA-101 |
| ADR-014 | Deliver captures through one `CrmPort`, one adapter per CRM and a registry | Accepted | CA-102 |
| ADR-015 | Deliver from the hub at once, retry in the hub, and wake it up with GitHub Actions | Accepted | CA-103 |
| ADR-016 | The hub writes `Lead_Capture__c`; Salesforce automation does the rest | Accepted | CA-103 |
| ADR-017 | Keep contact details on the phone for 24 hours after delivery | Accepted | CA-103 |
| ADR-018 | Translate the front ends with Transloco | Accepted | CA-103 |
| ADR-019 | Send magic-link emails through the Brevo API | Accepted | CA-103 |
| ADR-020 | Access PostgreSQL with `JdbcClient`, without JPA | Accepted | CA-40 |

Update this index in the same pull request as the ADR it lists.
