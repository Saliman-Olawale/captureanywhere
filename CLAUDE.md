# CLAUDE.md — CaptureAnywhere

Context for Claude Code sessions working in this repository. Read it before changing anything.

## Project

- **What:** CaptureAnywhere, an offline-first, multi-CRM lead capture app for EventSpark events.
- **Why:** Hack the Future 2026 hackathon (SparkSmiths / EventSpark, Flock, Africa Ohana), Challenge 3 "Capture" (Universal Lead Scan). Salesforce-centric: Salesforce stays the system of record.
- **Team:** Esther Muthiora (Business Analyst & PM), Olawalé Saliman (Lead Developer).
- **Deadline:** six two-week sprints, demo-ready on 4 March 2027. Backlog in Jira, project key `CA`.

### Problem it solves
Sponsors, partners and sales teams lose leads at conferences, roadshows and open days: paper cards, no signal on site, scans locked in event apps. EventSpark's own Lead Scan add-on is Salesforce-native; CaptureAnywhere adds offline capture, any badge format, and delivery into each stand's own CRM.

### Business model (for context in copy and docs)
A licence per event for the host, plus a pass per stand with unlimited scanners (no per-user fees). Prices are set after free pilots. Do not invent prices.

## Architecture

```
Capture PWA (Angular)  ->  Capture Hub (Spring Boot)  ->  CRM adapters  ->  Salesforce org / CSV / HubSpot
 offline IndexedDB queue     canonical lead model, outbox     ports & adapters     Leads, Contacts, Campaigns, Delegates
```

| Folder | Content | Stack |
|---|---|---|
| `hub/` | Capture Hub, hexagonal architecture | Java 25, Spring Boot 4, Maven, PostgreSQL |
| `app/` | Capture app (PWA) | Angular, IndexedDB, Web Crypto (AES-GCM), ZXing |
| `salesforce/` | Salesforce DX project | `Lead_Capture__c`, record-triggered Flows, Apex, reports, Agentforce / Prompt Builder |
| `docs/` | Architecture, ADRs (`docs/adr/`), data contract | Markdown |

### Key decisions (see ADRs in `docs/adr/`)
- **No CRM credentials on devices.** Only the hub talks to Salesforce, through an External Client App using the OAuth Client Credentials flow and an integration user.
- **Zero duplicates.** Each capture carries a client UUID (`clientCaptureId`) used as a Salesforce External ID; sync is an idempotent upsert via sObject Collections, up to 200 records per call, `allOrNone=false`.
- **Ports and adapters.** The domain never depends on a CRM. Ports: `CrmAdapter`, `AttendeeDirectory`, `OcrService`. A new CRM is a new adapter.
- **Badge-agnostic.** vCard QR is parsed on the device; the EventSpark badge QR holds an opaque `{delegate.token}` resolved by the EventSpark adapter; OCR is the fallback.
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
- Hub: JUnit 5 + Spring Boot tests (`./mvnw verify`). App: `ng test`. Salesforce: Apex tests, aim for 75%+ coverage.

## CI

`.github/workflows/ci.yml` runs one job per changed folder (`hub`, `app`, `salesforce`) and a `ci-status` job that summarises them; `pr-title.yml` checks the PR title. A folder job skips its build until the folder exists; the `salesforce` job also skips until `force-app/` contains metadata. Keep `ci-status` as the only required CI check.

## Working agreement for Claude

- Work on a `CA-xx-...` branch and open a PR; never push to `main`.
- Keep changes scoped to the story. Mention the Jira key in the PR title.
- If a request implies a structural decision, propose the ADR first.
- Do not invent facts about EventSpark, Flock or Salesforce features: check the official documentation and say when something is Beta or unverified.
