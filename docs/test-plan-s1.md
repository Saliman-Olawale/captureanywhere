# Sprint 1 test plan

- **Sprint:** S1 · Send a capture to the CRM and app foundations (25/12/2026 → 01/01/2027)
- **Jira:** CA-100
- **Author:** Olawalé Saliman · **Approvers:** Olawalé Saliman, Esther Muthiora
- **Version:** 1.0 · **Status:** Draft
- **Related:** [Sprint 1 test cases](test-cases-s1.md), [API contract](api/openapi-v1.yaml), [data model](data-model.md)

## 1. Context

### 1.1 Purpose

This plan describes how the Sprint 1 stories are tested: what is in scope, how, by whom, when, and when testing is complete. The test cases stay in [test-cases-s1.md](test-cases-s1.md).

### 1.2 Test objectives

- Verify that a capture received by the hub reaches Salesforce, or the CSV export, through `CrmPort` (ADR-014).
- Verify that sending the same capture again never creates a duplicate (ADR-004).
- Verify that no capture is lost when the CRM is down or the hub sleeps (ADR-015).
- Find defects in the matching with Contacts and Leads before the demo (ADR-016).
- Verify that the app installs and opens without a network.
- Give the team enough information to decide whether Sprint 2 can build on this work.

## 2. Scope

| In scope | What is tested |
|---|---|
| CA-12 | Salesforce org, EventSpark prerequisites, integration user |
| CA-14 | Hub skeleton: start, health, migrations, documentation |
| CA-15 | Scan app skeleton: installation, offline start |
| CA-31 | Synchronisation API: idempotence, validation, batch limits |
| CA-35 | Connection of the hub to Salesforce |
| CA-36 | `Lead_Capture__c` object and permission set |
| CA-37 | Sending in batches of up to 200, retries, 24-hour limit |
| CA-38 | Matching with a Contact or a Lead |
| CA-40 | CSV export |
| CA-72 | Application shell, routes and navigation |
| CA-84 | Front-end tests and coverage threshold in CI |

| Out of scope | Why |
|---|---|
| Offline queue on the phone (CA-29) | Sprint 3 |
| HubSpot adapter (CA-41) | Sprint 2 |
| Sign-in of scanners and administrators (CA-19, CA-83) | Not in Sprint 1. The hub uses a fixed test scanner, and the app a stubbed session |
| Business card OCR (CA-52) | Sprint 5 |
| Load testing | Not a risk for the first pilots. Batch limits are tested in CA-37 |
| EventSpark package itself | Not our product. We only check its prerequisites (CA-12) |

CA-13, CA-16, CA-91 and CA-100 deliver documents, not software: they are reviewed, not executed.

## 3. Test basis

- Jira stories: Gherkin acceptance criteria and technical notes.
- [API contract v1](api/openapi-v1.yaml) (CA-16) and [data model](data-model.md).
- ADR-002 to ADR-005, ADR-008, ADR-009, ADR-011, ADR-013 to ADR-016.
- [Clickable mockup](mockup/README.md) for CA-72.

## 4. Assumptions and constraints

- **Constraint:** the EventSpark trial of `capture-anywhere` expired on 20/12/2026; an extension is requested. A second org, used only to study the EventSpark data model (CA-13), has a trial until 18/01/2027. The MVP does not depend on the package.
- **Assumption:** an Android phone and an iPhone are available for the manual tests of CA-15 and CA-72.
- **Constraint:** 8 calendar days, and one developer who also tests.
- **Constraint:** no budget. The hub runs on Render free: 512 MB of memory, sleep after 15 minutes without traffic (ADR-013).
- **Constraint:** a single Salesforce org is used for development, CI validation and the demo.
- **Constraint:** the hub has no real sign-in before CA-19. It must not receive real attendee data.

## 5. Stakeholders

| Who | Role in testing |
|---|---|
| Olawalé Saliman | Designs, automates and runs the tests; reports and fixes defects; approves this plan |
| Esther Muthiora | Checks the expected business results, runs the acceptance scenarios she can reach, accepts the remaining risks |

## 6. Communication

- **Defects:** Jira issues of type Bug, linked to the story, with the test case ID.
- **Progress:** a comment on the story when its tests pass, with the link to the PR.
- **Manual tests:** one report per story and run in `docs/test-reports/`.
- **End of sprint:** a test completion report at the sprint review on 01/01/2027.

## 7. Risk register

Risk level = likelihood × impact. The higher the level, the earlier and the more deeply we test.

| ID | Type | Risk | Likelihood | Impact | Level | Response |
|---|---|---|---|---|---|---|
| R1 | Product | A capture sent again creates a duplicate in the CRM | Medium | High | High | TC-31-02, TC-31-03, TC-31-11 and TC-37-13, run first on every change |
| R2 | Product | A capture is linked to the wrong person | Medium | High | High | Decision table of CA-38, bulk case TC-38-13 |
| R3 | Product | A capture is lost when Salesforce or the hub is down | Medium | High | High | TC-31-17, TC-35-08, TC-37-12, TC-37-16 to TC-37-18 |
| R4 | Product | Personal data or a secret appears in the logs | Low | High | Medium | TC-14-09, TC-31-18, TC-35-13, TC-37-15 |
| R5 | Product | The integration user has too many rights | Low | High | Medium | TC-36-08 to TC-36-10 |
| R6 | Product | A CSV cell runs as a formula in a spreadsheet | Medium | Medium | Medium | TC-40-09, TC-40-10 |
| R7 | Product | The installed app does not open offline | Medium | Medium | Medium | TC-15-04 and TC-15-05 on real phones |
| R8 | Project | The hub does not fit in 512 MB on Render | Medium | High | High | Measure memory and start time in CA-14, before building on it |
| R9 | Project | Too much work at the end of the sprint: four stories are due on 31/12 and 01/01 | High | Medium | High | Test each story in its own PR; review progress on 29/12; move a story to Sprint 2 rather than skip its tests |
| R10 | Project | The EventSpark trial has expired in `capture-anywhere` (20/12/2026) and ends on 18/01/2027 in the study org, or the Salesforce org is unavailable | High | Medium | High | Extension requested from SparkSmiths; CA-13 finished before 18/01/2027; the MVP uses standard objects only; WireMock replaces Salesforce for the automated hub tests |
| R11 | Product | Before CA-19, the online hub accepts captures from anyone: `main` is deployed automatically and there is no sign-in yet | High | High | High | The test scanner exists only in development and tests; online, the API answers 401. TC-31-31, run before CA-31 is merged |

## 8. Test approach

Testing is **risk-based** and **starts early** (shift left): the cases were written before the code, and each story is tested in its own PR. Automated tests are preferred at the lowest level that can find the defect.

### 8.1 Test levels

| Level | What | Example |
|---|---|---|
| Component (CT) | One class, function or service alone | TC-40-04: a comma in a CSV value |
| Component integration (CIT) | Our components together, external systems stubbed; Flow and Apex inside the org | TC-37-05: 201 captures give 2 requests to the Salesforce stub |
| System (ST) | The running hub or the built app as a whole | TC-31-03: lost answer, then the same batch again |
| System integration (SIT) | The hub with the real Salesforce org | TC-37-14: 250 captures sent to the org |
| Acceptance (AT) | The need of the user, on the real org or a real phone | TC-15-04: the installed app opens in airplane mode |

### 8.2 Test types

- **Functional:** all stories.
- **Non-functional:**
  - security: secrets, logs, least privilege, CSV formula injection;
  - reliability: retries, recovery, rollback;
  - performance efficiency: memory and start time on Render (measured in CA-14, no load test);
  - compatibility: Android and iPhone.
- **White-box:** code coverage.
- **Change-related:** confirmation testing after each fix, then regression testing.

### 8.3 Test techniques

- **Black-box:**
  - equivalence partitioning (EP), for example a valid, missing or malformed `clientCaptureId` (TC-31-13);
  - boundary value analysis (BVA), for example 199, 200 and 201 captures (TC-37-03 to TC-37-05);
  - decision table testing (DT), for example the matching rules of CA-38;
  - state transition testing (STT), for example `RECEIVED` → `IN_CRM` or `ERROR` (CA-31).
- **White-box:** branch testing, measured by the coverage of the hub domain and of the front-end services.
- **Experience-based:** error guessing (EG), for example two identical requests at the same time (TC-31-11); checklist-based testing (CL), for example the org prerequisites (CA-12).
- **Collaboration-based approach:** the acceptance criteria are written in Gherkin, and the tests are derived from them (ATDD).

### 8.4 Independence of testing

The developer tests his own code, so independence is low. To compensate, the expected results were written and reviewed before the code, CI runs the tests on every PR, and Esther runs acceptance scenarios.

### 8.5 Automation and regression

- **Automated:** 138 of the 180 cases. Hub: JUnit 6, Spring Boot tests, Testcontainers PostgreSQL and WireMock. Salesforce: Apex tests. Web: `ng test`.
- **Manual:** 42 cases, mainly the org set-up, the real org and the real phones.
- **Regression:** on each PR, CI runs the whole suite of every folder that changed (`hub`, `web`, `salesforce`). A change of the API contract runs both the hub and the web suites. A failing test blocks the merge (`ci-status`).
- **Traceability:** the test case ID is in the name of the automated test.

### 8.6 Defect management

Each defect report has an ID, a title, the date and author, the test case, the environment and version, the steps to reproduce, the expected and actual results, the severity, the priority and the status. It never contains personal data or secrets.

| Severity | Meaning | Example |
|---|---|---|
| Critical | Data lost, duplicate in the CRM, security problem | A capture disappears after a retry |
| Major | A Must scenario fails and there is no workaround | The CSV export is empty |
| Minor | There is a workaround, or the effect is small | A wrong error message |

- **Priority** is set separately: now, this sprint, or later.
- **Workflow:** To Do → In Progress → In Review → In Test → Done. A defect is closed after its confirmation test and the regression suite pass.
- A defect found by hand gets an automated test when possible.

## 9. Test environments and test data

| Environment | Used for | Content |
|---|---|---|
| Local | CT, CIT, ST | Docker, Testcontainers PostgreSQL, WireMock as Salesforce, production build of the app |
| CI (GitHub Actions) | Automated tests | Jobs `hub`, `web` and `salesforce` (check-only validation with the Apex tests) |
| Salesforce org `capture-anywhere` | CIT in the org, SIT, AT | EventSpark, integration user, External Client App |
| Render and Neon | Memory, start time, health check | Hub in Docker, PostgreSQL |
| Phones | AT | Android with Chrome, iPhone with Safari |

**Test data**

- Fictitious people only, emails on `@example.com`, phone numbers from `+1 202 555 0100` to `0199`.
- Batches are generated by code, not copied from real leads.
- Test records created in the org are easy to find and are deleted before the demo.
- No secret in Git: `SF_CI_AUTH_URL` is a GitHub Actions secret, the others are environment variables.

## 10. Entry criteria

Testing of a story starts when:

- **Testware:** its test cases have the status *Ready*, and no question is open.
- **Test items:** the code is in a PR and compiles.
- **Resources:** the environment it needs is available. For SIT: the org, the integration user and the External Client App (CA-12, CA-35).
- **Initial quality level:** the smoke tests of its part pass: TC-14-01 and TC-14-02 for the hub, TC-15-04 for the app.

CA-12 has no smoke test. The smoke tests of CA-14 and CA-15 are run first in their own story.

## 11. Exit criteria

**For a story**

- All its planned test cases have been run.
- 100% of its Must Gherkin scenarios pass.
- No Critical or Major defect is open. Minor defects are recorded with a priority.
- `ci-status` is green.

**For the sprint**

- Every risk of level High has its tests run, and the result is known.
- Coverage: Apex at least 75%; front-end services and utilities at least 80% (CA-84); hub domain at least 80% of branches (target, not blocking in Sprint 1).
- Each case failed, blocked or not run is listed in the completion report, with its risk.
- If time runs out, the remaining risk is accepted by Olawalé and Esther. Otherwise the story moves to Sprint 2.

## 12. Suspension and resumption

- **Suspend** the tests of a part when its smoke test fails, or SIT when the org is unavailable for more than half a day. Continue with the stubbed tests.
- **Resume** when the smoke test passes again. Run the tests affected by the fix, then the regression suite.

## 13. Schedule and budget

| Date | Stories tested | Other activity |
|---|---|---|
| 26/12 | – | Plan written and reviewed (CA-100) |
| 27/12 | CA-12, CA-14 | Smoke tests of the hub; memory and start time on Render |
| 28/12 | CA-36, CA-40 | |
| 29/12 | CA-31, CA-35 | First SIT with the real org (CA-35); mid-sprint review of the risks |
| 30/12 | CA-37 | SIT with 250 captures (TC-37-14) |
| 31/12 | CA-38, CA-15 | Tests on real phones |
| 01/01/2027 | CA-72, CA-84 | Acceptance scenarios, completion report, sprint review |

**Budget:** no expense. The testing time is part of the estimate of each story.

## 14. Deliverables

- This plan.
- [Test cases](test-cases-s1.md) with their traceability matrix.
- Automated tests in the repository, and their CI results.
- Manual test reports in `docs/test-reports/`.
- Defect reports in Jira.
- Test completion report of Sprint 1.

## 15. Metrics

Recorded for the sprint review, and on 29/12 for the mid-sprint review:

- test cases planned, run, passed, failed and blocked, per story;
- Gherkin scenarios passed, out of the total;
- defects opened and closed, by severity;
- coverage: hub domain, Apex, front end;
- memory and start time of the hub on Render.

## 16. Approval

| Name | Role | Date | Decision |
|---|---|---|---|
| Olawalé Saliman | Lead Developer | | |
| Esther Muthiora | Business Analyst & PM | | |
