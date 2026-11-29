# CaptureAnywhere

Offline-first, multi-CRM lead capture for EventSpark events (Hack the Future 2026, Challenge 3: Capture).
Team: Esther Muthiora (Business Analyst & PM), Olawalé Saliman (Lead Developer).

## Monorepo layout

| Folder | Content | Story |
|---|---|---|
| `hub/` | Capture Hub: Java 25, Spring Boot 4, Maven, hexagonal architecture | CA-14 |
| `app/` | Capture app: Angular PWA, IndexedDB offline queue | CA-15 |
| `salesforce/` | Salesforce DX project: objects, Flows, Apex, reports | CA-12 |
| `docs/` | Architecture, ADRs (`docs/adr/`), data contract | CA-16, CA-61 |

## Conventions

- **Language:** everything in Git is written in English (code, comments, commits, PRs, docs).
- **Branches:** `CA-<number>-<short-description>`, e.g. `CA-11-ci`. The Jira key links the branch to the story.
- **Pull requests:** title in [Conventional Commits](https://www.conventionalcommits.org/) format with the Jira key, e.g. `feat(hub): upsert captures in batches (CA-37)`.
- **Merging:** "Squash and merge" only. The PR title becomes the commit on `main`.
- **`main` protection:** no direct pushes; `ci-status` and `pr-title` checks are required.

## Continuous integration

`.github/workflows/ci.yml` runs one job per changed folder:
- `hub`: `./mvnw verify` (build and tests);
- `app`: `ng test`, then `ng build`;
- `salesforce`: `sf project deploy validate` (check-only, nothing is deployed).

The `ci-status` job summarises the result. It is the check to mark as required.

Required secret: `SF_CI_AUTH_URL` (SFDX auth URL of the CI org).
