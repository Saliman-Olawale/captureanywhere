# Data model

Where CaptureAnywhere keeps data, and the tables of the Capture Hub. Decisions: [ADR-009](adr/ADR-009-domain-model.md) (domain model), [ADR-011](adr/ADR-011-data-storage-and-retention.md) (storage, encryption, retention), [ADR-005](adr/ADR-005-offline-queue-and-sync.md) (phone), [ADR-004](adr/ADR-004-idempotent-sync.md) (zero duplicates). Fields exchanged with the hub, with their limits: [API contract](api/openapi-v1.yaml).

## 1. Where data lives

| Place | What | How long |
|---|---|---|
| Phone (IndexedDB, encrypted) | Captures waiting to be sent; then only id, name, company, temperature, status | Until the scanner leaves the event |
| Capture Hub (PostgreSQL) | Organisations, events, phones, captures, outbox | Contact details: 30 days after delivery to the CRM (CSV: 30 days after the event) |
| Organisation's CRM | Salesforce: `Lead_Capture__c`, Lead or Contact, CampaignMember. HubSpot: Contact. CSV: the downloaded file | Set by the organisation (system of record) |

## 2. Hub tables

```mermaid
erDiagram
  ORGANISATION ||--o{ ADMIN_USER : has
  ORGANISATION ||--o| CRM_CONNECTION : "sends leads through"
  ORGANISATION ||--o{ API_KEY : owns
  ORGANISATION ||--o{ EVENT : runs
  EVENT ||--o{ SCANNER_DEVICE : "joined by"
  EVENT ||--o{ CAPTURE : collects
  SCANNER_DEVICE ||--o{ CAPTURE : records
  CAPTURE ||--o| OUTBOX : "waits in"

  ORGANISATION {
    uuid id PK
    string name
    string crm_type "SALESFORCE, HUBSPOT, CSV"
  }
  ADMIN_USER {
    uuid id PK
    uuid organisation_id FK
    string email UK
  }
  CRM_CONNECTION {
    uuid id PK
    uuid organisation_id FK
    string instance_url
    string client_id
    bytes secret_encrypted
    string key_id
  }
  API_KEY {
    uuid id PK
    uuid organisation_id FK
    string prefix
    string key_hash UK
    timestamp created_at
    timestamp revoked_at
  }
  EVENT {
    uuid id PK
    uuid organisation_id FK
    string name
    date starts_on
    date ends_on
    string time_zone
    string crm_event_ref
    string invitation_hash UK
    bytes invitation_encrypted
  }
  SCANNER_DEVICE {
    uuid id PK
    uuid event_id FK
    string display_name
    string device_id
    string refresh_token_hash UK
    timestamp revoked_at
    timestamp last_sync_at
  }
  CAPTURE {
    uuid id PK
    uuid client_capture_id UK
    uuid event_id FK
    uuid scanner_device_id FK
    string type "LEAD, CHECK_IN"
    string source "QR_VCARD, OCR, MANUAL"
    json contact "deleted after retention"
    json qualification
    boolean consent_given
    string consent_text_version
    timestamp consent_recorded_at
    timestamp captured_at
    timestamp received_at "start of the 24-hour delivery period (ADR-015)"
    timestamp delivered_at
    string sync_status "RECEIVED, IN_CRM, READY_TO_EXPORT, ERROR"
    string crm_record_id
    string error_reason "INVALID_DATA, DELIVERY_EXPIRED"
    string error 
    json error_details "refused fields and their codes"
  }
  OUTBOX {
    uuid id PK
    uuid capture_id FK
    int attempts
    timestamp next_attempt_at
    string last_error
  }
```

Magic-link tokens live in the table managed by Spring Security (`JdbcOneTimeTokenService`); they are single use and expire.

## 3. Rules

- **Zero duplicates:** `client_capture_id` is unique; it is created on the phone and used as External ID in the CRM (ADR-004).
- **No secret in clear:** CRM secrets and the invitation link copy are encrypted with AES-256-GCM; API keys, invitation secrets and refresh tokens are stored as SHA-256 hashes (ADR-011).
- **Outbox:** a capture and its outbox row are written in the same transaction; the hub sends to the CRM from the outbox and retries safely.
- **No personal data in logs:** logs use `client_capture_id`.
- **Migrations:** Flyway scripts in `hub/src/main/resources/db/migration`.
