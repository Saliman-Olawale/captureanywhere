# Sprint 1 test completion report

- **Sprint:** S1 · Send a capture to the CRM and app foundations (25/12/2026 → 01/01/2027)
- **Jira:** CA-292 · **Plan:** [Sprint 1 test plan](../test-plan-s1.md) · **Cases:** [Sprint 1 test cases](../test-cases-s1.md)
- **Date:** 31/12/2026 · **Version tested:** `main` at `fc501ba`

## Conclusion

A capture received by the hub reaches Salesforce without a duplicate, and is linked to a Contact or a Lead. No Critical or Major defect is open. **Sprint 2 can build on this work.**

7 of the 181 cases are not finished. They wait for something outside the code: the EventSpark trial, or an HTTPS address for the phones.

## Results

| Story | Planned | Passed | Blocked | Not run |
|---|---|---|---|---|
| CA-12 · Salesforce org | 16 | 13 | 3 | 0 |
| CA-14 · Hub skeleton | 10 | 10 | 0 | 0 |
| CA-15 · Scan app skeleton | 9 | 6 | 0 | 3 |
| CA-31 · Synchronisation API | 31 | 31 | 0 | 0 |
| CA-35 · Connection to Salesforce | 16 | 16 | 0 | 0 |
| CA-36 · Lead Capture object | 11 | 11 | 0 | 0 |
| CA-37 · Sending in batches | 22 | 22 | 0 | 0 |
| CA-38 · Matching | 26 | 26 | 0 | 0 |
| CA-40 · CSV export | 21 | 21 | 0 | 0 |
| CA-72 · Screens and navigation | 12 | 11 | 0 | 1 |
| CA-84 · Front-end coverage | 7 | 7 | 0 | 0 |
| **Total** | **181** | **174** | **3** | **4** |

- TC-12-13 and TC-12-14 count as passed: the `salesforce` job of PR #35 connected to the org with the secret and validated the project.
- TC-36-06 is passed for the Lead and the Contact. `Campaign__c` is checked with CA-39.

## Cases that are not finished

| Test case | Result | Reason | Risk | When |
|---|---|---|---|---|
| TC-12-10 to TC-12-12 | Blocked | The EventSpark trial expired on 20/12/2026; the extension is requested | Low: the MVP does not use the package | When the extension arrives |
| TC-15-04, TC-15-05, TC-15-08 | Not run | Installing on a phone needs an HTTPS address (CA-86) | **High**: the installation on iPhone has never been seen | Start of Sprint 2 |
| TC-72-09 | Not run | Same reason | Medium | Start of Sprint 2 |

## Found during the sprint

All were corrected in the story that found them, before its merge.

| Found | Story | Correction |
|---|---|---|
| The alert came late when the hub had lost a right in Salesforce | CA-37 | Alert at the first attempt. Checked by an automated test, not run again on the org |
| The connection pool kept the free database awake | CA-37 | `keepalive-time: 0` |
| A stopped database wrote about 160 lines in the logs per request | CA-35 | One line, with the cause |
| Apex tests failed for lack of rights: Apex runs in user mode by default since API 67.0 | CA-36 | Tests run as a user with the rights of the hub only |

No Bug was created in Jira: each problem was found and corrected in an open pull request.

## Coverage

| Part | Target | Result |
|---|---|---|
| `shared` and `console` | 80% | 100% |
| `scan` | 80% | 97.67% of the lines, 100% of the branches |
| Hub domain, branches | 80%, not blocking | **Not measured**: no coverage tool in the hub |
| Apex: `LeadCaptureMatcher`, `PersonName` | 75% | 100% (27 tests out of 27, CA-38) |

## Risks that remain

- **Phones (R7):** see the cases not run. First thing to do once the app is online.
- **Render free (R8):** the hub starts in 75 to 100 s after a pause. Its memory was measured on a computer (248 MB of 512 MB), not online.
- **Assignment rule of the Leads:** used by the final version, not checked by hand. Planned with CA-261.

## Lessons for Sprint 2

- Put the app online first: it unlocks the four cases on phones.
- Write the cases of a story when it starts, and keep them in its report. No separate test document from Sprint 2.
- Create a Bug in Jira when a problem is found after a merge.
