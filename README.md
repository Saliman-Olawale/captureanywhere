# CaptureAnywhere

Offline-first lead capture for events, delivered to each organisation's own CRM (Salesforce, HubSpot or CSV).
Hack the Future 2026, Challenge 3: Capture.
Team: Esther Muthiora (Business Analyst & PM), Olawalé Saliman (Lead Developer).

## Documentation

- [Architecture overview](docs/architecture.md): components, life of a lead, domain model, identity, CRM adapters, hosting.
- [Use cases](docs/use-cases.md): who does what, MVP and V2.
- [Data model](docs/data-model.md): where data lives and the hub tables.
- [Clickable mockup](docs/mockup/README.md): screens of the scan app and the web console.
- [Architecture Decision Records](docs/adr/README.md).

## Monorepo layout

| Folder | Content | Story |
|---|---|---|
| `hub/` | Capture Hub: Java 25, Spring Boot 4, Maven, hexagonal architecture, PostgreSQL | CA-14 |
| `web/` | One Angular workspace ([ADR-010](docs/adr/ADR-010-front-end-workspace.md)) | CA-15 |
| `web/projects/scan/` | Scan app (PWA): capture, encrypted offline queue, OCR, check-in | CA-15, CA-72 |
| `web/projects/console/` | Web console: magic-link sign-in, events, leads, phones | CA-83 |
| `web/projects/shared/` | Shared library: design system, generated API client, FR/EN | CA-73, CA-74, CA-76 |
| `salesforce/` | Salesforce DX project: objects, Flows, Apex, reports | CA-12 |
| `docs/` | Architecture, use cases, ADRs (`docs/adr/`), data contract | CA-16, CA-58, CA-61 |

## Conventions

- **Language:** everything in Git is written in English (code, comments, commits, PRs, docs).
- **Branches:** `CA-<number>-<short-description>`, e.g. `CA-11-ci`. The Jira key links the branch to the story.
- **Pull requests:** title in [Conventional Commits](https://www.conventionalcommits.org/) format with the Jira key, e.g. `feat(hub): upsert captures in batches (CA-37)`.
- **Merging:** "Squash and merge" only. The PR title becomes the commit on `main`.
- **`main` protection:** no direct pushes; `ci-status` and `pr-title` checks are required.

## Continuous integration

Two workflows run on every pull request.

**`ci.yml`: build and tests.** One job per folder, run only when that folder changes:

| Job | What it runs | Skipped while |
|---|---|---|
| `hub` | `./mvnw verify` (build and tests) | `hub/pom.xml` does not exist |
| `web` | `ng test` for `shared`, `scan` and `console`, then `ng build scan` and `ng build console` | `web/package-lock.json` does not exist |
| `salesforce` | `sf project deploy validate` (check-only, nothing is deployed) | `salesforce/force-app/` has no metadata |

The `ci-status` job always runs and fails if any job above failed. It is the only CI check marked as required, because a required job that is skipped by a path filter would block pull requests that do not touch its folder.

**`pr-title.yml`: pull request title.** Checks that the title follows the convention above, for example `docs(adr): record domain model decision (CA-92)`. Allowed types: `feat`, `fix`, `test`, `docs`, `refactor`, `ci`, `build`, `chore`, `perf`. The squash commit on `main` takes this title.

Required secret: `SF_CI_AUTH_URL` (SFDX auth URL of the CI org).
