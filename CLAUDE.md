# CLAUDE.md — CaptureAnywhere

Context for Claude Code sessions working in this repository. Read it before changing anything.

## Project

- **What:** CaptureAnywhere, an offline-first, multi-CRM lead capture app for events.
- **Why:** Hack the Future 2026 hackathon (SparkSmiths / EventSpark, Flock, Africa Ohana), Challenge 3 "Capture" (Universal Lead Scan). Leads go to each organisation's own CRM (Salesforce, HubSpot or CSV); for Salesforce and EventSpark customers, Salesforce stays the system of record.
- **Team:** Esther Muthiora (Business Analyst & PM), Olawalé Saliman (Lead Developer).
- **Deadline:** six two-week sprints, demo-ready on 4 March 2027. Backlog in Jira, project key `CA`.

### Problem it solves
Sponsors, partners and sales teams lose leads at conferences, roadshows and open days: paper cards, no signal on site, scans locked in event apps. Lead scanning already exists around EventSpark: its Lead Scan add-on creates Leads in Salesforce, and Flock LeadScan has an offline mode (App Store release notes, version 1.11, 30/11/2023). **Do not present offline capture as our difference.** Our difference is the choice of the CRM: one scan app that delivers the leads into each organisation's own CRM (Salesforce, HubSpot or CSV), without a duplicate, even after a scan made offline.

### MVP scope (keep it simple)
One event, one scan app, leads captured offline, sent to the organisation's CRM (Salesforce, HubSpot or CSV), and a way to follow them (web console, Salesforce dashboard). Also in the MVP: check-in, business card OCR, a public API to create an event, and a "Send to scanner" button on the Salesforce Campaign. Everything else is V2 (label `V2` in Jira): events with stands, EventSpark badge tokens, Agentforce follow-up, licence and passes.

### Business model (for context in copy and docs)
MVP: one licence per event, unlimited scanners, no per-user fees; the web console is included for every customer. V2: events with stands add a pass per stand. Prices are set after free pilots. Do not invent prices.

## Architecture

```
Scan app (Angular PWA)   ->  Capture Hub (Spring Boot)  ->  CRM adapters  ->  Salesforce / HubSpot / CSV
 offline IndexedDB queue       canonical model, outbox        ports & adapters
Web console (Angular)    ->  (same hub API)
 magic-link sign-in
```

Full overview with diagrams: [`docs/architecture.md`](docs/architecture.md).

| Folder | Content | Stack |
|---|---|---|
| `hub/` | Capture Hub, hexagonal architecture | Java 25, Spring Boot 4, Maven, PostgreSQL |
| `web/` | One Angular workspace (ADR-010): `projects/scan` (scan app, PWA), `projects/console` (web console), `projects/shared` (design system, API client, FR/EN) | Angular, IndexedDB, Web Crypto (AES-GCM), ZXing, Tesseract.js |
| `salesforce/` | Salesforce DX project | `Lead_Capture__c`, record-triggered Flows, Apex, reports, Agentforce / Prompt Builder |
| `docs/` | Architecture, ADRs (`docs/adr/`), API contract (`docs/api/openapi-v1.yaml`) | Markdown, OpenAPI |

### Key decisions (see ADRs in `docs/adr/`)
- **No CRM credentials on devices.** Only the hub talks to Salesforce, through an External Client App using the OAuth Client Credentials flow and an integration user.
- **Zero duplicates.** Each capture carries a client UUID (`clientCaptureId`) used as a Salesforce External ID; sync is an idempotent upsert via sObject Collections, up to 200 records per call, `allOrNone=false`.
- **Ports and adapters.** The domain never depends on a CRM. MVP port in the hub: `CrmPort`, with one adapter per CRM (Salesforce, HubSpot, CSV) chosen by a registry from the organisation's `CrmType` (ADR-014). V2 port: `AttendeeDirectory`. A new CRM is a new adapter; use cases never name a CRM.
- **Delivery (ADR-015).** The hub sends at once, then retries; an hourly GitHub Actions workflow wakes it up while it is on Render free. After 24 hours a capture joins the refused contacts.
- **Salesforce writes (ADR-016).** The hub writes `Lead_Capture__c` only; a Flow and Apex handle Lead, Contact and Campaign. Never invent an email.
- **Translation (ADR-018).** Transloco, FR/EN files in `web/projects/shared/`.
- **Simple domain model (ADR-009).** `Organisation` → `Event` → `Scanner` → `Capture`. A capture always goes to the CRM of the organisation that owns the event.
- **Identity (ADR-008).** Administrators sign in to the console with a magic link; scanners join with the event invitation link, then device-bound tokens. No passwords.
- **Capture sources.** MVP: vCard QR parsed on the device, manual entry, business card OCR **in the browser** (Tesseract.js, offline, behind an `OcrService` interface in the app; the photo is never kept). V2: EventSpark badge token.
- **Events in the CRM.** An event is created in the console or from the CRM through the public API (Salesforce: button on the Campaign). `crmEventRef` links it to the CRM event record (Salesforce Campaign), so leads per event are counted in the CRM.
- **Offline.** Encrypted IndexedDB queue. iOS has no Background Sync: sync runs on app open, on network return and on a manual button.
- **Beta features stay optional.** Anything in Beta (e.g. Headless 360 MCP Server) is never on the critical path.

## Conventions (mandatory)

- **Language:** everything in Git is in English: code, comments, commit messages, PR titles and descriptions, docs.
- **Branches:** `CA-<number>-<short-description>`, e.g. `CA-14-hub-skeleton`.
- **Commits and PR titles:** Conventional Commits with the Jira key, e.g. `feat(hub): upsert captures in batches (CA-37)`. Types: `feat`, `fix`, `test`, `docs`, `refactor`, `ci`, `build`, `chore`, `perf`.
- **Merging:** pull request only, squash merge only. `main` is protected by the `protect-main` ruleset: no direct push, no force push, linear history, required checks `ci-status` and `pr-title`.
- **ADRs:** any structural decision gets an ADR in `docs/adr/` (`ADR-NNN-title.md`: Status, Context, Options, Decision, Consequences) before the code that depends on it. Never delete an ADR; mark it Superseded.
- **Secrets:** never commit secrets, tokens, auth URLs or `.env` files. CI secrets live in GitHub Actions secrets (`SF_CI_AUTH_URL`).
- **Personal data:** never log attendee personal data. Minimise what is stored on the device.

## Testing (ISTQB-based)

- Every story has Gherkin acceptance criteria in Jira; tests cover them.
- Use equivalence partitioning and boundary values (badge parsing, quotas, dates), state-transition tests (offline queue, licence status), decision tables where rules combine.
- Hub: JUnit 6 + Spring Boot tests (`./mvnw verify`). Web: `ng test <project>` for `shared`, `scan` and `console`; it fails below 80% of lines or branches covered. A service without tests does not pass review. Salesforce: Apex tests, aim for 75%+ coverage.

## CI

`.github/workflows/ci.yml` runs one job per changed folder (`hub`, `web`, `salesforce`) and a `ci-status` job that summarises them; `pr-title.yml` checks the PR title. A folder job skips its build until the folder exists; the `salesforce` job also skips until `force-app/` contains metadata. Keep `ci-status` as the only required CI check.

## Working agreement for Claude

- Work on a `CA-xx-...` branch and open a PR; never push to `main`.
- Keep changes scoped to the story. Mention the Jira key in the PR title.
- If a request implies a structural decision, propose the ADR first.
- Do not invent facts about EventSpark, Flock or Salesforce features: check the official documentation and say when something is Beta or unverified.
