# CaptureAnywhere architecture

This page is the single entry point to the system. Detailed decisions live in the [ADRs](adr/README.md).

**MVP in one sentence:** an administrator creates an event, shares its invitation link, colleagues capture leads on their phones (even offline), and the leads arrive in the organisation's own CRM (Salesforce, HubSpot or CSV), where they can be followed.

## 1. Components

```mermaid
flowchart LR
  subgraph Phone["Scanner's phone"]
    PWA["Scan app (Angular PWA)<br/>encrypted IndexedDB queue"]
  end
  subgraph Browser["Administrator's browser"]
    CON["Web console (Angular)<br/>magic-link sign-in"]
  end
  subgraph Hub["Capture Hub (Spring Boot, hexagonal)"]
    API["REST API /api/v1"]
    DOM["Domain: Organisation, Event,<br/>Scanner, Capture"]
    OUT["Outbox + retries"]
    PORT["CrmAdapter port"]
    SF["Salesforce adapter"]
    HS["HubSpot adapter"]
    CSV["CSV adapter"]
  end
  DB[("PostgreSQL")]
  MAIL["Email delivery<br/>(magic links)"]
  SFORG["Salesforce org<br/>Lead/Contact, Lead_Capture__c,<br/>Campaign, reports"]
  HSACC["HubSpot account<br/>Contacts"]
  FILE["CSV export"]

  PWA -- "sync batches (HTTPS, JWT)" --> API
  CON -- "HTTPS, session cookie" --> API
  API --> DOM --> OUT --> PORT
  DOM --- DB
  OUT --- DB
  PORT --> SF --> SFORG
  PORT --> HS --> HSACC
  PORT --> CSV --> FILE
  API --> MAIL
```

- The phone never talks to a CRM and never holds CRM credentials (ADR-001).
- Each organisation has one connected CRM; the matching adapter is chosen per organisation.

## 2. Life of a lead

```mermaid
sequenceDiagram
  participant S as Scanner (PWA)
  participant H as Capture Hub
  participant D as PostgreSQL
  participant C as Organisation's CRM
  participant A as Console / Salesforce reports
  S->>S: Scan vCard or type contact, qualify, consent
  S->>S: Store encrypted in IndexedDB (status Waiting)
  Note over S: Offline: leads stay on the phone
  S->>H: Network back: send batch (clientCaptureId per lead)
  H->>D: Save captures + outbox (idempotent on clientCaptureId)
  H-->>S: Accepted (status Sent)
  H->>C: Adapter upserts leads (no duplicates)
  C-->>H: Result per lead
  H->>D: Status Synced or Error
  A->>H: Console reads synced leads
  A->>C: Salesforce customers also use Salesforce dashboards
```

The console only sees leads that reached the hub. A phone that stays offline keeps its leads until its next sync; the console shows the last sync time of each phone.

## 3. Domain model (ADR-009)

```mermaid
classDiagram
  Organisation "1" --> "*" Event
  Event "1" --> "*" Scanner
  Scanner "1" --> "*" Capture
  class Organisation { name; crmType (SALESFORCE | HUBSPOT | CSV) }
  class Event { name; startsAt; endsAt; timeZone; invitationLinkHash }
  class Scanner { displayName; deviceId; revoked }
  class Capture { clientCaptureId; capturedAt; source (QR_VCARD | MANUAL); contact; rating; answers; notes; consent; syncStatus }
```

V2 extensions do not break this model: an optional stand on scanners and captures, an optional EventSpark event id, and new capture sources (EventSpark badge, OCR).

## 4. Identity (ADR-008)

| Who | Where | How they sign in |
|---|---|---|
| Administrator | Web console | Magic link by email, single use, 15 minutes |
| Scanner | Scan app | Event invitation link, then device-bound tokens (15-minute access token + revocable refresh token) |
| Salesforce user | Salesforce reports and dashboards | Their usual Salesforce login |

## 5. CRM adapters

Every adapter implements the same `CrmAdapter` port and passes the same contract tests. What changes from one CRM to another:

| Concern | Salesforce | HubSpot | CSV |
|---|---|---|---|
| Authentication | External Client App, Client Credentials, integration user | App token (MVP: one account); OAuth for several accounts (V2) | None |
| Person record | Lead, or existing Contact/Lead matched by email | Contact | One row |
| Scan details | `Lead_Capture__c` (one record per scan) | Contact properties and a note | Columns |
| Event | Campaign member | Property (to confirm in CA-41) | Column |
| Duplicate key | `Client_Capture_Id__c` External ID, upsert | Unique property (to confirm in CA-41) | Column |
| Batches | sObject Collections, up to 200 records per call | HubSpot batch endpoints | File |

## 6. Deployment (ADR-007)

| Component | Hosting |
|---|---|
| Scan app and console | Cloudflare Pages |
| Capture Hub | Google Cloud Run (fallback: Render) |
| PostgreSQL | Neon (fallback: Supabase) |

## 7. MVP and V2

| MVP (sprints S1 to S4) | V2 (S5 if the MVP is stable, then backlog) |
|---|---|
| Console: magic link, events, invitation link, leads, phones | Events with stands, licence and passes |
| Scan app: vCard and manual entry, qualification, consent | EventSpark badge token, OCR |
| Offline queue and idempotent sync | Check-in |
| Salesforce, HubSpot and CSV adapters | Agentforce follow-up draft |
| Console follow-up and Salesforce dashboard | Passkeys, "Sign in with Salesforce / Google" |
