# CaptureAnywhere architecture

This page is the single entry point to the system. Detailed decisions live in the [ADRs](adr/README.md); who does what is in the [use cases](use-cases.md).

**MVP in one sentence:** an administrator creates an event (in the console, or from the Salesforce Campaign), shares its invitation link, colleagues capture leads and check-ins on their phones (even offline), and everything arrives in the organisation's own CRM (Salesforce, HubSpot or CSV), where it can be followed.

## 1. Components

```mermaid
flowchart LR
  subgraph Phone["Scanner's phone"]
    PWA["Scan app (Angular PWA)<br/>encrypted IndexedDB queue<br/>on-device OCR (Tesseract.js)"]
  end
  subgraph Browser["Administrator's browser"]
    CON["Web console (Angular)<br/>magic-link sign-in"]
  end
  BTN["Salesforce Campaign<br/>'Send to scanner' button"]
  subgraph Hub["Capture Hub (Spring Boot, hexagonal)"]
    API["REST API /api/v1"]
    DOM["Domain: Organisation, Event,<br/>Scanner, Capture"]
    OUT["Outbox + retries"]
    PORT["CrmPort + registry"]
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
  BTN -- "public API, API key" --> API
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
- Business card OCR runs in the browser (Tesseract.js, WebAssembly), so it works offline. The engine and language data are cached by the service worker; the photo is never kept.

## 2. Life of a lead

```mermaid
sequenceDiagram
  participant S as Scanner (PWA)
  participant H as Capture Hub
  participant D as PostgreSQL
  participant C as Organisation's CRM
  participant A as Console / Salesforce reports
  S->>S: Scan vCard, photo of a card (OCR) or type contact, then qualify and record consent
  S->>S: Store encrypted in IndexedDB (status PENDING)
  Note over S: Offline: leads stay on the phone
  S->>H: Network back: send batch (clientCaptureId per lead)
  H->>D: Save captures + outbox (idempotent on clientCaptureId)
  H-->>S: Accepted (status RECEIVED)
  H->>C: Adapter upserts leads (no duplicates)
  C-->>H: Result per lead
  H->>D: Status IN_CRM or ERROR (CSV: READY_TO_EXPORT)
  A->>H: Console reads delivered leads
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
  class Event { name; startsOn; endsOn; timeZone; invitationLink (hash + encrypted copy); crmEventRef }
  class Scanner { displayName; deviceId; revoked }
  class Capture { clientCaptureId; type (LEAD | CHECK_IN); capturedAt; source (QR_VCARD | OCR | MANUAL); contact; rating; answers; notes; consent; syncStatus }
```

`crmEventRef` links the event to its record in the CRM (Salesforce Campaign). It is set by the "Send to scanner" button. For an event created in the console, the Flow and Apex of the org create the Campaign with the first lead: the hub writes `Lead_Capture__c` only (ADR-016).

V2 extensions do not break this model: an optional stand on scanners and captures, and the EventSpark badge token as a new capture source. Checked on 27/12/2026 (CA-13): the badge token can be read through the Salesforce API.

## 4. Identity (ADR-008)

| Who | Where | How they sign in |
|---|---|---|
| Administrator | Web console | Magic link by email, single use, 15 minutes |
| Scanner | Scan app | Event invitation link, then device-bound tokens (15-minute access token + revocable refresh token) |
| Salesforce user | Campaign button, Salesforce reports and dashboards | Their usual Salesforce login; the button calls the hub with the organisation API key (External Credential) |

## 5. CRM adapters

Every adapter implements the same `CrmPort`; a registry picks the one of the organisation ([ADR-014](adr/ADR-014-crm-port-and-registry.md)). Salesforce and HubSpot pass the same contract tests. For CSV, the hub marks the capture as ready and the administrator downloads the file. What changes from one CRM to another:

| Concern | Salesforce | HubSpot | CSV |
|---|---|---|---|
| Authentication | External Client App, Client Credentials, integration user | App token (MVP: one account); OAuth for several accounts (V2) | None |
| Person record | Lead, or existing Contact/Lead matched by email | Contact | One row |
| Scan details | `Lead_Capture__c` (one record per scan) | Contact properties and a note | Columns |
| Event | Campaign (reused from the button, or created by the org with the first lead) and Campaign member | Object or property (to confirm in CA-41) | Column |
| Check-in | Campaign member status "Attended" | Property (to confirm in CA-41) | Column |
| Duplicate key | `Client_Capture_Id__c` External ID, upsert | Unique property (to confirm in CA-41) | Column |
| Batches | sObject Collections, up to 200 records per call | HubSpot batch endpoints | File |

## 6. Deployment (ADR-007, ADR-013)

| Component | Hosting |
|---|---|
| Scan app and console (`web/`, ADR-010) | Cloudflare Pages, one site each |
| Capture Hub | Render free web service, Docker (ADR-013) |
| Hourly wake-up of the hub | GitHub Actions, `hub-jobs.yml` (ADR-015) |
| PostgreSQL | Neon (fallback: Supabase) |
| Magic-link emails | Brevo, HTTP API (ADR-019) |

## 7. MVP and V2

| MVP (sprints S1 to S5) | V2 (backlog) |
|---|---|
| Console: magic link, events, invitation link, leads, phones | Events with stands, licence and passes |
| Scan app: vCard, manual entry, business card OCR, qualification, consent | EventSpark badge token |
| Offline queue and idempotent sync | Agentforce follow-up draft |
| Salesforce, HubSpot and CSV adapters | Passkeys, "Sign in with Salesforce / Google" |
| Check-in (attendance in the CRM) | Import of the attendee list |
| Public API and Salesforce Campaign button | |
| Console follow-up and Salesforce dashboard | |
