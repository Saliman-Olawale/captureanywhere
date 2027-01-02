# Sprint 2 test cases

Test specification of the Sprint 2 stories. The [Sprint 2 test plan](test-plan-s2.md) holds the approach, the risks and the entry and exit criteria.

- **Sprint:** S2 · Online MVP: event, scan, multi-CRM (02/01/2027 → 15/01/2027)
- **Jira:** CA-353
- **Stories:** CA-86, CA-85, CA-73, CA-76, CA-93, CA-17, CA-95, CA-79, CA-19, CA-74, CA-29, CA-24, CA-25, CA-26, CA-22, CA-30, CA-53, CA-261, and the cases left open by Sprint 1 (section 20)
- **Test basis:** Gherkin criteria and sub-tasks in Jira, ADR-004, 005, 007 to 009, 011, 015 to 018, the [API contract](api/openapi-v1.yaml), the [mockup](mockup/README.md), the business rules RG-01 to RG-17 of the functional specification
- **Author:** Olawalé Saliman · **Review:** 02/01/2027, by Olawalé Saliman; Esther Muthiora is informed

## 1. Conventions

Identifiers, levels, techniques and data rules are those of Sprint 1 ([section 1](test-cases-s1.md#1-conventions)). In short:

| Column | Values |
|---|---|
| Technique | EP equivalence partitioning, BVA boundary values, DT decision table, STT state transition, EG error guessing, CL checklist |
| Level | CT component, CIT component integration, ST system, SIT with the real Salesforce, AT acceptance on a real org or phone |
| Mode | Auto (runs in the CI), Manual, or Manual (test PR): a pull request made to fail, never merged |
| Priority | **1**: run before the story is merged. **2**: run last; may be moved with a written reason if time is short |
| Status | *Ready*: the expected result is known. *OQ-nn*: waits for an answer |

**New in Sprint 2:** the priority column, and the level ST for the Playwright journeys.

**Fixed dates.** Unless a case says otherwise, the event ends on 20 January 2027 in `Africa/Abidjan`. The tests use a simulated clock.

| Limit | Last accepted moment |
|---|---|
| Invitation link | 20 January, 23:59:59 |
| Scanning | 21 January, 23:59:59 |
| Sending what is left | 19 February, 23:59:59 |

## 2. CA-86 · Put the apps online

Test conditions: preview, update, direct links, security headers, access to the hub, size and accessibility limits.

| ID | Test case | Technique | Level | Mode | Priority | Preconditions / data | Expected result | Trace | Status |
|---|---|---|---|---|---|---|---|---|---|
| TC-86-01 | Preview of a pull request | CL | ST | Manual | 1 | PR that changes `web/` | An address is posted in the PR and opens this version of the scan app and of the console; the stable address does not change | Scenario 1 | Ready |
| TC-86-02 | Update after a merge | CL | ST | Manual | 1 | Same PR, merged | The stable address serves the new version, without any manual step | Scope | Ready |
| TC-86-03 | Link opened directly | EP | ST | Manual | 1 | `/j#7Kq2xR9m`, `/leads` and `/does-not-exist`, in a new browser | The app opens each time and shows its own screen or its own "Page not found", never the error page of Cloudflare | Scenario 2 | Ready |
| TC-86-04 | Security headers | CL | ST | Manual | 1 | Answer of both stable addresses | A Content-Security-Policy without `unsafe-inline` for scripts; camera allowed for our own address only; `http://` leads to `https://` | Scope | Ready |
| TC-86-05 | Nothing blocked by mistake | CL | ST | Manual | 1 | Online app, every screen opened, browser console open | No Content-Security-Policy error; fonts, images and calls to the hub work | Scope | Ready |
| TC-86-06 | Who can call the hub from a browser | DT | CIT | Auto | 1 | Origin: stable scan app, another website, none | Accepted; refused by the browser rules (CORS); accepted (Bruno, Salesforce) | Scope | Ready |
| TC-86-07 | Preview calling the hub | DT | CIT | Auto | 2 | Origin: preview of our scan app, preview of another account | Accepted; refused | EG | Ready |
| TC-86-08 | Size limit of the first load | BVA | ST | Manual (test PR) | 2 | Compressed size, limit of 300 kB moved just below, then just above the size of the day | Just below: the build fails and says by how much. Just above: it passes | Scenario 3 | Ready |
| TC-86-09 | Accessibility limit | BVA | ST | Manual (test PR) | 2 | Lighthouse limit moved around the score of the day; target 90 | A score below the limit fails the job | Scope | Ready |
| TC-86-10 | No secret in the build | CL | CT | Auto | 1 | Files of `dist/` | No token, key or password; the only configuration is the address of the hub | CLAUDE.md | Ready |

## 3. CA-85 · Automatic journeys (Playwright) and check of the online hub

Test conditions: both browsers, failure that blocks, offline, hub checked after a deployment.

| ID | Test case | Technique | Level | Mode | Priority | Preconditions / data | Expected result | Trace | Status |
|---|---|---|---|---|---|---|---|---|---|
| TC-85-01 | First journey | EP | ST | Auto | 1 | Production build, simulated hub, phone screen size, Chromium and WebKit | Join, then Home, Leads, Scan, Sync and Settings are shown on both browsers | Scenario 1 | Ready |
| TC-85-02 | A broken journey blocks the merge | EP | ST | Manual (test PR) | 1 | One expected text changed on purpose | `web` and `ci-status` are red; the report names the step that failed | Scenario 2 | Ready |
| TC-85-03 | No call leaves the simulation | EG | ST | Auto | 2 | Call to an address that the simulated hub does not know | The test fails instead of reaching the Internet | Scope | Ready |
| TC-85-04 | Reload offline | STT | ST | Auto | 1 | App opened once, network cut, page reloaded | The app opens. Required on Chromium; tried on WebKit and the result recorded, because Playwright documents service workers on Chromium only. The iPhone is checked by TC-15-05 | CA-284 | Ready |
| TC-85-05 | Hub checked after a deployment | STT | ST | Manual | 1 | Merge that changes the hub; the old version still answers during the deployment | The workflow waits for the new version, then runs `health` and `closed-doors`, all green | CA-348 | Ready |
| TC-85-06 | A door left open is seen | EP | ST | Manual | 1 | A `closed-doors` request pointed at an open address, in a test run | The workflow is red and names the request | CA-348 | Ready |
| TC-85-07 | New version that never arrives | EG | ST | Manual | 2 | Expected version that does not exist | The workflow stops after its time limit and fails with a clear message | CA-348 | Ready |

## 4. CA-73 · Design system

Test conditions: touch areas, contrast, status labels, fonts, labels of the fields.

| ID | Test case | Technique | Level | Mode | Priority | Preconditions / data | Expected result | Trace | Status |
|---|---|---|---|---|---|---|---|---|---|
| TC-73-01 | Touch areas | BVA | ST | Auto | 1 | Every button, field and chip of the Sprint 2 screens, on a 360 px wide screen | Each area measures at least 44×44 px; 43 px fails the test | Scenario 1 | Ready |
| TC-73-02 | Contrast of the texts | BVA | CT | Auto | 1 | Each text and background pair of the colour tokens | At least 4.5:1; at least 3:1 above 24 px | Scenario 2 | Ready |
| TC-73-03 | Status with a text | CL | CT | Auto | 1 | Each value: Hot, Warm, Cold, Synced, Waiting, Error | The badge shows a word, not only a colour | Scenario 3 | Ready |
| TC-73-04 | Fonts offline | STT | ST | Auto | 1 | App opened once, then offline | Same fonts; no font is requested from another website | Scenario 4 | Ready |
| TC-73-05 | Field, label and error linked | CL | CT | Auto | 1 | Field with an error | A screen reader reads the label, then the error; the error is also written, not only red | Scope | Ready |
| TC-73-06 | Same values in both apps | CL | CT | Auto | 2 | Scan app and console | Both read the tokens of `shared`; no colour written directly in a screen | CA-271 | Ready |
| TC-73-07 | Small screen and large text | BVA | AT | Manual | 2 | 320 px wide, then text size at 200% | Nothing is cut and every button stays reachable | EG | Ready |

## 5. CA-76 · French and English

Test conditions: first language, change, memory, missing texts, dates.

| ID | Test case | Technique | Level | Mode | Priority | Preconditions / data | Expected result | Trace | Status |
|---|---|---|---|---|---|---|---|---|---|
| TC-76-01 | First language | EP | CIT | Auto | 1 | Browser in `fr-FR`, `fr-CA`, `en-KE`, `sw-KE` | FR, FR, EN, EN | Scenario 1 | Ready |
| TC-76-02 | Change without a reload | STT | CIT | Auto | 1 | Form half filled, language changed | Every text changes at once; what was typed stays | CA-179 | Ready |
| TC-76-03 | Choice remembered | STT | ST | Auto | 1 | Browser in French, English chosen, app closed and opened | English | Scope | Ready |
| TC-76-04 | Change offline | STT | ST | Auto | 1 | App opened once, then offline | Both languages are available | ADR-018 | Ready |
| TC-76-05 | Key missing in one language | EP | ST | Manual (test PR) | 1 | A key only in `fr.json`, then only in `en.json` | The `web` job fails both times and names the key | CA-180 | Ready |
| TC-76-06 | No text written in a screen | CL | CT | Auto | 1 | Code of both apps | The check finds no untranslated text | Scenario 2 | Ready |
| TC-76-07 | Dates, times and numbers | EP | CT | Auto | 2 | 20 January 2027, 14:05, 1234.5 | Written the French way in FR and the English way in EN | Scope | Ready |
| TC-76-08 | Errors of the hub | EP | CT | Auto | 1 | Each code of the contract, then a code that the app does not know | A translated sentence; for the unknown code, a general sentence, never the code itself | API contract, spec | Ready |

## 6. CA-93 · Open an organisation

Test conditions: creation, administrators, access cut, CRM connection, isolation, secrets.

| ID | Test case | Technique | Level | Mode | Priority | Preconditions / data | Expected result | Trace | Status |
|---|---|---|---|---|---|---|---|---|---|
| TC-93-01 | New organisation | EP | CIT | Auto | 1 | Name, CRM type, email of the administrator | One organisation and one administrator in the database | CA-267 | Ready |
| TC-93-02 | Command run twice | STT | CIT | Auto | 1 | Same values | No duplicate; the command says that it already exists | CA-267 | Ready |
| TC-93-03 | Second administrator | EP | CIT | Auto | 1 | Existing organisation | Two administrators, same organisation. The magic link itself is tested with CA-83 | Scenario 3 | Ready |
| TC-93-04 | Email of an administrator | EP | CIT | Auto | 1 | `abc`; `" Jane@Example.com "`; an email already used in another organisation | Refused; saved as `jane@example.com`; refused with a clear message | EG | Ready |
| TC-93-05 | Access cut, then given back | STT | CIT | Auto | 1 | Two administrators and one event; cut, cut again, give back | Marked as cut, no error the second time, then active again; the event, the scanners and the other administrator do not change | Scenario 4 | Ready |
| TC-93-06 | Salesforce connected | EP | SIT | Manual | 1 | Right credentials of the org | The connection is tested, then saved encrypted | CA-268 | Ready |
| TC-93-07 | Wrong credentials | EP | CIT | Auto | 1 | Wrong secret, on an organisation already connected | Clear refusal; the previous connection is kept | CA-268 | Ready |
| TC-93-08 | Organisation without a CRM | EP | CIT | Auto | 1 | CSV organisation, one capture | `READY_TO_EXPORT`; the capture is in the CSV file | Scenario 1 | Ready |
| TC-93-09 | Each organisation has its own CRM | EP | CIT | Auto | 1 | Two organisations, two Salesforce stubs, one capture each | Each stub receives its own capture only | RG-02 | Ready |
| TC-93-10 | No secret shown | EG | CIT | Auto | 1 | Every command, success and failure | Secrets and personal data are neither on the screen, nor in the logs, nor in the history of the terminal | CA-268 | Ready |
| TC-93-11 | Documentation closed online | DT | CIT | Auto | 1 | Swagger and `/v3/api-docs`, with and without the development profile | Without it: 401. With it: 200 | CA-269 | Ready |
| TC-93-12 | Guide followed to the letter | CL | AT | Manual | 2 | A new organisation, the guide only | It is ready without asking anything to the developer | CA-269 | Ready |
| TC-93-13 | Memory in the log | CL | ST | Manual | 2 | Hourly job, on Render | One line `Memory used: x MB of y MB`, without personal data; the value is in the report (risk R8 of Sprint 1) | CA-325 | Ready |

## 7. CA-17 · Create an event and stop it on time

Test conditions: creation, names, dates, time zones, both limits at the end.

| ID | Test case | Technique | Level | Mode | Priority | Preconditions / data | Expected result | Trace | Status |
|---|---|---|---|---|---|---|---|---|---|
| TC-17-01 | Valid event | EP | CIT | Auto | 1 | Key of an organisation, name, dates, time zone | 201 with the id, the organisation, its CRM type and the invitation link | Scenario 1 | Ready |
| TC-17-02 | Order of the dates | BVA | CIT | Auto | 1 | End: the day before the start, the same day, the day after | 400 `END_BEFORE_START`, nothing saved; 201; 201 | Scenario 2 | Ready |
| TC-17-03 | Name | BVA | CIT | Auto | 1 | Empty, spaces, 1, 80 and 81 characters | Refused, refused, accepted, accepted, refused, with the field | API contract | Ready |
| TC-17-04 | Missing or impossible values | EP | CIT | Auto | 1 | Each field missing in turn; 30 February | 400, with the field | API contract | Ready |
| TC-17-05 | Time zone | EP | CIT | Auto | 1 | `Africa/Abidjan`, `Abidjan`, empty | Accepted, refused, refused | API contract | Ready |
| TC-17-06 | Organisation of the key only | EG | CIT | Auto | 1 | Body with the id of another organisation | Ignored: the event belongs to the organisation of the key | ADR-009 | Ready |
| TC-17-07 | Last moment to scan | BVA | CT | Auto | 1 | Last day 20 January, Africa/Abidjan; 21 January 23:59:59, then 22 January 00:00:01 | Scanning allowed, then closed | Scenarios 3 and 4, RG-09 | Ready |
| TC-17-08 | Event in another time zone | BVA | CT | Auto | 1 | Last day 20 January, America/New_York, phone set to Abidjan; 22 January 04:59:59, then 05:00:01 in Abidjan | Allowed, then closed | CA-163 | Ready |
| TC-17-09 | Clock change during the last hours | BVA | CT | Auto | 2 | Last day 27 March 2027, Europe/Paris; 28 March 23:59:59, then 29 March 00:00:01, local time | Allowed, then closed: the rule is the end of the next day, which lasts 23 hours here | EG | Ready |
| TC-17-10 | Capture made in time, sent late | BVA | CIT | Auto | 1 | Captured on 21 January; sent on 19 February 23:59:59, then on 20 February 00:00:01 (Abidjan) | Accepted; refused with 401 | Scenario 4, RG-09 | Ready |
| TC-17-11 | Capture made after the limit | EP | CIT | Auto | 2 | `capturedAt` on 22 January | Refused alone, with the field `capturedAt`; the rest of the batch is accepted | EG | Ready |
| TC-17-12 | Event not started yet | EP | CT | Auto | 2 | The day before the first day | Scanning allowed | EG | Ready |
| TC-17-13 | What the scanner sees | STT | ST | Auto | 1 | App opened on 21, then on 22 January, with 2 captures waiting | 21: scanning works. 22: a message says that the event is over, the scan is closed, the 2 captures are still sent | Scenarios 3 and 4 | Ready |
| TC-17-14 | Limit reached during a capture | STT | ST | Auto | 2 | Form opened at 23:59, saved at 00:01 | The capture is saved with the time of the scan, and accepted by the hub | EG | Ready |

## 8. CA-95 · Create an event through the API

Test conditions: creation, second call, isolation, key.

| ID | Test case | Technique | Level | Mode | Priority | Preconditions / data | Expected result | Trace | Status |
|---|---|---|---|---|---|---|---|---|---|
| TC-95-01 | Creation by a CRM | EP | CIT | Auto | 1 | Valid key, `crmEventRef` 701XX0000001 | 201, event id and invitation link | Scenario 1 | Ready |
| TC-95-02 | Same call again | STT | CIT | Auto | 1 | Same reference, same values | 200, same id and same link; one event in the database | Scenario 2, RG-11 | Ready |
| TC-95-03 | New name and new dates | STT | CIT | Auto | 1 | Event with 2 phones and 3 captures; new name, dates moved by a week | 200; name and dates changed; same id, same link, 2 phones, 3 captures | Scenario 3 | Ready |
| TC-95-04 | Another time zone in the second call | EP | CIT | Auto | 1 | Africa/Abidjan, then Europe/Paris | The event stays in Africa/Abidjan; the answer shows it | Scope | Ready |
| TC-95-05 | Wrong new dates | EP | CIT | Auto | 1 | End before the start, and a new name | 400; neither the dates nor the name change | Scenario 4 | Ready |
| TC-95-06 | Same reference in two organisations | EP | CIT | Auto | 1 | Keys of organisations A and B | Two events; B can neither read nor change the one of A | CA-294 | Ready |
| TC-95-07 | No reference | EP | CIT | Auto | 2 | Same body twice, without `crmEventRef` | Two events | API contract | Ready |
| TC-95-08 | Two calls at the same time | EG | CIT | Auto | 1 | Same new reference | One event; both answers have the same link; never a 500 | EG | Ready |
| TC-95-09 | Length and letter case of the reference | BVA | CIT | Auto | 2 | Empty, 1, 255 and 256 characters; two references that differ only by letter case | Refused, accepted, accepted, refused; two events, because letter case matters in a 15-character Salesforce id | API contract, EG | Ready |
| TC-95-10 | Key missing, unknown or revoked | EP | CIT | Auto | 1 | The three cases | 401, nothing created or changed | Scenario 5 | Ready |
| TC-95-11 | Key created | CL | CIT | Auto | 1 | Command of our team | Shown once; only its hash is in the database; never in the logs | CA-293 | Ready |
| TC-95-12 | Key revoked | STT | CIT | Auto | 1 | Two keys of one organisation, one revoked | The next call with it gets a 401; the other key still works | CA-293 | Ready |
| TC-95-13 | Token of a phone | EG | CIT | Auto | 1 | `POST /events` with the token of a scanner | 401: a phone cannot create an event | ADR-008 | Ready |
| TC-95-14 | Event postponed after its end | STT | CIT | Auto | 2 | Event over, then dates moved to next week | The same link works again; phones already registered learn the new dates at their next refresh | EG | Ready |

## 9. CA-79 · Join with the invitation link

Test conditions: secret, validity, replacement, other event, offline, real phones.

| ID | Test case | Technique | Level | Mode | Priority | Preconditions / data | Expected result | Trace | Status |
|---|---|---|---|---|---|---|---|---|---|
| TC-79-01 | Secret of the link | CL | CT | Auto | 1 | 1,000 links | All different; at least 128 random bits each | Scope | Ready |
| TC-79-02 | Join | EP | CIT | Auto | 1 | Valid link, name "Amina" | 201: scanner, event and tokens; one registered phone | Scenario 1 | Ready |
| TC-79-03 | Life of the link | BVA | CIT | Auto | 1 | Last day 20 January, Abidjan; 20 January 23:59:59, then 21 January 00:00:01 | Accepted, then 404. Phones already registered still scan on 21 January | RG-10 | Ready |
| TC-79-04 | Link replaced | STT | CIT | Auto | 1 | New link made while 2 phones are registered | Old link: 404. New link: works. Both phones stay active | Scenario 2 | Ready |
| TC-79-05 | No difference between unknown, replaced and expired | EG | CIT | Auto | 1 | The three cases | Same answer, `INVITATION_NOT_VALID` | API contract | Ready |
| TC-79-06 | Name of the scanner | BVA | CIT | Auto | 1 | Empty, spaces, 1, 80 and 81 characters, `Aké N'Guessan` | Refused, refused, accepted, accepted, refused, accepted | API contract | Ready |
| TC-79-07 | Secret well kept | CL | CIT | Auto | 1 | Database and logs after a creation, a join and a refusal | Hash and encrypted copy only; the secret is in no log | CA-164 | Ready |
| TC-79-08 | Journey on the phone | EP | ST | Auto | 1 | Link opened, name typed | Home, with the name of the event; one step only | Scenario 1 | Ready |
| TC-79-09 | Message of an old link | EP | ST | Auto | 1 | Replaced link, in FR and EN | "Invitation expired", and advice to ask for the new link | Scenario 2 | Ready |
| TC-79-10 | Link of another event | DT | ST | Auto | 1 | Phone on event A, link of event B; choice: stay, then leave | Stay: nothing changes. Leave: the phone joins B and keeps nothing of A | Scenario 3 | Ready |
| TC-79-11 | Other event, captures waiting | DT | ST | Auto | 1 | Same, with 2 captures not sent | The app refuses to leave A, says why and offers to synchronise; the 2 captures are still there | RG-15 | Ready |
| TC-79-12 | Same link opened again | EP | ST | Auto | 1 | Phone already on this event | Home opens; no second registration | TC-72-10 | Ready |
| TC-79-13 | Same phone registered twice | STT | CIT | Auto | 2 | Same `deviceId`, same event, another name | One registration, with the last name; the old refresh token no longer works | EG | Ready |
| TC-79-14 | Join without a network | EP | ST | Auto | 1 | Link opened once, then offline when the name is sent | Message "no network"; the link and the name are kept, and a second try works | EG | Ready |
| TC-79-15 | Hub asleep | EG | ST | Auto | 1 | Simulated answer after 100 seconds; button pressed twice | A waiting message, then home; one registration only | Render free | Ready |
| TC-79-16 | Test button removed | CL | ST | Auto | 1 | Production build | "Start a test session" no longer exists; without an invitation, no access | Scope | Ready |
| TC-79-17 | Real phone, link received by WhatsApp | EP | AT | Manual | 1 | Android, then iPhone | The app opens, joins and keeps its session after being closed | Scenario 1 | Ready |
| TC-79-18 | iPhone, app on the Home Screen | STT | AT | Manual | 1 | Link opened in Safari, app added to the Home Screen as the page asks, opened from there, link pasted | The scanner joins in the installed app, which keeps its session. Safari and the installed app do not share their storage, by design of iOS | EG | Ready |
| TC-79-19 | Link pasted | EP | ST | Auto | 1 | Complete link, link with spaces around it, other text | Joins, joins, clear message | EG | Ready |
| TC-79-20 | Secret never sent with an address | EG | ST | Auto | 1 | Link `/j#<secret>` opened, every call of the browser recorded | The secret is in no address called; only the body of `POST /scanners` holds it; the address bar no longer shows it | ADR-008 | Ready |

## 10. CA-19 · Stay signed in

Test conditions: tokens, both durations, refusal, offline, return after the event.

| ID | Test case | Technique | Level | Mode | Priority | Preconditions / data | Expected result | Trace | Status |
|---|---|---|---|---|---|---|---|---|---|
| TC-19-01 | Tokens given at the join | CL | CIT | Auto | 1 | Phone that has just joined | Access token of 900 seconds, with its event and its scanner; `/captures` and `/captures/statuses` accept it | CA-167 | Ready |
| TC-19-02 | Life of the access token | BVA | CIT | Auto | 1 | 14 min 59 s, then 15 min 1 s | Accepted, then 401 | ADR-008 | Ready |
| TC-19-03 | Forged tokens | EP | CIT | Auto | 1 | Another signature, no signature (`alg: none`), another environment, changed event | 401 each time | EG | Ready |
| TC-19-04 | Refresh | EP | CIT | Auto | 1 | Access token expired, refresh token valid | New access token; the call succeeds | Scenario 1 | Ready |
| TC-19-05 | Life of the refresh token | BVA | CIT | Auto | 1 | Last day 20 January, Abidjan; 19 February 23:59:59, then 20 February 00:00:01 | Accepted, then refused | Scenario 2, RG-09 | Ready |
| TC-19-06 | Phone cut off | STT | CIT | Auto | 1 | Phone marked as revoked in the database | The refresh is refused; the access token in use stops within 15 minutes | ADR-008 | Ready |
| TC-19-07 | Answer of the refresh lost | STT | CIT | Auto | 1 | Refresh done by the hub, answer never received, refresh asked again | The previous refresh token still works until the new one is used once: the phone is not locked out and its captures leave. After that, the previous one is refused | CA-167 | Ready |
| TC-19-08 | Event taken from the token | EG | CIT | Auto | 1 | Token of event A, capture id that belongs to event B | Refused; nothing changes in B | ADR-009 | Ready |
| TC-19-09 | Tokens well kept | CL | CIT | Auto | 1 | Database and logs | Hash of the refresh token only; no token in the logs | ADR-011 | Ready |
| TC-19-10 | Test scanner removed | CL | CIT | Auto | 1 | Hub with and without the development profile, no token | 401 both times. Replaces TC-31-31 | CA-167 | Ready |
| TC-19-11 | Next day, offline | STT | ST | Auto | 1 | Joined, closed, opened 24 hours later offline | Still signed in; a capture can be saved | Scenario 1 | Ready |
| TC-19-12 | Next day, on real phones | STT | AT | Manual | 1 | Android and iPhone, airplane mode, the next morning | Same result | Scenario 1 | Ready |
| TC-19-13 | Network back with an expired token | STT | ST | Auto | 1 | 3 captures waiting, access token expired | One refresh, then the 3 captures leave, without any action | Scenario 1, CA-169 | Ready |
| TC-19-14 | Phone back 20 days after the event | STT | ST | Auto | 1 | 4 captures waiting | The 4 captures are sent; scanning stays closed | Scenario 2 | Ready |
| TC-19-15 | Phone back after 30 days | STT | ST | Auto | 2 | 4 captures waiting | They cannot be sent; the app says so and does not delete them | EG | Ready |
| TC-19-16 | Phone with a wrong clock | EG | ST | Auto | 2 | Clock one day early, then one day late, token still valid for the hub | The captures leave: the answer of the hub decides, not the clock of the phone | EG | Ready |

## 11. CA-74 · API client, token and state of the app

Test conditions: contract, one refresh, refusal, network, nothing useless, no data in the logs.

| ID | Test case | Technique | Level | Mode | Priority | Preconditions / data | Expected result | Trace | Status |
|---|---|---|---|---|---|---|---|---|---|
| TC-74-01 | Contract changed without a new client | EP | ST | Manual (test PR) | 1 | One field added to the OpenAPI file | The `web` job fails and says which command to run | Scenario 3 | Ready |
| TC-74-02 | Token sent to the hub only | EP | CT | Auto | 1 | Call to the hub, then to another address | Header on the first one only | EG | Ready |
| TC-74-03 | One refresh for several calls | STT | CIT | Auto | 1 | 3 calls refused together | 1 refresh; the 3 calls are sent again and succeed | Scenario 1 | Ready |
| TC-74-04 | Refresh refused | STT | CIT | Auto | 1 | 401 on the refresh, 2 captures waiting | Session closed, "Join" shows "Invitation revoked"; the 2 captures are still in the queue | Scenario 2 | Ready |
| TC-74-05 | Refresh impossible | EP | CIT | Auto | 1 | No network, time-out, 503 | The session stays open; tried again later | EG | Ready |
| TC-74-06 | Still refused after the refresh | EG | CIT | Auto | 1 | 401, refresh accepted, 401 again | One new try only, no endless loop | EG | Ready |
| TC-74-07 | Network signal | STT | CT | Auto | 1 | `offline`, then `online` | The signal and the banner follow | Scope | Ready |
| TC-74-08 | No useless call | EG | CIT | Auto | 1 | App open for 10 minutes, nothing waiting | No call to the hub, so that it can sleep | Scope | Ready |
| TC-74-09 | Nothing personal in the browser console | EG | ST | Auto | 1 | Complete journey, with an error | No name, email, phone or token | Scope | Ready |
| TC-74-10 | Answer with something new | EP | CT | Auto | 2 | Unknown field, unknown status | Field ignored; status shown as "unknown"; no crash | API contract | Ready |

## 12. CA-29 · Encrypted queue on the phone

Test conditions: save, encryption, closing, states, failure of the storage.

**States of a capture on the phone:**

| Current state | Event | Next state |
|---|---|---|
| (none) | Capture saved | PENDING |
| PENDING | Send starts | SENDING |
| SENDING | No network, time-out, 503, app closed | PENDING |
| SENDING | The hub answers with a status | RECEIVED, IN_CRM, READY_TO_EXPORT or ERROR, as answered |
| RECEIVED | Status read | IN_CRM, READY_TO_EXPORT or ERROR |
| RECEIVED | The hub does not know this id | PENDING |
| ERROR | Corrected, or sent again after `DELIVERY_EXPIRED` | PENDING |

| ID | Test case | Technique | Level | Mode | Priority | Preconditions / data | Expected result | Trace | Status |
|---|---|---|---|---|---|---|---|---|---|
| TC-29-01 | Write, then read | EP | CIT | Auto | 1 | Complete capture, with accents and an emoji | Read back identical | CA-256 | Ready |
| TC-29-02 | Nothing readable | EG | ST | Auto | 1 | Raw content of the storage, after 2 identical contacts | No name, company, email, phone or note; the two records differ (a new random value each time) | Scenario 2 | Ready |
| TC-29-03 | Key that cannot leave | EG | CT | Auto | 1 | Attempt to export the key | Refused by the browser | ADR-005 | Ready |
| TC-29-04 | 20 captures, app closed | STT | ST | Auto | 1 | Offline, 20 captures, app closed and opened | 20 captures, "Pending" | Scenario 1 | Ready |
| TC-29-05 | Same on real phones | STT | AT | Manual | 1 | Android and iPhone, airplane mode, phone restarted | Same result | Scenario 1, CA-258 | Ready |
| TC-29-06 | Allowed changes of state | STT | CT | Auto | 1 | Each line of the table above | The state changes as written | CA-257 | Ready |
| TC-29-07 | Forbidden changes of state | STT | CT | Auto | 1 | `PENDING` → `IN_CRM`; `IN_CRM` → `RECEIVED`; `ERROR` → `IN_CRM` | Refused; the state does not change | CA-257 | Ready |
| TC-29-08 | App closed during a send | STT | ST | Auto | 1 | State `SENDING`, app closed and opened | Back to `PENDING`, then sent; one row in the hub | CA-257 | Ready |
| TC-29-09 | Storage full | EG | ST | Auto | 1 | Write refused by the browser | A message; the form stays filled; "saved" is never shown | CA-256 | Ready |
| TC-29-10 | Key lost | EG | CIT | Auto | 2 | Key deleted, captures still there | Clear message, no crash; new captures work | EG | Ready |
| TC-29-11 | Identifier of a capture | CL | CT | Auto | 1 | Capture saved, edited, app opened again | UUID v4 created once, never changed | RG-01 | Ready |
| TC-29-12 | App open twice | EG | ST | Auto | 2 | Two tabs, one capture in each, network back | Both captures sent, each one once | EG | Ready |

## 13. CA-24 · Type a contact by hand

Test conditions: required fields, email, lengths, same rules as the hub.

| ID | Test case | Technique | Level | Mode | Priority | Preconditions / data | Expected result | Trace | Status |
|---|---|---|---|---|---|---|---|---|---|
| TC-24-01 | Smallest contact | EP | ST | Auto | 1 | First name, last name, email | Saved, source `MANUAL` | Scenarios 1 and 2 | Ready |
| TC-24-02 | Each required field missing | EP | CIT | Auto | 1 | First name, last name, then email: empty, only spaces | The field is flagged, with the reason; saving is blocked | Scenario 3 | Ready |
| TC-24-03 | Malformed email | EP | CIT | Auto | 1 | `jane`, `jane@`, `jane@example`, `jane doe@example.com` | The field is flagged; saving is blocked | Scenario 4 | Ready |
| TC-24-04 | Lengths | BVA | CIT | Auto | 1 | The limits of TC-31-19, at the limit and one more | Accepted, then flagged | API contract | Ready |
| TC-24-05 | Spaces at both ends | EP | CT | Auto | 2 | `" Jane "`, `" JANE@example.com "` | Spaces removed before the check | API contract | Ready |
| TC-24-06 | Phone and hub agree | EP | CIT | Auto | 1 | One shared list of valid and invalid contacts, read by both test suites | Same verdict each time: the hub never refuses what the phone accepted | CA-16 | Ready |
| TC-24-07 | Empty optional fields | EP | CT | Auto | 1 | No phone, company or job title | The fields are absent from what is sent, not empty | API contract | Ready |
| TC-24-08 | Way in and keyboards | CL | AT | Manual | 2 | "Type by hand" on the scan screen, real phone | The form opens; email and phone keyboards on the right fields | CA-174 | Ready |

## 14. CA-25 · Qualify the lead

Test conditions: rating, questions, note, nothing mandatory, speed.

| ID | Test case | Technique | Level | Mode | Priority | Preconditions / data | Expected result | Trace | Status |
|---|---|---|---|---|---|---|---|---|---|
| TC-25-01 | Everything filled | EP | ST | Auto | 1 | Hot, three answers, one note | Saved with these values and the time of the scan, not of the save | Scenario 1 | Ready |
| TC-25-02 | Nothing filled | EP | ST | Auto | 1 | Consent only | Saved; no rating, no answer, no note | Scenario 2 | Ready |
| TC-25-03 | Each rating | EP | CIT | Auto | 1 | Hot, Warm, Cold | `HOT`, `WARM`, `COLD` | API contract | Ready |
| TC-25-04 | Codes, not translated words | EP | CT | Auto | 1 | Same answers, app in FR then in EN | The same codes of the contract are sent | API contract | Ready |
| TC-25-05 | Preferred channel | DT | CIT | Auto | 2 | Follow-up meeting: yes, no, no answer; then a change from yes to no | Question shown for yes only; after the change, its answer is not sent | Mockup, screen 6 | Ready |
| TC-25-06 | Length of the note | BVA | CIT | Auto | 1 | 5,000, then 5,001 characters | Accepted, then flagged | API contract | Ready |
| TC-25-07 | Change of mind | STT | CIT | Auto | 2 | Rating chosen, then touched again | No rating: nothing is mandatory | Scenario 2 | Ready |
| TC-25-08 | App closed on this screen | STT | ST | Auto | 1 | Contact read, app closed before the save, then opened | The contact is not lost | CA-252 | Ready |
| TC-25-09 | Same steps offline | EP | ST | Auto | 1 | No network from the start | Saved, "Pending" | CA-252 | Ready |
| TC-25-10 | From the scan to the save | CL | AT | Manual | 1 | 5 captures timed on a real phone | Less than 10 seconds each; the times are in the report | CA-253 | Ready |

## 15. CA-26 · Consent

Test conditions: choice, text and version, refusal in Salesforce, opt-out never removed.

**Decision table (email opt-out in Salesforce):**

| Rule | Consent | Person found | Expected |
|---|---|---|---|
| R1 | refused | nobody: new Lead | Ticked |
| R2 | refused | same email, same name | Ticked |
| R3 | refused | same email, another name | Unchanged |
| R4 | given | any | Unchanged: never unticked |
| R5 | not asked (check-in) | any | Unchanged |

| ID | Test case | Technique | Level | Mode | Priority | Preconditions / data | Expected result | Trace | Status |
|---|---|---|---|---|---|---|---|---|---|
| TC-26-01 | Accepted | EP | CIT | Auto | 1 | The attendee accepts | `given` true, version and time | Scenario 1 | Ready |
| TC-26-02 | Refused | EP | CIT | Auto | 1 | The attendee refuses | `given` false, version and time; the capture is saved, "no marketing follow-up" | Scenario 2 | Ready |
| TC-26-03 | No choice | EP | ST | Auto | 1 | Screen just opened, then "Save" | Nothing is chosen in advance; saving is blocked and says why | CA-254 | Ready |
| TC-26-04 | Text and version | EP | CIT | Auto | 1 | App in FR, then in EN | Text of the language shown; version `2027-01-fr`, then `2027-01-en` | Scope | Ready |
| TC-26-05 | Refused, existing Lead, same name | DT R2 | CIT | Auto (Apex) | 1 | Lead Jane Doe | Opt-out ticked on this Lead | Scenario 2 | Ready |
| TC-26-06 | Refused, existing Contact, same name | DT R2 | CIT | Auto (Apex) | 1 | Contact Jane Doe | Opt-out ticked on this Contact | ADR-016 | Ready |
| TC-26-07 | Refused, new person | DT R1 | CIT | Auto (Apex) | 1 | Unknown email | New Lead, opt-out ticked | Scenario 3 | Ready |
| TC-26-08 | Refused, shared address | DT R3 | CIT | Auto (Apex) | 1 | Lead Jane Doe, capture of Kofi Mensah, `info@example.com` | Jane Doe unchanged; the refusal stays on the capture | Scenario 4 | Ready |
| TC-26-09 | Accepted after a refusal | DT R4 | CIT | Auto (Apex) | 1 | Opt-out already ticked | It stays ticked | Scenario 5, RG-06 | Ready |
| TC-26-10 | Accepted, no opt-out | DT R4 | CIT | Auto (Apex) | 1 | New person, then known person | Opt-out not ticked | EG | Ready |
| TC-26-11 | Check-in | DT R5 | CIT | Auto (Apex) | 1 | `CHECK_IN` capture, no consent asked | Opt-out unchanged: "not asked" is not a refusal | ADR-016 | Ready |
| TC-26-12 | Same new person twice in one batch | EG | CIT | Auto (Apex) | 2 | One capture accepts, the other refuses | One Lead, opt-out ticked | EG | Ready |
| TC-26-13 | 200 captures | BVA | CIT | Auto (Apex) | 1 | Mix of every rule | All right; no Salesforce limit reached | CA-37 | Ready |
| TC-26-14 | Refusal on the real org | EP | SIT | Manual | 1 | Sent by the hub, as the integration user | Opt-out ticked, although this user has no right on Leads | ADR-016 | Ready |

## 16. CA-22 · Scan a vCard

Test conditions: reading of the text, camera, refusal, speed, offline.

| ID | Test case | Technique | Level | Mode | Priority | Preconditions / data | Expected result | Trace | Status |
|---|---|---|---|---|---|---|---|---|---|
| TC-22-01 | vCard 3.0 and 4.0 | EP | CT | Auto | 1 | One complete card of each version | First name, last name, company, job title, email and mobile are right | Scenario 1 | Ready |
| TC-22-02 | Special characters | EP | CT | Auto | 1 | `\,` `\;` `\n`, accents, a name in Arabic | Read as the person wrote them | CA-170 | Ready |
| TC-22-03 | Ways of writing a card | EP | CT | Auto | 1 | Long lines folded, LF or CRLF, lower-case names, `item1.EMAIL` | Same contact | CA-170 | Ready |
| TC-22-04 | Several emails or phones | EP | CT | Auto | 1 | 2 emails, one marked as preferred; a work phone and a mobile | The preferred email, otherwise the first one; the mobile | CA-170 | Ready |
| TC-22-05 | Card without an email | EP | ST | Auto | 1 | Name and company only | The form opens, pre-filled; the email is highlighted; saving is blocked until it is typed | CA-172 | Ready |
| TC-22-06 | Full name only, or vCard 2.1 | EP | ST | Auto | 2 | `FN:Jane Marie Doe` without `N`; then a card of version 2.1 | First name "Jane Marie", last name "Doe", to check by the scanner; then manual entry, with the text in the note | EG | Ready |
| TC-22-07 | Not a vCard | EP | ST | Auto | 1 | A web address, a plain text | Manual entry opens, with the text in the note | Scenario 2 | Ready |
| TC-22-08 | Broken card | EG | CT | Auto | 1 | Cut in the middle, empty | No crash; same way out as TC-22-07 | EG | Ready |
| TC-22-09 | Value too long | BVA | CIT | Auto | 2 | First name of 41 characters | Pre-filled and flagged, never cut in silence | API contract | Ready |
| TC-22-10 | Hostile card | EG | CIT | Auto | 1 | Name that contains HTML and a script | Shown as plain text; nothing runs | EG | Ready |
| TC-22-11 | Camera read automatically | EP | ST | Auto | 1 | Chromium with a recorded video of a QR code | The form opens, pre-filled, source `QR_VCARD` | Scenario 1 | Ready |
| TC-22-12 | Real phones | EP | AT | Manual | 1 | Android and iPhone; printed badge, then code on a screen | Read in less than 2 seconds | Scenario 1 | Ready |
| TC-22-13 | Camera turned off | STT | ST | Auto | 1 | Code read; then screen left without reading | The camera is released both times | CA-171 | Ready |
| TC-22-14 | Code kept in front of the camera | EG | ST | Auto | 1 | Same code for 5 seconds | One form only | EG | Ready |
| TC-22-15 | Camera refused | EP | ST | Auto | 1 | Permission refused | Manual entry is offered, with how to turn the camera back on | Spec | Ready |
| TC-22-16 | First scan offline | STT | ST | Auto | 1 | App opened once, scan screen never opened, network cut | The scan screen opens and reads | EG | Ready |
| TC-22-17 | Real EventSpark badge | EP | AT | Manual | 2 | Badge printed or shown by EventSpark (notes of CA-242) | The name is read; without an email, same result as TC-22-05 | Technical notes | Ready |

## 17. CA-30 · Synchronise

Test conditions: triggers, batches, delays, lost answers, final status, real chain.

| ID | Test case | Technique | Level | Mode | Priority | Preconditions / data | Expected result | Trace | Status |
|---|---|---|---|---|---|---|---|---|---|
| TC-30-01 | Network back | STT | ST | Auto | 1 | 15 captures waiting | 1 batch of 15; each one becomes `RECEIVED`, then `IN_CRM` | Scenario 1 | Ready |
| TC-30-02 | Size of the batches | BVA | CIT | Auto | 1 | 200, then 201 captures | 1 call; 2 calls (200, then 1) | RG-13 | Ready |
| TC-30-03 | Each trigger | EP | ST | Auto | 1 | App opened, network back, return to the foreground, button | The send starts at once each time | CA-181 | Ready |
| TC-30-04 | Triggers at the same time | EG | CIT | Auto | 1 | Network back and button pressed together | One call only | CA-181 | Ready |
| TC-30-05 | Delays between tries | BVA | CT | Auto | 1 | 5 failures, simulated clock | 10, 15, 30, 60, then 60 seconds | ADR-005 | Ready |
| TC-30-06 | Back to the first delay | STT | CT | Auto | 1 | After a success, then after a trigger | 10 seconds | ADR-005 | Ready |
| TC-30-07 | Nothing waiting | EG | CT | Auto | 1 | Empty queue | No timer, no call | CA-182 | Ready |
| TC-30-08 | One refused capture | EP | CIT | Auto | 1 | 3 captures, the second refused | 2 `RECEIVED`, 1 `ERROR` with its reason, not sent again alone | CA-30, ADR-005 | Ready |
| TC-30-09 | Lost answer | STT | ST | Auto | 1 | The hub saves, the phone receives nothing, then sends again | One row in the hub, one status on the phone | RG-01 | Ready |
| TC-30-10 | Answer that is not expected | DT | CIT | Auto | 1 | 400, 413, 500, 503, time-out | No capture lost, all back to `PENDING`; at most one try per minute | EG | Ready |
| TC-30-11 | Capture made during a send | EG | CIT | Auto | 1 | One capture saved while a batch leaves | It leaves in the next batch | EG | Ready |
| TC-30-12 | Final status | EP | CIT | Auto | 1 | Salesforce, then CSV organisation, then a refusal by the CRM | `IN_CRM` with its time; `READY_TO_EXPORT` with its time; `ERROR` with its reason | CA-183 | Ready |
| TC-30-13 | Capture unknown to the hub | STT | CIT | Auto | 1 | `RECEIVED` on the phone, absent from the answer | Sent again, without a duplicate | API contract | Ready |
| TC-30-14 | When the status is read | STT | CIT | Auto | 1 | App left open after a send; then each moment: return to the foreground, Sync screen, button | The status is read each time and the phone shows `IN_CRM`, without being closed. No call between these moments | Scenario 1 | Ready |
| TC-30-15 | iPhone, app opened again | STT | AT | Manual | 1 | 3 captures offline, app in the background, network back, app opened | They leave at once | Scenario 2 | Ready |
| TC-30-16 | Android, app in front | STT | AT | Manual | 1 | 3 captures in airplane mode, airplane mode off | They leave without any action | Scenario 1 | Ready |
| TC-30-17 | Hub asleep | EG | AT | Manual | 1 | Hub asleep on Render (75 to 100 seconds to start), 3 captures | All delivered, no duplicate | Render free | Ready |
| TC-30-18 | Whole chain | EP | AT | Manual | 1 | Event created with Bruno, phone joined, 1 vCard and 1 typed contact offline, network back | 2 captures and 2 people in Salesforce, with rating, note and consent. This is the goal of the sprint | Sprint goal | Ready |

## 18. CA-53 · Data kept on the phone

Test conditions: 24 hours, what is deleted, what is never deleted.

| ID | Test case | Technique | Level | Mode | Priority | Preconditions / data | Expected result | Trace | Status |
|---|---|---|---|---|---|---|---|---|---|
| TC-53-01 | Just before and just after 24 hours | BVA | CIT | Auto | 1 | Delivered 23 h 59 min 59 s, then 24 h 0 min 1 s ago, app opened | Kept, then deleted | Scenario 1, ADR-017 | Ready |
| TC-53-02 | CSV organisation | EP | CIT | Auto | 1 | `READY_TO_EXPORT` for 25 hours | Deleted as well | ADR-017 | Ready |
| TC-53-03 | What stays | CL | CIT | Auto | 1 | Raw content after the deletion | Only the id, name, company, rating and status; no email, phone, job title, answer or note | Scenario 1, ADR-017 | Ready |
| TC-53-04 | Never deleted | DT | CIT | Auto | 1 | `PENDING`, `SENDING`, `RECEIVED`, `ERROR`, 3 days old | Nothing is deleted | Scenario 2 | Ready |
| TC-53-05 | App closed when the 24 hours end | STT | ST | Auto | 1 | Opened after 3 days, offline | Deleted at the opening | Scenario 1 | Ready |
| TC-53-06 | Lead without its details | STT | ST | Auto | 2 | Lead opened after the deletion | Read only, with a sentence that says why | CA-319 | Ready |

## 19. CA-261 · Give the Lead to the scanner

Test conditions: optional email, note, owner, fallback, existing records.

**Decision table (owner of a new Lead):**

| Rule | Email of the scanner | User in Salesforce | Expected owner |
|---|---|---|---|
| R1 | given | one, active, can own a Lead | This user |
| R2 | none, or unknown | none, or inactive | Assignment rule, otherwise the user of the hub |
| R3 | given | active, cannot own a Lead | Same as R2 |
| R4 | given | several active | Same as R2 |
| R5 | any | the person is already in the CRM | Owner unchanged |

| ID | Test case | Technique | Level | Mode | Priority | Preconditions / data | Expected result | Trace | Status |
|---|---|---|---|---|---|---|---|---|---|
| TC-261-01 | With an email | EP | CIT | Auto | 1 | `" Amina@Example.com "` | Joined; kept as `amina@example.com` | CA-321 | Ready |
| TC-261-02 | Without an email | EP | ST | Auto | 1 | Name only | Joined; nothing blocks | Scenario 3 | Ready |
| TC-261-03 | Malformed email | EP | CIT | Auto | 1 | `amina@` | The field is flagged; an empty field is accepted | RG-16 | Ready |
| TC-261-04 | Note under the field | CL | ST | Auto | 1 | FR, then EN | The sentence says that it is optional and what it is used for | Scenario 5 | Ready |
| TC-261-05 | Email well kept | EG | CIT | Auto | 1 | Join, capture, error | The email is in no log | CA-321 | Ready |
| TC-261-06 | Email sent with the capture | EP | CIT | Auto | 1 | Scanner with, then without an email; phone registered before this story | `Scanner_Email__c` filled, then empty, then empty; nothing refused | CA-322 | Ready |
| TC-261-07 | Active user | DT R1 | CIT | Auto (Apex) | 1 | User `amina@example.com`; capture with another letter case | The new Lead belongs to Amina | Scenario 1 | Ready |
| TC-261-08 | Unknown email, no email, inactive user | DT R2 | CIT | Auto (Apex) | 1 | The three cases | No refusal; the Lead does not belong to the inactive user | Scenarios 2 and 3 | Ready |
| TC-261-09 | User who cannot own a Lead | DT R3 | CIT | Auto (Apex) | 1 | Active user without the right to own Leads | No refusal; same owner as without an email | Technical notes | Ready |
| TC-261-10 | Several active users with this email | DT R4 | CIT | Auto (Apex) | 2 | 2 users | Nobody is guessed: same owner as without an email; no refusal | EG | Ready |
| TC-261-11 | Person already in the CRM | DT R5 | CIT | Auto (Apex) | 1 | Lead of another sales rep | Same owner | Scenario 4 | Ready |
| TC-261-12 | 200 captures, 3 scanners | BVA | CIT | Auto (Apex) | 1 | One batch | Each Lead has the right owner; no Salesforce limit reached | CA-37 | Ready |
| TC-261-13 | Assignment rule on the real org | DT R2 | SIT | Manual | 1 | Active rule, unknown email; then no active rule | Owner chosen by the rule; then the user of the hub. Also closes a risk left by Sprint 1 | Scenarios 2 and 3 | Ready |

## 20. Cases left open by Sprint 1

They keep their identifier and their description in the [Sprint 1 test cases](test-cases-s1.md). They are not counted again in the total.

| Test case | What is missing | When |
|---|---|---|
| TC-15-04, TC-15-05, TC-15-08 | Installation and offline start on Android and iPhone: needs the HTTPS address of CA-86 | As soon as CA-86 is merged |
| TC-72-09 | Offline navigation on a real phone: same reason | Same day |
| TC-12-10 to TC-12-12 | Test event in EventSpark: needs the extension of the trial | When SparkSmiths answers |

## 21. Answered questions

All answered by Olawalé on 02/01/2027.

| OQ | Story | Question | Answer | Cases |
|---|---|---|---|---|
| OQ-16 | CA-19 | Does the refresh token change at each renewal? | Yes, and the previous one stays valid until the new one is used. RFC 9700 asks for a change at each use, or a token tied to the device by cryptography. Without this tolerance, one lost answer would lock a phone out with its captures | TC-19-07 |
| OQ-17 | CA-17 | A capture was made after the end of scanning. What does the hub do? | It refuses this capture only, with the field `capturedAt`. The phone already blocks the scan; this protects the reports if its clock is wrong | TC-17-11 |
| OQ-18 | CA-17 | Can a phone scan before the first day? | Yes. The team can prepare and try the phones the day before | TC-17-12 |
| OQ-19 | CA-95, CA-19 | The dates of the event change. How do the phones already registered know it? | The refresh answer also carries the event, with its new dates. To add to the API contract | TC-95-14 |
| OQ-20 | CA-79 | The same phone joins the same event twice. One or two scanners? | One, with the last name typed. The list of phones stays readable | TC-79-13 |
| OQ-21 | CA-79, CA-75 | On iPhone, the app on the Home Screen does not see the session opened in Safari. How does the scanner join? | On iPhone, the page asks to add the app to the Home Screen first. The "Join" screen gets a field to paste the link. To confirm on the real iPhone before building it | TC-79-18, TC-79-19 |
| OQ-22 | CA-22 | Several emails or phones on a card: which one? | The one marked as preferred, otherwise the first one. For the phone, the mobile first. The scanner can correct | TC-22-04 |
| OQ-23 | CA-22 | A card has only a full name, or uses the old version 2.1 | Full name: the last word becomes the last name, the rest the first name, and the scanner checks. Version 2.1: manual entry, with the text in the note | TC-22-06 |
| OQ-24 | CA-25 | Is the question "Preferred channel" always shown? | Only when "Follow-up meeting" is yes, as in the mockup | TC-25-05 |
| OQ-25 | CA-26 | Does the consent version say which language was read? | Yes: `2027-01-fr`, `2027-01-en`. It proves which text the person saw, without changing the contract | TC-26-04 |
| OQ-26 | CA-30 | When does the phone read the final status? | After a send and when the app opens, as planned, and also on return to the foreground, on the Sync screen and with the button. Otherwise an app left open never shows `IN_CRM`. Still no permanent polling | TC-30-14 |
| OQ-27 | CA-261 | Two active Salesforce users have the same email. Who owns the Lead? | Nobody is guessed: the assignment rule decides | TC-261-10 |
| OQ-28 | CA-86 | Can the preview of a pull request call the real hub? | Yes, for the previews of our scan app only. Without it, a screen cannot be tried on a phone before its merge | TC-86-07 |
| OQ-29 | CA-86 | The size limit is 300 kB compressed, but the limit of Angular counts uncompressed files. How do we check it? | A small script in the CI measures the compressed size. The limit of Angular stays as a first guard | TC-86-08 |
| OQ-30 | CA-79 | The secret of the link is part of its address, so Cloudflare receives it and may keep it in its logs. How do we avoid it? | The secret goes after a `#`, a part that a browser never sends: `/j#<secret>` instead of `/j/<secret>` | TC-79-20 |

**Sources:** [RFC 9700](https://datatracker.ietf.org/doc/rfc9700/), section 2.2.2 (OQ-16); [WebKit bug 181849](https://bugs.webkit.org/show_bug.cgi?id=181849), storage of the Home Screen apps (OQ-21); [RFC 3986](https://www.rfc-editor.org/rfc/rfc3986#section-3.5), section 3.5 (OQ-30); code of `@angular/build` 22.3.2, `budget-stats.js` (OQ-29).

## 22. Traceability matrix

Every Gherkin scenario is traced to a case, or to the sprint that will test it.

| Story | Gherkin scenario | Test cases |
|---|---|---|
| CA-86 | Preview per PR | TC-86-01 |
| CA-86 | Link opened directly | TC-86-03 |
| CA-86 | Budget exceeded | TC-86-08 |
| CA-85 | First journey | TC-85-01 |
| CA-85 | A broken journey blocks the merge | TC-85-02 |
| CA-73 | Touch targets | TC-73-01 |
| CA-73 | Contrast | TC-73-02 |
| CA-73 | Status not carried by colour alone | TC-73-03 |
| CA-73 | Fonts offline | TC-73-04 |
| CA-76 | Default language (Scenario Outline) | TC-76-01 |
| CA-76 | No hard-coded string | TC-76-05, TC-76-06 |
| CA-93 | Organisation without a CRM | TC-93-08 |
| CA-93 | Organisation connected to HubSpot | **Sprint 3**, with the adapter (CA-41). Isolation: TC-93-09 |
| CA-93 | Second administrator | TC-93-03. Magic link: **Sprint 3** (CA-83) |
| CA-93 | Access cut, then given back | TC-93-05. Sign-in refused: **Sprint 3** (CA-83) |
| CA-17 | Creating an event | TC-17-01 |
| CA-17 | Inconsistent dates | TC-17-02 |
| CA-17 | Day after the event | TC-17-07, TC-17-08, TC-17-13 |
| CA-17 | End of the event | TC-17-07, TC-17-08, TC-17-10, TC-17-13 |
| CA-95 | Creation through the API | TC-95-01 |
| CA-95 | No duplicate | TC-95-02, TC-95-08 |
| CA-95 | The dates changed in the CRM | TC-95-03, TC-95-04 |
| CA-95 | Inconsistent new dates | TC-95-05 |
| CA-95 | Invalid key | TC-95-10, TC-95-12 |
| CA-79 | A colleague joins the event | TC-79-02, TC-79-08, TC-79-17 |
| CA-79 | New link | TC-79-04, TC-79-09 |
| CA-79 | Link of another event | TC-79-10, TC-79-11 |
| CA-79 | Join with the QR code; link shown again | **Sprint 3** (CA-83) |
| CA-19 | Long and offline session | TC-19-04, TC-19-11 to TC-19-13 |
| CA-19 | Phone back online after the event | TC-19-05, TC-19-14 |
| CA-74 | Expired token | TC-74-03 |
| CA-74 | Revoked device | TC-74-04 |
| CA-74 | Contract changed | TC-74-01 |
| CA-29 | Captures kept after closing | TC-29-04, TC-29-05 |
| CA-29 | Data unreadable outside the application | TC-29-02, TC-29-03 |
| CA-24 | Minimal entry | TC-24-01 |
| CA-24 | Phone left empty | TC-24-01, TC-24-07 |
| CA-24 | Missing email | TC-24-02 |
| CA-24 | Invalid email | TC-24-03 |
| CA-25 | Quick qualification | TC-25-01, TC-25-03, TC-25-10 |
| CA-25 | Nothing is mandatory | TC-25-02, TC-25-07 |
| CA-26 | Consent given | TC-26-01, TC-26-04 |
| CA-26 | Consent refused, same person | TC-26-02, TC-26-05, TC-26-06, TC-26-14 |
| CA-26 | Consent refused, new person | TC-26-07 |
| CA-26 | Consent refused, shared address | TC-26-08 |
| CA-26 | An opt-out is never removed | TC-26-09 |
| CA-22 | Valid vCard | TC-22-01, TC-22-11, TC-22-12 |
| CA-22 | Unreadable QR or another format | TC-22-07, TC-22-08 |
| CA-30 | Network back, application open | TC-30-01, TC-30-12, TC-30-14, TC-30-16 |
| CA-30 | iOS, application in the background | TC-30-15 |
| CA-53 | Purge after delivery | TC-53-01 to TC-53-03, TC-53-05 |
| CA-53 | Capture not delivered | TC-53-04 |
| CA-261 | The scanner has an account in the CRM | TC-261-07 |
| CA-261 | The scanner has no account in the CRM | TC-261-08, TC-261-13 |
| CA-261 | No email given | TC-261-02, TC-261-08, TC-261-13 |
| CA-261 | The person is already in the CRM | TC-261-11 |
| CA-261 | The scanner knows why the email is asked | TC-261-04 |

Cases beyond the Gherkin are traced in the *Trace* column. Those that show a missing criterion should become scenarios in Jira once approved: the join without a network (TC-79-14), the iPhone Home Screen (TC-79-18), the storage full (TC-29-09), the lost answer (TC-30-09) and the check-in without consent (TC-26-11).

## 23. Summary

| Story | Cases | Auto | Manual | Priority 1 | Blocked (OQ) |
|---|---|---|---|---|---|
| CA-86 | 10 | 3 | 7 | 7 | 0 |
| CA-85 | 7 | 3 | 4 | 5 | 0 |
| CA-73 | 7 | 6 | 1 | 5 | 0 |
| CA-76 | 8 | 7 | 1 | 7 | 0 |
| CA-93 | 13 | 10 | 3 | 11 | 0 |
| CA-17 | 14 | 14 | 0 | 10 | 0 |
| CA-95 | 14 | 14 | 0 | 11 | 0 |
| CA-79 | 20 | 18 | 2 | 19 | 0 |
| CA-19 | 16 | 15 | 1 | 14 | 0 |
| CA-74 | 10 | 9 | 1 | 9 | 0 |
| CA-29 | 12 | 11 | 1 | 10 | 0 |
| CA-24 | 8 | 7 | 1 | 6 | 0 |
| CA-25 | 10 | 9 | 1 | 8 | 0 |
| CA-26 | 14 | 13 | 1 | 13 | 0 |
| CA-22 | 17 | 15 | 2 | 14 | 0 |
| CA-30 | 18 | 14 | 4 | 18 | 0 |
| CA-53 | 6 | 6 | 0 | 5 | 0 |
| CA-261 | 13 | 12 | 1 | 12 | 0 |
| **Total** | **217** | **186** | **31** | **184** | **0** |
