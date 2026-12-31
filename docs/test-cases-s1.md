# Sprint 1 test cases

Test specification for the Sprint 1 stories. It is the test design part of the [Sprint 1 test plan](test-plan-s1.md) (CA-100): the plan holds the approach and the entry and exit criteria, and links here for the cases.

- **Sprint:** S1 · Send a capture to the CRM and app foundations (25/12/2026 → 01/01/2027)
- **Stories:** CA-12, CA-14, CA-15, CA-31, CA-35, CA-36, CA-37, CA-38, CA-40, CA-72, CA-84
- **Test basis:** the Gherkin acceptance criteria and technical notes of each story in Jira, ADR-002 to ADR-005, ADR-008, ADR-009, ADR-011, ADR-013 to ADR-016, the [API contract](api/openapi-v1.yaml), [`data-model.md`](data-model.md)
- **Author:** Olawalé Saliman · **Review:** 25/12/2026 and 26/12/2026, by Olawalé Saliman; Esther Muthiora is informed (section 13)

## 1. Conventions

**Test case ID:** `TC-<story>-<seq>`, for example `TC-37-05`. An ID is unique, never reused and never renumbered. A removed case keeps its ID with the status *Withdrawn*. There is no Jira ticket per test case: the story is the Jira item.

**Where the ID appears:**

- automated test: in the test name, for example `@DisplayName("TC-37-05 201 captures are sent in 2 requests")` (JUnit), `it('TC-72-01 ...')` (Angular), or the Apex test method comment;
- manual test: in the checklist recorded in `docs/test-reports/` (one file per story and run, with date, tester, result and evidence).

**Test levels (ISTQB):**

| Code | Level | Example |
|---|---|---|
| CT | Component test (unit) | JUnit on a domain class, Angular service test |
| CIT | Component integration test | Spring Boot test with Testcontainers PostgreSQL and WireMock as Salesforce; Angular TestBed with the router; Apex and Flow tests, and checks of our metadata, inside the Salesforce org |
| ST | System test | The running hub end to end with a stubbed CRM; the built PWA in a browser |
| SIT | System integration test | The hub against the real Salesforce org (interface between our system and an external system) |
| AT | Acceptance test | Manual check on the real org or on a real phone |

**Test techniques (ISTQB CTFL v4.0):**

- black-box: EP (equivalence partitioning), BVA (boundary value analysis), DT (decision table testing), STT (state transition testing);
- experience-based: EG (error guessing), CL (checklist-based testing).

**Smoke tests** are not a test technique. TC-14-01, TC-14-02 and TC-15-04 also serve as smoke tests: passing them is an entry criterion of the test plan.

**Mode:** Auto (runs in CI) or Manual.

**Status:** *Ready* (expected result known), or *OQ-nn* (blocked by an open question, see section 13).

**Test data rules:** fictitious people only, emails on `@example.com`, phone numbers in the fictitious range `+1 202 555 01xx`. Never real attendee data, never secrets in test code (CLAUDE.md).

## 2. CA-12 · Prepare the Salesforce org

Test conditions: org edition and package, EventSpark prerequisites, user permissions, test event and Delegates, SFDX connection, CI secret, integration user.

All cases: technique **CL**, level **AT**, mode **Manual**, result recorded in `docs/test-reports/s1-CA-12.md`.

| ID | Test case | Preconditions / data | Expected result | Trace | Status |
|---|---|---|---|---|---|
| TC-12-01 | Org edition | Org `capture-anywhere` | Setup › Company Information shows Developer Edition; Agentforce and Data 360 are available | Given | Ready |
| TC-12-02 | EventSpark installed | — | Setup › Installed Packages lists EventSpark with namespace `evsprk`; the version is recorded in the report | When | Ready |
| TC-12-03 | My Domain | — | My Domain is deployed | Prerequisites | Ready |
| TC-12-04 | Enhanced Email and Email Tracking | — | Enhanced Email on; "Enable Email Tracking" ticked | Prerequisites | Ready |
| TC-12-05 | Content Deliveries and Public Links | — | Feature enabled for users | Prerequisites | Ready |
| TC-12-06 | Email-to-Case | — | "Enable Email-to-Case" ticked | Prerequisites | Ready |
| TC-12-07 | Email Deliverability | — | Access level = All email | Prerequisites | Ready |
| TC-12-08 | Lead Mobile field | — | Lead.MobilePhone visible for the System Administrator profile | Prerequisites | Ready |
| TC-12-09 | Developer user permissions | Developer user | EventSpark System Administrator and EventSpark Ops Center Access assigned; Marketing User ticked; Import Custom Objects granted | Then (permission sets) | Ready |
| TC-12-10 | Test event with 20 Delegates | One test Event/Function | Exactly 20 Delegates linked to the test event (report or SOQL count) | And (20 Delegates) | Ready |
| TC-12-11 | Test data hygiene | All records created by the team | Every Delegate, Contact and Lead email created by the team ends with `@example.com` (SOQL check) | CLAUDE.md data rule | Ready |
| TC-12-12 | Registration credits | Before importing | The import status of the 20 Delegates is chosen knowingly: each Delegate at *Completed*, *Attended* or *Walk-In* uses 1 EventSpark registration credit. The number of credits used is recorded | Risk | Ready |
| TC-12-13 | SFDX project connected | `salesforce/` project, alias `capture-anywhere` | `sf org display --target-org capture-anywhere` shows a connected org; a `sf project deploy validate` of the project succeeds | And (SFDX) | Ready |
| TC-12-14 | CI secret | GitHub secret `SF_CI_AUTH_URL` | The `salesforce` CI job logs in to the org; the secret value never appears in the job log | Decision 30/11 | Ready |
| TC-12-15 | Integration user | ADR-003 | A dedicated integration user exists, has only the integration permission set (CA-36), and is the Run As user of the External Client App | ADR-003, CA-100 scope | Ready |
| TC-12-16 | No secret in Git | Repository | `git ls-files` shows no auth URL, `.env` or `.sfdx`/`.sf` folder; `.gitignore` covers them | CLAUDE.md | Ready |

## 3. CA-14 · Capture Hub skeleton

Test conditions: start-up, health, OpenAPI contract, Flyway migrations, hexagonal structure, CI.

| ID | Test case | Technique | Level | Mode | Preconditions / data | Expected result | Trace | Status |
|---|---|---|---|---|---|---|---|---|
| TC-14-01 | The hub starts with PostgreSQL | EP | CIT | Auto | Testcontainers PostgreSQL | The Spring context loads without error | Given / When | Ready |
| TC-14-02 | Health endpoint UP | EP | CIT | Auto | Hub started | `GET /actuator/health` → 200 with `"status":"UP"` | Then UP | Ready |
| TC-14-03 | Health endpoint with the database down | EP | CIT | Auto | Database container stopped after start-up | `GET /actuator/health` → 503 with `"status":"DOWN"` | EG | Ready |
| TC-14-04 | OpenAPI documentation served | CL | CIT | Auto | Hub started | `GET /v3/api-docs` → 200, valid OpenAPI JSON; `/swagger-ui.html` serves the UI | And OpenAPI | Ready |
| TC-14-05 | Migrations applied on an empty database | STT | CIT | Auto | Empty database | `flyway_schema_history` lists every script with success; the tables of `data-model.md` exist | And migrations | Ready |
| TC-14-06 | Restart on a migrated database | STT | CIT | Auto | Database already migrated | The hub starts; no script is applied again | EG | Ready |
| TC-14-07 | Edited migration script | EG | CIT | Auto | An applied script changed after it ran | Start-up fails with a Flyway validation error (checksum mismatch) | EG | Ready |
| TC-14-08 | Hexagonal dependency rule | CL | CT | Auto | Packages `domain`, `application`, `adapters` | `domain` depends on neither `adapters`, Spring nor JPA (for example with an ArchUnit rule) | ADR-002 | Ready |
| TC-14-09 | No secret in start-up logs | EG | CIT | Auto | Database password set by environment variable | The start-up log never contains the password | CLAUDE.md | Ready |
| TC-14-10 | Hub CI job | CL | ST | Auto | `hub/pom.xml` exists | The `hub` CI job runs `./mvnw -B -ntp verify` (it no longer skips) and is green | CI | Ready |

## 4. CA-15 · Capture application skeleton (PWA)

Test conditions: manifest, service worker, offline start, installation on Android and iPhone, updates, CI.

| ID | Test case | Technique | Level | Mode | Preconditions / data | Expected result | Trace | Status |
|---|---|---|---|---|---|---|---|---|
| TC-15-01 | Web app manifest | CL | CT | Auto | `ng build scan` output | `manifest.webmanifest` has `name`, `short_name`, `start_url`, `display: standalone`, 192 px and 512 px icons | Installable | Ready |
| TC-15-02 | Service worker generated | CL | CT | Auto | `ng build scan` output | `ngsw-worker.js` and `ngsw.json` are present; the app shell is in the asset groups | Works offline | Ready |
| TC-15-03 | First visit caches the shell | STT | ST | Manual | Production build served over HTTPS or localhost | After the first visit, the service worker is active and the shell files are in Cache Storage (browser DevTools) | Given opened once | Ready |
| TC-15-04 | Offline start on Android | EP | AT | Manual | Android phone, Chrome; app opened once with network, then installed | Network off (airplane mode) → the app opens from the home screen and shows its home screen | Then (Gherkin) | Ready |
| TC-15-05 | Offline start on iPhone | EP | AT | Manual | iPhone, Safari; Add to Home Screen | Same as TC-15-04 | Then (Gherkin) | Ready |
| TC-15-06 | Never opened online | EP | ST | Manual | New browser profile, network off, first visit | The app cannot load (browser offline page): documents the precondition "opened once with network" | Given (invalid partition) | Ready |
| TC-15-07 | New version deployed | STT | ST | Manual | Version N cached; version N+1 deployed | After reopening with network, the app runs version N+1 at the latest on the next start; never a blank screen | EG | Ready |
| TC-15-08 | Install offered on Android | CL | AT | Manual | Chrome on Android | Chrome offers to install the app | When add to home screen | Ready |
| TC-15-09 | Web CI job | CL | ST | Auto | `web/package-lock.json` exists | The `web` CI job runs `ng test` and `ng build scan` and is green | CI | Ready |

## 5. CA-31 · Make the synchronisation API idempotent

Test conditions: first reception, identical resend, edited resend, resend after delivery or error, mixed batch, concurrency, ownership, input validation, transaction, logs, reading of the statuses.

**Capture states in the hub** (names from the [API contract](api/openapi-v1.yaml)):

| Current state | Event | Next state | Side effect |
|---|---|---|---|
| (none) | New capture X received | RECEIVED | 1 `capture` row + 1 `outbox` row |
| RECEIVED | Same X, same content | RECEIVED | Nothing new; same result |
| RECEIVED | Same X, edited content | RECEIVED | Row updated; one pending send with the latest content |
| RECEIVED | Outbox sent, CRM OK | IN_CRM | `crm_record_id` stored |
| RECEIVED | Outbox sent, record refused by the CRM | ERROR | Error message stored |
| RECEIVED | Not delivered 24 h after reception | ERROR | Reason `DELIVERY_EXPIRED` |
| ERROR (`DELIVERY_EXPIRED`) | Same X, same content | RECEIVED | New outbox row, new 24-hour period |
| IN_CRM | Same X, same content | IN_CRM | No CRM call |
| IN_CRM | Same X, edited content | RECEIVED | Row updated; new outbox row; CRM upsert updates the same record |
| ERROR | Same X, corrected content | RECEIVED | New outbox row |

| ID | Test case | Technique | Level | Mode | Preconditions / data | Expected result | Trace | Status |
|---|---|---|---|---|---|---|---|---|
| TC-31-01 | New capture | STT | CIT | Auto | Empty database; batch with X | Result for X = RECEIVED; 1 `capture` row; 1 `outbox` row | Given received | Ready |
| TC-31-02 | Identical batch sent again | STT | CIT | Auto | X already RECEIVED | Same result for X as the first answer; still 1 row; no new outbox row | Scenario (hub) | Ready |
| TC-31-03 | Lost answer, end to end | STT | ST | Auto | WireMock as Salesforce; X sent, answer dropped by the client, X sent again, outbox processed | Database: 1 row for X. Salesforce stub: every upsert for X uses the same `Client_Capture_Id__c`, so a single CRM record | Scenario (DB and CRM) | Ready |
| TC-31-04 | Edited before delivery | STT | CIT | Auto | X RECEIVED, then X with a new phone number | 1 row with the new content; one pending send, with the latest content | ADR-004 | Ready |
| TC-31-05 | Edited after delivery | STT | ST | Auto | X IN_CRM, then X edited | Row updated; new outbox row; CRM upsert answers `created: false` on the same record | ADR-004 | Ready |
| TC-31-06 | Identical resend after delivery | STT | ST | Auto | X IN_CRM | Result IN_CRM; no new CRM call | ADR-004 | Ready |
| TC-31-07 | Corrected after an error | STT | ST | Auto | X in ERROR, then X with corrected content | X back to RECEIVED, then IN_CRM after the send | ADR-005 errors | Ready |
| TC-31-08 | Unchanged resend after an error | STT | CIT | Auto | X in ERROR, same content | Result ERROR again; no new CRM call (except `DELIVERY_EXPIRED`, see TC-37-17) | ADR-005 errors | Ready |
| TC-31-09 | Mixed batch | EP | CIT | Auto | X known + Y new | X: same result as before; Y: RECEIVED; 2 rows in total | Scenario | Ready |
| TC-31-10 | Same id twice in one batch | EP | CIT | Auto | Batch with X (content A) and X (content B) | Both lines refused; the other captures of the batch are processed | EG | Ready |
| TC-31-11 | Concurrent identical requests | EG | CIT | Auto | Two parallel requests with X | 1 row; both answers succeed with the same result; never a 500 from the unique constraint | Scenario | Ready |
| TC-31-12 | Id owned by another event | EG | CIT | Auto | X belongs to event E1; X sent for event E2 | X refused for E2; the E1 row is unchanged (no cross-event or cross-organisation overwrite) | ADR-009 | Ready |
| TC-31-13 | Invalid `clientCaptureId` | EP | CT | Auto | Missing, empty, not a UUID (`abc`), UUID with braces | Result ERROR with `INVALID_DATA`, the field and its position (`index`) in the batch; nothing saved for it; the other captures of the batch are processed | CA-16 | Ready |
| TC-31-14 | Upper-case UUID | EP | CIT | Auto | X received in lower case, then the same UUID in upper case | Treated as the same capture (id normalised to lower case) | ADR-004 | Ready |
| TC-31-15 | Empty batch | BVA | CT | Auto | `[]` | 400, nothing saved | Input validation | Ready |
| TC-31-16 | Batch size limit | BVA | CIT | Auto | 200 and 201 captures | 200 accepted; 201: 413, nothing saved | ADR-005 (batches ≤ 200) | Ready |
| TC-31-17 | Atomic save | EG | CIT | Auto | Outbox insert forced to fail | The capture is not saved either (rollback); a resend then succeeds | ADR-004 outbox | Ready |
| TC-31-18 | No personal data in logs | EG | CIT | Auto | An accepted capture, a refused one, an unreadable request and an error of PostgreSQL, with name, email, phone | Logs contain the `clientCaptureId` of the refused capture; never a name, email or phone | CLAUDE.md, ADR-011 | Ready |
| TC-31-19 | Field length limits | BVA | CT | Auto | First name 40 and 41 characters, last name 80 and 81, email 80 and 81, company 255 and 256, job title 128 and 129, phone 40 and 41, notes 5000 and 5001 | At the limit: accepted. One more: ERROR, `INVALID_DATA`, the field and the code `TOO_LONG` | API contract | Ready |
| TC-31-20 | Length counted after trimming | BVA | CT | Auto | First name of 40 characters with a space before and after | Accepted; saved without the spaces | API contract | Ready |
| TC-31-21 | Required contact fields | EP | CT | Auto | First name, last name, then email: missing, empty, only spaces | ERROR, `INVALID_DATA`, the field and the code `REQUIRED` | API contract | Ready |
| TC-31-22 | Malformed email | EP | CT | Auto | `jane`, `jane@`, `jane@example`, `jane doe@example.com` | ERROR, `INVALID_DATA`, `contact.email`, code `INVALID_FORMAT` | API contract | Ready |
| TC-31-23 | Unknown type or source, invalid date | EP | CT | Auto | `type` `VISIT`; `source` `FAX`; `capturedAt` without a time zone | ERROR for that capture only, with the field; the other captures of the batch are processed | API contract | Ready |
| TC-31-24 | Consent by type of capture | DT | CT | Auto | LEAD with consent true, LEAD with consent false, LEAD without consent, CHECK_IN without consent | Accepted, accepted, ERROR with `consent` and `REQUIRED`, accepted | API contract | Ready |
| TC-31-25 | Read the statuses | EP | CIT | Auto | One capture in each status, `POST /captures/statuses` with the 4 ids | 200; RECEIVED; IN_CRM and READY_TO_EXPORT with `deliveredAt`; ERROR with its reason | Scenario 2 | Ready |
| TC-31-26 | Status of an unknown id | EP | CIT | Auto | One known id and one unknown id | 200; only the known capture is in the answer | Scenario 3 | Ready |
| TC-31-27 | Status of a capture of another event | EG | CIT | Auto | X belongs to event E1; request made for event E2 | X is not in the answer, as if it were unknown | ADR-009 | Ready |
| TC-31-28 | Size of the status request | BVA | CIT | Auto | 0, 1, 200 and 201 ids | 0: 400; 1 and 200: 200; 201: 413 | API contract | Ready |
| TC-31-29 | Malformed id in the status request | EP | CT | Auto | `abc` as an id | 400, code `INVALID_REQUEST` | API contract | Ready |
| TC-31-30 | Reading changes nothing | EG | CIT | Auto | X RECEIVED, statuses read twice | Same answer; no row changed, no new outbox row, no CRM call | API contract | Ready |
| TC-31-31 | No open API online | EP | CIT | Auto | Hub started without the development profile, then with it; `POST /captures` and `POST /captures/statuses` without a token | Without the profile: 401, code `UNAUTHORIZED`, nothing saved. With it: accepted as the test scanner | Scenario 5 | Ready |

## 6. CA-35 · Connect the hub to Salesforce with OAuth

Test conditions: token request, cache, renewal, wrong or missing secret, revoked app, missing permission, network errors, secrets.

**Decision table (token):**

| Rule | Secret | App enabled | Token state | Expected |
|---|---|---|---|---|
| R1 | valid | yes | none | Token obtained; calls run as the integration user |
| R2 | valid | yes | cached, valid | Token reused, no new token request |
| R3 | valid | yes | expired (401) | New token, call retried once |
| R4 | wrong or missing | – | – | Degraded mode; Salesforce adapter DOWN |
| R5 | valid | no (revoked) | – | Token refused; adapter DOWN; captures kept |

| ID | Test case | Technique | Level | Mode | Preconditions / data | Expected result | Trace | Status |
|---|---|---|---|---|---|---|---|---|
| TC-35-01 | Token request shape | DT R1 | CIT | Auto | WireMock token endpoint | `POST https://<my-domain>/services/oauth2/token` with `grant_type=client_credentials`, client id and secret in the body, over HTTPS | Scenario 1 | Ready |
| TC-35-02 | Token obtained on the real org | DT R1 | SIT | Manual | External Client App, integration user | Token returned; a test `Lead_Capture__c` created through the hub has the integration user as CreatedBy | Scenario 1 | Ready |
| TC-35-03 | Token cached | DT R2 | CIT | Auto | Two API calls in a row | One token request only | Scenario 1 | Ready |
| TC-35-04 | Expired token renewed | DT R3 | CIT | Auto | API answers 401 `INVALID_SESSION_ID`, then OK | New token requested; the call is retried once and succeeds | Scenario 1 (renewal) | Ready |
| TC-35-05 | New token also refused | DT R3 | CIT | Auto | API answers 401 twice | No endless loop: captures stay pending in the outbox; adapter DOWN | EG | Ready |
| TC-35-06 | Wrong secret at start-up | DT R4 | CIT | Auto | Wrong secret | The hub starts; `/actuator/health` shows the Salesforce component DOWN; captures are still received | Scenario 2 | Ready |
| TC-35-07 | Missing secret | DT R4 | CIT | Auto | Environment variable absent | Same as TC-35-06; a clear log message without any secret value | Scenario 2 | Ready |
| TC-35-08 | Recovery after correction | STT | CIT | Auto | Wrong secret, then right secret and restart | Salesforce component UP; pending captures are sent | Scenario 2 | Ready |
| TC-35-09 | App revoked in Salesforce | DT R5 | SIT | Manual | External Client App disabled | Token refused; adapter DOWN; no capture lost | ADR-003 tests | Ready |
| TC-35-10 | Credentials of another org | DT R4 | CIT | Auto | Credentials not valid for the configured My Domain | Token refused; adapter DOWN | ADR-003 tests | Ready |
| TC-35-11 | Integration user lacks a permission | EG | SIT | Manual | Permission on `Lead_Capture__c` removed | Captures stay pending; the administrator is alerted at once; the Salesforce message is stored | ADR-003 tests | Ready |
| TC-35-12 | Token endpoint timeout or 5xx | EP | CIT | Auto | WireMock delay or 503 | Temporary error: captures stay pending and are retried later | EG | Ready |
| TC-35-13 | Secrets never exposed | EG | CIT | Auto | DEBUG log level | Client secret and access token never appear in logs or in the health output | Technical notes | Ready |
| TC-35-14 | Secret encrypted in the database | EP | CIT | Auto | Connection saved, then read; one encrypted byte changed | The hub reads the same connection; the row holds no readable secret, and two encryptions differ; a changed secret is refused | ADR-011 | Ready |
| TC-35-15 | Encryption key missing or wrong | EP | CT | Auto | No key; a malformed key; the key of another environment | No key: the hub starts and only the secrets are unavailable. Malformed: clear message without the value. Another key: recognised by its `key_id` | ADR-011 | Ready |
| TC-35-16 | Organisation connected from the terminal | EP | CT | Auto | Address of My Domain, with a space or a final slash; `http`, `login.salesforce.com`, `lightning.force.com`, another site | My Domain is accepted and cleaned; any other address is refused before the secret is asked | ADR-003 | Ready |

## 7. CA-36 · Create the capture data model in Salesforce

Test conditions: deployment, fields, External ID uniqueness, lookups, upsert, least privilege, V2 exclusions.

| ID | Test case | Technique | Level | Mode | Preconditions / data | Expected result | Trace | Status |
|---|---|---|---|---|---|---|---|---|
| TC-36-01 | Metadata deploys | CL | CIT | Auto | `salesforce/` metadata | `sf project deploy validate` succeeds; the `salesforce` CI job is green | When deploy | Ready |
| TC-36-02 | Fields present | CL | CIT | Manual | Object Manager | `Lead_Capture__c` has every field of the story notes with the expected type | Then object | Ready |
| TC-36-03 | External ID settings | CL | CIT | Manual | `Client_Capture_Id__c` | External ID and Unique ticked; case sensitivity setting recorded | Then External ID | Ready |
| TC-36-04 | Duplicate External ID refused | EP | CIT | Auto (Apex) | Insert two records with the same id | Second insert fails with `DUPLICATE_VALUE` | Then External ID | Ready |
| TC-36-05 | Same id, different case | EP | CIT | Auto (Apex) | Same UUID in lower and upper case | Treated as a duplicate (field set to case-insensitive) | ADR-004 | Ready |
| TC-36-06 | Lookups available | CL | CIT | Manual | Lead, Contact, Campaign | `Lead__c`, `Contact__c`, `Campaign__c` exist and accept a record id | And relationships | Ready |
| TC-36-07 | Upsert creates then updates | STT | SIT | Auto | REST upsert twice on the same id, as the integration user | First answer `created: true`, second `created: false`, same Salesforce Id | ADR-004 | Ready |
| TC-36-08 | Least-privilege permission set | CL | CIT | Manual | Integration permission set | Exactly: `Lead_Capture__c` Read, Create, Edit (no Delete, no View All, no Modify All); Read on Lead, Contact, Campaign; no right on CampaignMember | And permission set, ADR-016 | Ready |
| TC-36-09 | Rights outside the set refused | EP | SIT | Manual | As the integration user | Deleting a `Lead_Capture__c` or reading an Opportunity is refused | And permission set | Ready |
| TC-36-10 | Field-level security | CL | CIT | Manual | Integration permission set | Edit access on every field the hub writes, consent fields included | And permission set | Ready |
| TC-36-11 | No V2 metadata | CL | CIT | Manual | `salesforce/` metadata | No Delegate lookup and no stand field in the MVP metadata | V2 note | Ready |

## 8. CA-37 · Send captures in batches (upsert)

Test conditions: batch size boundaries, request shape, one status per capture, partial failure, total failure, edits, logs.

| ID | Test case | Technique | Level | Mode | Preconditions / data | Expected result | Trace | Status |
|---|---|---|---|---|---|---|---|---|
| TC-37-01 | 0 pending captures | BVA | CIT | Auto | Empty outbox | No HTTP call | EG | Ready |
| TC-37-02 | 1 capture | BVA | CIT | Auto | 1 pending | 1 request with 1 record | Scenario 1 | Ready |
| TC-37-03 | 199 captures | BVA | CIT | Auto | 199 pending | 1 request with 199 records | Scenario 1 | Ready |
| TC-37-04 | 200 captures | BVA | CIT | Auto | 200 pending | 1 request with 200 records | Scenario 1 | Ready |
| TC-37-05 | 201 captures | BVA | CIT | Auto | 201 pending | 2 requests: 200, then 1 | ADR-004 tests | Ready |
| TC-37-06 | 250 captures | BVA | CIT | Auto | 250 pending | 2 requests: 200, then 50 | Scenario 1 | Ready |
| TC-37-07 | 400 and 401 captures | BVA | CIT | Auto | 400, then 401 pending | 400 → 2 requests; 401 → 3 requests (200, 200, 1) | EG | Ready |
| TC-37-08 | Request shape | CL | CIT | Auto | WireMock request matching | `PATCH .../composite/sobjects/Lead_Capture__c/Client_Capture_Id__c`, body with `allOrNone: false`, each record typed `Lead_Capture__c` | Scenario 1 (upsert) | Ready |
| TC-37-09 | One status per capture | EP | CIT | Auto | 250 captures, all accepted | Each capture is IN_CRM with its own `crm_record_id`; results are matched in request order | Scenario 1 (status) | Ready |
| TC-37-10 | 1 record in error among 200 | EP | CIT | Auto | Stub answers `success: false` for record 57 | 199 IN_CRM; record 57 in ERROR with the Salesforce message and status code | Scenario 2 | Ready |
| TC-37-11 | All 200 in error | EP | CIT | Auto | Stub refuses every record | 200 in ERROR; no exception; the next batch is processed | EG | Ready |
| TC-37-12 | Whole request fails | EP | CIT | Auto | Stub answers 503 or times out | The 200 captures stay pending; `attempts` + 1; `next_attempt_at` after 1 min, then 5 min, then every hour; the later resend creates no duplicate | ADR-004 | Ready |
| TC-37-13 | Edited capture | STT | CIT | Auto | Capture already IN_CRM, edited | Upsert answers `created: false`; same Salesforce Id kept | ADR-004 | Ready |
| TC-37-14 | Real org, 250 captures | BVA | SIT | Manual | Real org, 250 fictitious captures | 250 `Lead_Capture__c` records, no duplicates; the batch is within API limits | Scenario 1 | Ready |
| TC-37-15 | Error messages kept out of logs | EG | CIT | Auto | Salesforce error that quotes a field value (for example an invalid email) | The message is stored on the capture; the log line has only `clientCaptureId` and the status code | CLAUDE.md | Ready |
| TC-37-16 | Delivery period ends | BVA | CIT | Auto | CRM down; 23 h 59 min, then 24 h after reception | 23 h 59 min: pending; 24 h: ERROR with `DELIVERY_EXPIRED`, listed in refused contacts | ADR-015 | Ready |
| TC-37-17 | Resend after expiry | STT | CIT | Auto | Capture in `DELIVERY_EXPIRED`, resent unchanged, CRM back | Sent to the CRM, then IN_CRM; no duplicate | ADR-015 | Ready |
| TC-37-18 | Alert to the administrator | BVA | CIT | Auto | 4, then 5 failed attempts | 4: no alert; 5: alert raised; retries go on | ADR-015 | Ready |
| TC-37-19 | CRM type without an adapter | EP | CIT | Auto | No HubSpot adapter; then two adapters for the same type | One missing: the hub starts and delivers to the other CRMs. Two for one type: the hub refuses to start | ADR-014 | Ready |
| TC-37-20 | Wake-up with the right token | EP | CIT | Auto | One retry due and one not due; `POST /internal/jobs/run` with the token | The due retry is sent; the other one waits | ADR-015 | Ready |
| TC-37-21 | Wake-up without a valid token | EP | CIT | Auto | No token, then a wrong token | 401; nothing is sent; the token is not in the logs | ADR-015 | Ready |
| TC-37-22 | Job started twice | EG | CIT | Auto | Two calls at the same time with one retry due | The capture is sent once; both calls succeed | ADR-015 | Ready |

Token renewal during a batch is covered by TC-35-04.

## 9. CA-38 · Match the capture to a Contact or a Lead

Test conditions: Contact found, Lead found, nobody found, priority, several matches, missing data, bulk, edits.

**Decision table:**

Names are compared without letter case, accents and extra spaces. Unless a case says otherwise, the names are the same.

| Rule | Email on the capture | Contacts, same email and name | Unconverted Leads, same email and name | Records, same email and another name | Expected |
|---|---|---|---|---|---|
| R1 | yes | 1 | any | any | Link to the Contact; no Lead created |
| R2 | yes | 0 | 1 | any | Link to the Lead |
| R3 | yes | 0 | 0 | 0 | Create a Lead (LeadSource "CaptureAnywhere", event name) and link it |
| R4 | yes | more than 1 | any | any | Link to the most recently modified Contact |
| R5 | yes | 0 | more than 1 | any | Link to the most recently modified Lead |
| R6 | no | – | – | – | Refused by the hub: nothing reaches the CRM |
| R7 | yes | 0 | 0 | 1 or more | Link to the Contact, otherwise to the Lead (most recently modified); the record is unchanged and no Lead is created |

| ID | Test case | Technique | Level | Mode | Preconditions / data | Expected result | Trace | Status |
|---|---|---|---|---|---|---|---|---|
| TC-38-01 | Existing Contact | DT R1 | CIT | Auto (Apex or Flow test) | Contact `jane@example.com` | Capture linked to the Contact; no Lead created | Scenario 1 | Ready |
| TC-38-02 | Contact and Lead with the same email | DT R1 | CIT | Auto | Contact and unconverted Lead, both `jane@example.com` | Linked to the Contact (search order: Contact first) | Technical notes | Ready |
| TC-38-03 | Existing Lead | DT R2 | CIT | Auto | Unconverted Lead `kofi@example.com` | Capture linked to this Lead | Scenario 2 | Ready |
| TC-38-04 | Converted Lead | EP | CIT | Auto | Lead `ama@example.com` converted to a Contact | Linked to the Contact, not to the converted Lead | Scenario 2 (unconverted) | Ready |
| TC-38-05 | Unknown person | DT R3 | CIT | Auto | No record with `new@example.com` | A Lead is created with LeadSource "CaptureAnywhere", the contact fields, the rating and the description "Captured at <event name>"; the capture is linked to it | Scenario 3 | Ready |
| TC-38-06 | Email case | EP | CIT | Auto | Contact `jane@example.com`, capture `JANE@EXAMPLE.COM` | Linked to the Contact | EG | Ready |
| TC-38-07 | Spaces around the email | EP | CT (hub) | Auto | Capture `" jane@example.com "` | Email trimmed and in lower case before sending; linked to the Contact | EG | Ready |
| TC-38-08 | Several Contacts with the email | DT R4 | CIT | Auto | 2 Contacts `dup@example.com` | Linked to the most recently modified Contact; no Lead created | EG | Ready |
| TC-38-09 | Several Leads with the email | DT R5 | CIT | Auto | 2 Leads `dup@example.com` | Linked to the most recently modified Lead | EG | Ready |
| TC-38-10 | Capture without email | DT R6 | CIT | Auto | First name, last name and phone only | Result ERROR with `INVALID_DATA`, field `contact.email`, code `REQUIRED`; nothing saved, nothing sent to the CRM | ADR-016, CA-16 | Ready |
| TC-38-11 | New Lead without company | EP | CIT | Auto | Unknown email, no company | Lead created with Company `[Not provided]` | EG | Ready |
| TC-38-12 | Same unknown person twice in one batch | EG | CIT | Auto (Apex) | 2 captures `twice@example.com` inserted in the same transaction | One Lead created; both captures linked to it | ADR-004 consequences | Ready |
| TC-38-13 | Bulk of 200 | BVA | CIT | Auto (Apex) | 200 captures in one upsert, mix of R1, R2, R3 | All linked correctly; no governor limit error | CA-37 batch size | Ready |
| TC-38-14 | Edited capture | STT | CIT | Auto | Capture already linked, then updated by upsert | No second Lead; link unchanged | ADR-004 | Ready |
| TC-38-15 | LeadSource value | CL | CIT | Manual | Lead Source picklist | Value "CaptureAnywhere" exists, so Lead creation cannot fail on it | Scenario 3 | Ready |
| TC-38-16 | Standard Duplicate Rules active | EG | CIT | Manual | Standard Lead and Contact duplicate rules on | Matching and creation run without a duplicate-rule error | Technical notes | Ready |
| TC-38-17 | Apex coverage | CL | CIT | Auto | `RunLocalTests` in the `salesforce` CI job | Org coverage ≥ 75%; all tests pass | CLAUDE.md | Ready |
| TC-38-18 | Same person, same event, two batches | DT R2 | CIT | Auto (Apex) | 2 captures with the same email and name, same event, sent one after the other; phone given only once | One Lead; two `Lead_Capture__c` linked to it | ADR-016 | Ready |
| TC-38-19 | Same person, two events | DT R2 | CIT | Auto (Apex) | Same email and name, events E1 then E2 | One Lead; two `Lead_Capture__c` linked to it | ADR-016 | Ready |
| TC-38-20 | Same first and last name, different emails | DT R3 | CIT | Auto | 2 captures, same event, `jane.a@example.com` and `jane.b@example.com` | Two Leads | ADR-016 | Ready |
| TC-38-21 | Capture without phone | DT R3 | CIT | Auto | First name, last name and unknown email, no phone | Lead created with an empty phone and linked to the capture | ADR-016 | Ready |
| TC-38-22 | Shared address, another name | DT R7 | CIT | Auto (Apex) | Lead Jane Doe `info@example.com`, then a capture of Kofi Mensah with the same email. Same check with a Contact Jane Doe | Linked to Jane Doe, whose record is unchanged; no Lead created; the capture keeps the name Kofi Mensah; `Name_Differs__c` is ticked | ADR-016 | Ready |
| TC-38-23 | Name written differently | EP | CIT | Auto (Apex) | Lead `José Doe`; captures `jose DOE` and ` José  Doe ` with the same email | Both linked to the existing Lead; `Name_Differs__c` is not ticked | ADR-016 | Ready |
| TC-38-24 | No first name in the CRM | EP | CIT | Auto (Apex) | Contact with the last name `Doe` only; capture Jane Doe with the same email | Linked to the Contact | ADR-016 | Ready |
| TC-38-25 | Several records share an address | DT R2 | CIT | Auto (Apex) | Contact Jane Doe and Lead Kofi Mensah, both `info@example.com`; capture of Kofi Mensah with the same email | Linked to the Lead Kofi Mensah, not to the Contact | ADR-016 | Ready |
| TC-38-26 | Check-in of an unknown person | DT R3 | CIT | Auto (Apex) | `CHECK_IN` capture with an unknown email, no consent | One Lead created and linked; `Consent__c` unticked and `Consent_At__c` empty | ADR-016 | Ready |

## 10. CA-40 · Export captures to CSV

Test conditions: format and encoding, escaping, formula injection, empty values, number of rows, event isolation, columns.

| ID | Test case | Technique | Level | Mode | Preconditions / data | Expected result | Trace | Status |
|---|---|---|---|---|---|---|---|---|
| TC-40-01 | Export of an event | EP | CIT | Auto | Event with 3 captures | UTF-8 CSV; header row with the columns of the canonical contract (CA-16); 3 data rows | Scenario | Ready |
| TC-40-02 | Event without captures | BVA | CT | Auto | 0 captures | Header row only | EG | Ready |
| TC-40-03 | Event with one capture | BVA | CT | Auto | 1 capture | Header + 1 row | EG | Ready |
| TC-40-04 | Comma in a value | EP | CT | Auto | Company `Acme, Inc.` | Field quoted; a CSV parser reads `Acme, Inc.` | Scenario (commas) | Ready |
| TC-40-05 | Double quote in a value | EP | CT | Auto | Notes `Said "call me"` | Field quoted, inner quotes doubled; read back unchanged | EG | Ready |
| TC-40-06 | Line breaks | EP | CT | Auto | Notes with LF, then with CRLF | Field quoted; the parser still sees one record per capture | Scenario (line breaks) | Ready |
| TC-40-07 | Accents and other scripts | EP | CT | Auto | `Kouassi Aké`, `Łukasz`, `北京`, `مرحبا`, emoji | Bytes preserved in UTF-8; read back unchanged | Scenario (UTF-8) | Ready |
| TC-40-08 | Byte order mark | EP | CT | Auto | Any export | File starts with the UTF-8 byte order mark; accents are correct in Excel | EG | Ready |
| TC-40-09 | Formula injection | EP | CT | Auto | Values starting with `=`, `+`, `-`, `@`, tab, carriage return, line feed (for example `=HYPERLINK(...)`) | Each value is neutralised so a spreadsheet shows it as text | Technical notes (known gap) | Ready |
| TC-40-10 | Phone number starting with `+` | EG | CT | Auto | Phone `+1 202 555 0143` | Unchanged in the phone column if it is a real number; any other value starting with `+` is neutralised | EG | Ready |
| TC-40-11 | Empty and missing values | EP | CT | Auto | No phone, no notes | Empty cells; every row has the same number of columns | EG | Ready |
| TC-40-12 | `clientCaptureId` column | CL | CT | Auto | Any export | Column present, one value per row | ADR-004 | Ready |
| TC-40-13 | Event isolation | EP | CIT | Auto | Events E1 (org A) and E2 (org B) | Export of E1 holds only E1 captures; with the key of org A, the export of E2 answers 404 | ADR-009 | Ready |
| TC-40-14 | Check-in captures | EP | CIT | Auto | Event with LEAD and CHECK_IN captures | Included, with a `type` column (`LEAD`, `CHECK_IN`) | ADR-009 | Ready |
| TC-40-15 | Round trip | EP | CIT | Auto | 50 generated captures mixing every case above | Parsing the file gives back exactly the source values (except neutralised formulas) | Scenario | Ready |
| TC-40-16 | HTTP response | CL | CIT | Auto | Export endpoint | `Content-Type: text/csv; charset=utf-8`; attachment file name without personal data | EG | Ready |
| TC-40-17 | Export without a valid API key | EP | CIT | Auto | No key, an unknown key, a revoked key | 401; no data; the key is not in the logs | ADR-008 | Ready |
| TC-40-18 | Closed by default | EP | CIT | Auto | No key; health check, then an address that does not exist | Health check: 200 (Render uses it); any other address: 401 | ADR-008 | Ready |
| TC-40-19 | Separator | EP | CIT | Auto | `separator` missing, `COMMA`, `SEMICOLON`; values with a comma and with a semicolon | Comma by default; the file is read back unchanged with both separators | API contract | Ready |
| TC-40-20 | Unknown parameter value | EP | CIT | Auto | `status=DONE`, then `separator=TAB` | 400 with the code `INVALID_REQUEST` | API contract | Ready |
| TC-40-21 | Database down | EG | CIT | Auto | The database stops, then a request arrives with a key | 503 with the code `HUB_UNAVAILABLE`, not 401 or 500 | API contract | Ready |

## 11. CA-72 · Application shell, routing and navigation

Test conditions: session guard, offline start, navigation bar, lazy loading, unknown routes, MVP scope of routes.

**Decision table (guard):**

| Rule | Session | Network | Route asked | Expected |
|---|---|---|---|---|
| R1 | none | any | any protected route | `/join` |
| R2 | valid | off | `/` | `/home`, no blocking network call |
| R3 | valid | on | `/` | `/home` |
| R4 | revoked | any | protected route | `/join` |
| R5 | any | any | unknown route | 404 page |

| ID | Test case | Technique | Level | Mode | Preconditions / data | Expected result | Trace | Status |
|---|---|---|---|---|---|---|---|---|
| TC-72-01 | First launch without a session | DT R1 | CIT | Auto | No token | Opening the app → `/join` | Scenario 1 | Ready |
| TC-72-02 | Deep link without a session | DT R1 | CIT | Auto | No token; open `/leads` | → `/join` | Scenario 1 | Ready |
| TC-72-03 | Valid session offline | DT R2 | CIT | Auto | Session stubbed (real tokens come with CA-19); HTTP mocked offline | Home shown; no HTTP request is awaited before the first render | Scenario 2 | Ready |
| TC-72-04 | Valid session online | DT R3 | CIT | Auto | Session stubbed | → `/home` | Scenario 2 | Ready |
| TC-72-05 | Revoked session | DT R4 | CIT | Auto | Session stubbed as revoked | → `/join` | ADR-008 | Ready |
| TC-72-06 | Unknown route | DT R5 | CIT | Auto | `/does-not-exist` | 404 page with a way back home | Scope (404) | Ready |
| TC-72-07 | Bottom navigation | CL | CIT | Auto | Valid session | Home, Leads, Scan (central), Sync, Settings each open their route; the active item is marked | Scope (navigation bar) | Ready |
| TC-72-08 | Lazy loading | CL | CT | Auto | `ng build scan` output | Each feature route is its own lazy chunk | Scope (lazy routes) | Ready |
| TC-72-09 | Offline navigation on a real phone | DT R2 | AT | Manual | Installed app, airplane mode | Every MVP screen opens without a network error | Scenario 2 | Ready |
| TC-72-10 | `/join` with a valid session | EG | CIT | Auto | Valid session; open `/join` | Home. The link of another event is tested with CA-79, which reads the invitation (decided on 31/12) | EG | Ready |
| TC-72-11 | Access by role | DT | CIT | Auto | One role, `scanner` | A scanner reaches every MVP route, including `/check-in` | Scenario Outline | Ready |
| TC-72-12 | V2 route `/stand` | EP | CIT | Auto | MVP build | `/stand` is not registered → 404 | CA-100 scope (V2 excluded) | Ready |

## 12. CA-84 · Front-end unit tests and coverage threshold in CI

Test conditions: headless run, coverage threshold boundaries, scope of the measure, report.

Threshold: 80% of the lines and of the branches, for all the web code (decided on 31/12). Values are given with the two decimals the coverage report shows. For TC-84-01 to 03, the threshold is moved around the coverage of the day: the code is too small to reach 79.99% or 80.01%.

| ID | Test case | Technique | Level | Mode | Preconditions / data | Expected result | Trace | Status |
|---|---|---|---|---|---|---|---|---|
| TC-84-01 | Coverage just below the threshold | BVA | ST | Manual (test PR) | Coverage 79.99% | `web` job fails; `ci-status` red | Scenario | Ready |
| TC-84-02 | Coverage at the threshold | BVA | ST | Manual (test PR) | Coverage 80.00% | `web` job passes | Scenario | Ready |
| TC-84-03 | Coverage just above | BVA | ST | Manual (test PR) | Coverage 80.01% | `web` job passes | Scenario | Ready |
| TC-84-04 | Scope of the measure | CL | CT | Manual | Coverage configuration | The threshold applies to all the code of each project, files without a test included | Scope | Ready |
| TC-84-05 | Failing test | EP | ST | Manual (test PR) | One failing assertion, coverage above threshold | `web` job fails | EG | Ready |
| TC-84-06 | Headless run of the three projects | CL | ST | Auto | CI | `ng test shared`, `scan` and `console` run without watch and without a visible browser | Scope | Ready |
| TC-84-07 | Coverage report published | CL | ST | Manual | CI run | The coverage report is available as a job artifact | Scope | Ready |

## 13. Answered questions

All questions were answered by Olawalé on 25/12/2026. He also validated the business answers and their 14 test cases that day; Esther is informed.

| OQ | Answer | Validated by | Source |
|---|---|---|---|
| OQ-01 | Answer ERROR without calling the CRM, except after `DELIVERY_EXPIRED` | Olawalé | ADR-015 |
| OQ-02 | Refuse both lines, not the batch | Olawalé | CA-16 |
| OQ-03 | Lower case in the hub; Salesforce field case-insensitive | Olawalé | CA-16, CA-36 |
| OQ-04 | Empty: 400. More than 200: 413. The phone splits its queue into batches of 200 | Olawalé | CA-16 |
| OQ-05 | Keep pending and alert at once | Olawalé | ADR-015 |
| OQ-06 | 1 min, 5 min, then hourly; alert after 5 failures; refused after 24 h | Olawalé | ADR-015 |
| OQ-07 | Same name first, then a Contact before a Lead, then the most recently modified | Olawalé | ADR-016 |
| OQ-08 | The email is required: a capture without email is refused. The phone is optional | Olawalé | ADR-016 |
| OQ-09 | Yes, trim and lower case | Olawalé | ADR-016 |
| OQ-10 | `[Not provided]` in Salesforce, empty elsewhere | Olawalé | ADR-016 |
| OQ-11 | With a byte order mark | Olawalé | CA-40 |
| OQ-12 | Neutralise everything except a real number in the phone column | Olawalé | CA-40 |
| OQ-13 | Yes, with a `type` column | Olawalé | CA-40 |
| OQ-14 | Same event: home. Another event: offer to leave the first one | Olawalé | CA-72, CA-79 |
| OQ-15 | One role, `scanner`, with access to check-in; `/stand` in V2 | Olawalé | CA-72 |

## 14. Traceability matrix

Every Gherkin scenario of every Sprint 1 story is traced to at least one test case.

| Story | Gherkin scenario | Test cases |
|---|---|---|
| CA-12 | The org is ready for development | TC-12-01 to TC-12-10, TC-12-13 |
| CA-14 | The hub starts and exposes its contract | TC-14-01, TC-14-02, TC-14-04, TC-14-05 |
| CA-15 | The application is installable and works offline | TC-15-03, TC-15-04, TC-15-05, TC-15-08 |
| CA-31 | Same capture sent twice | TC-31-02, TC-31-03, TC-31-09, TC-31-11 |
| CA-31 | Final status read by the phone | TC-31-25 |
| CA-31 | Status of an unknown capture | TC-31-26, TC-31-27 |
| CA-31 | Invalid capture refused alone | TC-31-13, TC-31-19, TC-31-21 to TC-31-24 |
| CA-31 | No open API online | TC-31-31 |
| CA-35 | Token obtained and renewed | TC-35-01 to TC-35-04 |
| CA-35 | Missing or invalid secret | TC-35-06, TC-35-07, TC-35-08, TC-35-14, TC-35-15 |
| CA-36 | Capture object deployed | TC-36-01 to TC-36-04, TC-36-06, TC-36-08 to TC-36-10 |
| CA-37 | Batch of 250 captures | TC-37-06, TC-37-08, TC-37-09, TC-37-14 |
| CA-37 | One record in error | TC-37-10 |
| CA-38 | Existing Contact | TC-38-01, TC-38-02 |
| CA-38 | Existing Lead | TC-38-03, TC-38-04 |
| CA-38 | Unknown person | TC-38-05, TC-38-15 |
| CA-38 | Same person scanned twice | TC-38-12, TC-38-18, TC-38-19 |
| CA-38 | Same person with two emails | TC-38-20 |
| CA-38 | Two people share an address | TC-38-22, TC-38-25 |
| CA-40 | Exporting an event | TC-40-01, TC-40-04, TC-40-06, TC-40-07, TC-40-15 |
| CA-72 | First launch without a session | TC-72-01, TC-72-02 |
| CA-72 | Valid session offline | TC-72-03, TC-72-09 |
| CA-72 | Access by role (Scenario Outline) | TC-72-11, TC-72-12  |
| CA-84 | Insufficient coverage | TC-84-01 |

**Cases beyond the Gherkin** (from technical notes, ADRs or error guessing) are traced in the *Trace* column of each table. The ones that reveal a missing acceptance criterion should become Gherkin scenarios in Jira:

- CA-31: edited capture resent (TC-31-04, TC-31-05);
- CA-37: 200 and 201 captures (TC-37-04, TC-37-05);
- CA-38: capture without email (TC-38-10);
- CA-40: formula injection (TC-40-09).

## 15. Summary

| Story | Cases | Auto | Manual | Blocked (OQ) |
|---|---|---|---|---|
| CA-12 | 16 | 0 | 16 | 0 |
| CA-14 | 10 | 10 | 0 | 0 |
| CA-15 | 9 | 3 | 6 | 0 |
| CA-31 | 31 | 31 | 0 | 0 |
| CA-35 | 16 | 13 | 3 | 0 |
| CA-36 | 11 | 4 | 7 | 0 |
| CA-37 | 22 | 21 | 1 | 0 |
| CA-38 | 26 | 24 | 2 | 0 |
| CA-40 | 21 | 21 | 0 | 0 |
| CA-72 | 12 | 11 | 1 | 0 |
| CA-84 | 7 | 1 | 6 | 0 |
| **Total** | **181** | **139** | **42** | **0** |
