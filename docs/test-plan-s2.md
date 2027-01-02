# Sprint 2 test plan

- **Sprint:** S2 · Online MVP: event, scan, multi-CRM (02/01/2027 → 15/01/2027)
- **Jira:** CA-353
- **Author:** Olawalé Saliman · **Approver:** Olawalé Saliman · **Informed:** Esther Muthiora
- **Version:** 1.0 · **Date:** 02/01/2027 · **Status:** Approved with the merge of pull request #61
- **Related:** [Sprint 2 test cases](test-cases-s2.md), [Sprint 1 test plan](test-plan-s1.md), [Sprint 1 completion report](test-reports/s1-completion.md)

## 1. Context

### 1.1 Purpose

This plan says what is tested in Sprint 2, how, when, and when testing is complete. Nothing is coded before it is approved (decided on 02/01/2027). It replaces the lesson of the Sprint 1 report that planned no test document for Sprint 2.

### 1.2 Test objectives

- Verify the goal of the sprint: an event is created through the API, a scanner joins with the link, captures a person without a network, and the lead reaches Salesforce when the network comes back (TC-30-18).
- Verify that no capture is lost on the phone: app closed, storage full, token expired, hub asleep.
- Verify that no personal data can be read on the phone, in the logs or by another organisation.
- See the app installed and working offline on a real iPhone and a real Android phone, for the first time.
- Give the team enough information to decide, on 15 January, whether Sprint 3 can build on this work.

## 2. Scope

| In scope | What is tested | Priority of the story |
|---|---|---|
| CA-86, CA-85 | Apps online, previews, automatic journeys, check of the online hub | Foundation |
| CA-73, CA-76 | Components, contrast, French and English | Foundation |
| CA-93, CA-17, CA-95 | Organisation, event, public API | Must |
| CA-79, CA-19, CA-74 | Invitation link, session of the phone, API client | Must |
| CA-29, CA-30, CA-53 | Encrypted queue, synchronisation, deletion after 24 hours | Must |
| CA-24, CA-22, CA-25, CA-26 | Manual entry, vCard, qualification, consent | Must |
| CA-261 | Owner of a new Lead | Should |
| CA-15, CA-72, CA-12 | The 7 cases left open by Sprint 1 | Carried over |

| Out of scope | Why |
|---|---|
| Web console and magic link (CA-83) | Sprint 3. In Sprint 2, an event is created with Bruno |
| HubSpot (CA-41) | Sprint 3, with its own scenario of CA-93 |
| Correction of a lead, counters, errors on the screen (CA-27, CA-32, CA-34) | Sprint 3 and after |
| Preparation of the phone, leaving the event from the settings (CA-75, CA-78) | Later sprints. Changing event with a link is tested here (CA-79) |
| Link with the Campaign, check-in screens (CA-39, CA-43, CA-96) | Sprint 4. A check-in without consent is already tested in Apex (TC-26-11) |
| Load test | Still not a risk for the first pilots |

CA-91, CA-236 and CA-237 deliver documents: they are reviewed, not executed.

## 3. Test basis

- Jira stories and sub-tasks: Gherkin criteria and technical notes.
- [API contract v1](api/openapi-v1.yaml). It is corrected **before** the code for CA-95 (second call), CA-19 (renewal of the token) and CA-261 (email).
- ADR-004, 005, 007, 008, 009, 011, 015, 016, 017 and 018. ADR-005 and ADR-008 include the answers of 2 January.
- [Mockup](mockup/README.md), screens 1, 3 to 7 and 10.
- Business rules RG-01 to RG-17 of the functional specification.

## 4. Assumptions and constraints

- **Constraint:** the sprint holds about 57 points for a capacity of about 31. See risk R1.
- **Constraint:** one developer who also tests. Esther checks the consent text and the business results.
- **Constraint:** no budget. The hub sleeps after 15 minutes on Render and needs 75 to 100 seconds to start.
- **Constraint:** the API contract is the only link between the phone and the hub: a change starts with it.
- **Assumption:** a free Cloudflare account exists before CA-86 starts.
- **Assumption:** one Android phone and one iPhone are available until the end of the sprint.
- **Limit of our tools:** the test browser of `ng test` (jsdom) has neither a camera nor IndexedDB. The queue and the camera are tested with Playwright, or with a replacement chosen in CA-29.
- **Limit of our tools:** Playwright documents service workers on Chromium only. Its WebKit is close to Safari, but it is not the iPhone: only a real iPhone proves the offline mode there.

## 5. Stakeholders

| Who | Role in testing |
|---|---|
| Olawalé Saliman | Approves this plan, answers the open questions, runs the manual cases, reviews and merges |
| Claude | Writes the automated tests with the code, prepares the manual cases, writes the reports |
| Esther Muthiora | Reviews the consent text (CA-26), tries the whole chain once (TC-30-18), accepts the remaining risks |

## 6. Communication

- **Progress:** status of each sub-task in Jira, in real time.
- **Results:** one report per story, `docs/test-reports/s2-CA-nn.md`.
- **Defects:** found before the merge, corrected in the pull request and noted in the report. Found after the merge: a Bug in Jira, with the test case ID.
- **Mid-sprint review:** 08/01/2027, progress and risks.
- **End of sprint:** completion report on 15/01/2027.

## 7. Risk register

Risk level = likelihood × impact.

| ID | Type | Risk | Likelihood | Impact | Level | Response |
|---|---|---|---|---|---|---|
| R1 | Project | The sprint is too full: a story is rushed, or its tests are skipped | High | High | High | Priority 1 cases first. Review on 08/01: a story that does not fit moves to Sprint 3 with its tests, it is never merged without them |
| R2 | Product | A capture is lost on the phone | Medium | High | High | TC-29-04 to TC-29-09, TC-30-09 to TC-30-13, TC-74-04, TC-74-05, TC-19-07 |
| R3 | Product | On iPhone, the scanner joins in Safari, then finds an empty app on the Home Screen | High | High | High | Tried on the real iPhone as soon as CA-79 works (TC-79-18). The app is installed first, then the link is pasted in it (OQ-21) |
| R4 | Product | The app does not open offline on a real phone | Medium | High | High | TC-15-04, TC-15-05 and TC-72-09 on the day CA-86 is merged |
| R5 | Product | The opening of the capture API to real phones lets somebody else in | Medium | High | High | TC-19-02, TC-19-03, TC-19-08, TC-19-10, TC-95-06, TC-95-10, TC-95-13 |
| R6 | Product | Personal data is readable on the phone or in a log | Low | High | Medium | TC-29-02, TC-29-03, TC-53-01, TC-74-09, TC-79-07, TC-79-20, TC-93-10, TC-261-05 |
| R7 | Product | A consent is recorded wrongly, or a refusal is ignored in Salesforce | Low | High | Medium | Decision table of CA-26 |
| R8 | Product | Scanning stops at the wrong time in another time zone | Medium | Medium | Medium | TC-17-07 to TC-17-10, TC-79-03, TC-19-05 |
| R9 | Product | The hub sleeps when the first scanner joins or sends | High | Medium | High | TC-79-15, TC-30-17 |
| R10 | Product | The camera does not read a printed badge, or reads too slowly | Medium | High | High | TC-22-12 on both phones, as soon as CA-22 opens the camera |
| R11 | Product | The security headers block the app once online, although it works on the computer | Medium | Medium | Medium | TC-86-05 on the preview, before the merge |
| R12 | Project | The automatic journeys are slow or unstable, and people stop trusting them | Medium | Medium | Medium | Simulated hub, simulated clock; a test that fails without a reason is repaired or removed the same day |
| R13 | Project | One Salesforce org for development, CI and the demo: a change of the Lead automation breaks Sprint 1 | Low | High | Medium | The Apex tests of CA-38 run with those of CA-26 and CA-261 on each pull request |

## 8. Test approach

Testing is **risk-based** and **starts early**: the cases are written before the code. In each story, the tests are written with the code, in the same pull request.

### 8.1 Test levels

| Level | What | Example |
|---|---|---|
| Component (CT) | One class or function alone | TC-22-02: special characters of a vCard |
| Component integration (CIT) | Our components together, external systems simulated; Apex inside the org | TC-74-03: one refresh for three calls |
| System (ST) | The running hub, or the built app in a browser with a simulated hub (Playwright) | TC-29-04: 20 captures, app closed |
| System integration (SIT) | The hub with the real Salesforce org | TC-26-14: refusal on the real org |
| Acceptance (AT) | The need of the user, on real phones | TC-30-18: the whole chain |

### 8.2 Test types

- **Functional:** all stories.
- **Non-functional:** security (tokens, isolation, encryption, headers), reliability (retries, lost answers), performance (size of the app, 2 seconds to read, 10 seconds to save), compatibility (Android, iPhone), accessibility (contrast, touch areas, screen reader).
- **White-box:** code coverage.
- **Change-related:** a fix is confirmed, then the regression suite runs.

### 8.3 Test techniques

- **Boundary values:** the three dates of an event, the lengths of the contract, batches of 200, 24 hours, tokens of 15 minutes.
- **Decision tables:** opt-out (CA-26), owner of a Lead (CA-261).
- **State transitions:** the queue (CA-29), the session (CA-19), the invitation link (CA-79).
- **Equivalence partitioning, error guessing and checklists:** the rest.

The technique of each case is in the [test cases](test-cases-s2.md).

### 8.4 Independence of testing

Independence is low: the same people design, code and test. To compensate, the expected results are approved before the code, the CI runs every test, and Esther tries the whole chain without help.

### 8.5 Automation and regression

- **Automated:** 186 of the 217 cases. **Manual:** 31 cases: the real phones, the real org, the online set-up, and the pull requests made to fail.
- **Regression:** on each pull request, the CI runs the whole suite of each folder that changed, Sprint 1 included. The journeys are part of the `web` job once CA-85 is merged.
- **Traceability:** the test case ID is in the name of the automated test. One automated test may cover several cases.
- **Bruno:** each new address of the hub adds its request to `bruno/`, without any secret.

### 8.6 Defect management

Severities and workflow are those of Sprint 1 ([section 8.6](test-plan-s1.md#86-defect-management)). In this sprint, a capture lost on the phone or readable outside the app is **Critical**.

## 9. Test environments and test data

| Environment | Used for | Content |
|---|---|---|
| Local | CT, CIT, ST | Testcontainers PostgreSQL, WireMock as Salesforce, production build of the app, Playwright |
| CI (GitHub Actions) | Every automated test | Jobs `hub`, `web` and `salesforce` |
| Preview of a pull request | Look at a screen on a phone before the merge | Cloudflare Workers, one address per pull request |
| Online | AT and SIT | Apps on Cloudflare, hub on Render, database on Neon |
| Salesforce org `capture-anywhere` | Apex, SIT, AT | `Lead_Capture__c`, integration user |
| Phones | AT | Android with Chrome, iPhone with Safari, then the installed app |

**Test data**

- Fictitious people only, emails on `@example.com`, phone numbers from `+1 202 555 0100` to `0199`.
- QR codes of fictitious vCards, printed and on a screen, kept in the repository.
- Two organisations: one on Salesforce, one on CSV.
- Online, one event per run, named `TEST` and the date. The records are deleted from Salesforce after the run.
- No secret in Git or in a report.

## 10. Entry criteria

**Of the sprint:** this plan is approved and its questions are answered (done on 02/01/2027).

**Of a story:**

- Its cases have the status *Ready*.
- The stories it depends on are merged.
- The API contract already has the addresses and fields it needs.
- The environment it needs is available. Manual cases on phones need CA-86.

## 11. Exit criteria

**For a story**

- All its priority 1 cases pass.
- Each priority 2 case passes, or is moved with its reason and its date.
- No Critical or Major defect is open.
- `ci-status` is green and the report is merged.

**For the sprint**

- The whole chain works on a real phone (TC-30-18).
- The cases of every High risk are run, and their result is known.
- Coverage: front end at least 80% of lines and branches, blocking; Apex at least 75%; branches of the hub domain at least 80%, measured for the first time. The coverage tool of the hub comes with its first story of the sprint (CA-93).
- Each case failed, blocked or not run is in the completion report, with its risk.

## 12. Suspension and resumption

- **Suspend** the tests on phones when the online app does not open, and the tests on the real org when it is unavailable for half a day. Continue with the simulated ones.
- **Resume** when the cause is corrected: first the case that failed, then the regression suite.

## 13. Schedule

The dates are the due dates in Jira. A story is tested in its own pull request.

| Due date | Stories | Manual tests to plan |
|---|---|---|
| 02/01 | CA-353 | Approval of this plan |
| 03/01 | CA-86, CA-85, CA-73, CA-76, CA-15 | Both phones: the 4 cases left by Sprint 1 |
| 04/01 | CA-93 | Salesforce connection, guide |
| 05/01 to 06/01 | CA-17, CA-95 | |
| 07/01 to 08/01 | CA-79, CA-19 | Both phones: join, iPhone Home Screen, next morning. **Mid-sprint review on 08/01** |
| 09/01 to 11/01 | CA-29, CA-74, CA-24, CA-30 | Both phones: queue, synchronisation, hub asleep |
| 12/01 to 14/01 | CA-53, CA-22, CA-25 with CA-26 | Both phones: printed badge, 10 seconds. Real org: refusal |
| 15/01 | CA-261 | Real org: assignment rule. Whole chain, completion report, sprint review |

CA-25 and CA-26 share one screen: they are built together, for 14/01 (decided on 02/01). Until then, CA-30 is tested with generated captures, because the hub refuses a lead without a consent choice.

## 14. Deliverables

- This plan and the [test cases](test-cases-s2.md).
- Automated tests in the repository, and their results in the CI.
- One report per story in `docs/test-reports/`.
- Completion report `docs/test-reports/s2-completion.md`, on 15/01/2027.

## 15. Metrics

Recorded on 08/01 and on 15/01:

- cases planned, run, passed, failed and blocked, per story and per priority;
- Gherkin scenarios passed, out of the total;
- defects found before and after the merge, by severity;
- coverage of the hub domain, of Apex and of the front end;
- size of the first load, time to read a QR code, time from the scan to the save.

## 16. Approval

| Name | Role | Date | Decision |
|---|---|---|---|
| Olawalé Saliman | Lead Developer | | |
| Esther Muthiora | Business Analyst & PM | | Informed |
