# ADR-011: Store hub data in PostgreSQL with encrypted secrets and limited retention of personal data

- **Status:** Accepted
- **Date:** 2026-12-08 (amended on 2026-12-31: refused captures)
- **Deciders:** Olawalé Saliman (Lead Developer, approver)
- **Informed:** Esther Muthiora (Business Analyst & PM)
- **Jira:** CA-98

## Context

ADR-006 chose PostgreSQL, ADR-007 Neon, and ADR-009 the conceptual model. Nothing yet says which tables exist, how secrets are protected, how long personal data stays in the hub, or how the schema evolves.

The hub is a **relay**, not the system of record: the organisation's CRM is. Keeping attendee data longer than needed adds risk under the GDPR without adding value.

## Options

**Secrets (CRM credentials, copy of the invitation link)**

1. **Plain text in the database** — Rejected.
2. **Encrypted in the application** (AES-256-GCM), key in the host's secret store — Pros: a database dump alone reveals nothing; works on any host.
3. **External secret manager for every secret** — Pros: strongest. Cons: one more service and more calls; too much for the MVP.

**Retention of attendee data in the hub**

1. **Keep forever** — Rejected (GDPR, risk).
2. **Delete the contact details a fixed time after delivery to the CRM** — Pros: the hub still knows what was sent, without holding the person's details.

**Schema changes**

1. **Hibernate `ddl-auto`** — Cons: no history, risky in production.
2. **Flyway versioned migrations** — Pros: SQL in Git, repeatable, tested in CI with Testcontainers.

## Decision

**Tables (MVP)** — detailed with a diagram in [`docs/data-model.md`](../data-model.md):

| Table | Content | Protection |
|---|---|---|
| `organisation` | Name, `crm_type` | — |
| `admin_user` | Email, organisation | — |
| `crm_connection` | CRM URL, client id, secret or token | Secret encrypted (AES-256-GCM) with a `key_id` for rotation |
| `api_key` | Prefix, hash, created and revoked dates | SHA-256 hash only, shown once |
| `event` | Name, dates, time zone, `crm_event_ref`, invitation secret | Hash to verify, encrypted copy to redisplay (ADR-008) |
| `scanner_device` | Display name, device id, refresh-token hash, `revoked_at`, `last_sync_at` | Hash only |
| `capture` | `client_capture_id` (unique), type, source, contact, qualification, consent, `captured_at`, `sync_status`, `crm_record_id`, error | Contact details removed after retention (below) |
| `outbox` | Capture, attempts, `next_attempt_at`, last error | — |
| Magic-link tokens | Spring Security `JdbcOneTimeTokenService` table | Single use, expiry, cleanup job |

- **Hashes:** SHA-256 is enough for the random secrets above (API keys, invitation secret, refresh tokens), which have at least 128 bits of entropy. No password is stored anywhere.
- **Encryption key:** in the host's secret store (Cloud Run secret; Render environment variables since [ADR-013](ADR-013-render-hub-hosting.md)), never in Git or in the database.
- **Retention:**
  - Contact details of a capture are deleted **30 days after successful delivery to the CRM**; the row keeps its ids, status and dates.
  - **CSV organisations:** the hub is their only copy until they download the file, so their captures are kept until **30 days after the event ends**, then deleted.
  - **Refused captures**, never delivered: reported to the administrator (ADR-015), then deleted **30 days after the event ends**. Without this rule they would never be deleted, because they have no delivery date.
- **Logs:** never contain attendee personal data; they use `client_capture_id`.
- **Migrations:** Flyway with `spring-boot-starter-flyway`; scripts in `hub/src/main/resources/db/migration`.
- **Hosting region:** create the Neon project in an EU region (to confirm at creation).

## Consequences

- **Positive:** a stolen database dump reveals no secret; little personal data is kept; the schema is versioned and tested.
- **Negative:**
  - Losing the encryption key makes CRM connections unreadable; they must be re-entered. The key needs a backup procedure.
  - After 30 days, the console shows delivered leads without their details; the CRM has them.
- **Follow-up:** CA-14 (Flyway in the hub skeleton), CA-35 (encrypted CRM connection, reused by CA-93), CA-259 (scheduled purge job and its tests, boundary values: day 29, 30, 31). V2 links: right to erasure (CA-55), audit log (CA-54).

## References

- Spring Boot 4.0 migration guide (Flyway starter): https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.0-Migration-Guide
- Spring Security, One-Time Token Login: https://docs.spring.io/spring-security/reference/servlet/authentication/onetimetoken.html
- `docs/data-model.md`. ADR-006, ADR-007, ADR-008, ADR-009.
