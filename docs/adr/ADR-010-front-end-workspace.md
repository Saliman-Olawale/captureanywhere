# ADR-010: Put the scan app and the web console in one Angular workspace (`web/`)

- **Status:** Proposed
- **Date:** 2026-12-06
- **Deciders:** Olawalé Saliman (Lead Developer, approver)
- **Informed:** Esther Muthiora (Business Analyst & PM)
- **Jira:** CA-97

## Context

CaptureAnywhere has two front ends (ADR-006, ADR-008):

| | Scan app | Web console |
|---|---|---|
| Users | Scanners and reception staff, on a phone | Administrators, on a computer |
| Sign-in | Event invitation link, then device-bound tokens | Magic link by email |
| Offline | Required (service worker, encrypted IndexedDB, OCR in the browser) | Not needed |
| Delivery | Installable PWA | Ordinary web site |

The repository only had one `app/` folder described as "scan app and web console". Nothing said where the console lives, how it is built, or how the two share their design system and API client. The skeleton (CA-15) and the console (CA-83) depend on this decision.

## Options

1. **One Angular application with two route areas** (`/scan` and `/console`).
   - Pros: one project, one build, one deployment.
   - Cons: the console code ships in the PWA and its offline cache; the service worker and the two sign-in methods are mixed in one app; a console change can break the scan app.
2. **Two separate Angular projects** (`app/` and `console/`), each with its own `package.json`.
   - Pros: complete isolation.
   - Cons: the design system, the API client and the translations are copied or published as a package; two dependency trees and two Angular upgrades to keep aligned.
3. **One Angular workspace with two applications and a shared library** (`web/projects/scan`, `web/projects/console`, `web/projects/shared`).
   - Pros: each application has its own build, service worker (scan only) and deployment; shared code is written once; one `package.json`, one Angular version; this is the multi-project layout supported by the Angular CLI.
   - Cons: a change in `shared/` must be tested in both applications.

## Decision

We choose **Option 3**.

```
web/
├── angular.json            one workspace, three projects
├── package.json            one set of dependencies
└── projects/
    ├── scan/               scan app (PWA): capture, offline queue, OCR, check-in
    ├── console/            web console: magic-link sign-in, events, leads, phones
    └── shared/             library: design system, generated API client, FR/EN translations
```

- The workspace is created with `ng new web --no-create-application`, then `ng generate application scan`, `ng generate application console` and `ng generate library shared`.
- Only `scan` gets the Angular service worker (`ng add @angular/pwa --project scan`).
- Two Cloudflare Pages sites (ADR-007): one builds `ng build scan`, the other `ng build console`.
- The CI job is named `web`; it tests the three projects and builds the two applications.

## Consequences

- **Positive:** the console never weighs on the PWA or its offline cache; the two sign-in flows stay separate; the design system and the API client exist once.
- **Negative:** one more level of folders; tests of `shared/` must pass for both applications before merging.
- **Follow-up:** CA-15 (workspace skeleton in `web/`), CA-72 (shell of each application), CA-73 (design system in `shared/`), CA-74 (generated API client in `shared/`), CA-83 (console), CA-84 (unit tests and coverage per project), CA-86 (two Cloudflare Pages sites).

## References

- Angular workspace and project file structure (multiple projects): https://angular.dev/reference/configs/file-structure
- `ng new --no-create-application`: https://angular.dev/cli/new
- Angular service worker: https://angular.dev/ecosystem/service-workers
- ADR-006 (technology stack), ADR-007 (hosting), ADR-008 (identity and access).
