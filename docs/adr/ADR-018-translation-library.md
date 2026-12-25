# ADR-018: Translate the front ends with Transloco

- **Status:** Accepted
- **Date:** 2026-12-25
- **Deciders:** Olawalé Saliman (Lead Developer, approver)
- **Informed:** Esther Muthiora (Business Analyst & PM)
- **Jira:** CA-103 (used by CA-76)

## Context

The scan app and the console exist in French and English (CA-76). They share one Angular 22 workspace (ADR-010). The scan app is an installed PWA that works offline: changing the language must not need the network or another installation.

## Options

Versions read on npm on 2026-12-25. Options 1 to 3 were each built in a small Angular 22.3 application.

| | 1. Angular built-in (`@angular/localize`) | 2. Transloco | 3. ngx-translate | 4. angular-i18next |
|---|---|---|---|---|
| Version | 22.3.4 | 8.4.1 | 18.2.0 | 22.0.0 |
| Angular 22 | Yes | Yes, builds | Yes, builds | Declared, not built |
| Applications produced | One per language | One | One | One |
| Change language in place | No, reload on another build | Yes | Yes | Yes |
| Missing keys | Found at build time | Tool to find missing and extra keys | Handler at run time | Not studied |
| Extra dependency | None | One | One | Two (with i18next) |

- **Option 1** is the official tool, with the best build-time checks. But it gives two PWAs, each with its own address, service worker and offline cache.
- **Options 2 and 3** are close, with almost the same bundle size in our trial (38 kB and 40 kB transferred). Both support signals.
- **Option 4** brings the i18next ecosystem, which we do not use elsewhere.

## Decision

We choose **option 2, Transloco**, for one application with an instant language change, and for its key-checking tool.

- Files `en.json` and `fr.json` live in `web/projects/shared/`. English is the default and the fallback.
- They are **imported by the build**, not downloaded from an API, so the service worker caches them with the app.
- The first language comes from the browser; the user's choice is remembered on the device.
- CI fails if a key is missing in one language.
- Dates and numbers use Angular's own formatting. Text entered by users is never translated.

## Consequences

- **Positive:** one PWA to install and test; language change works offline; both applications share their texts.
- **Negative:** one community dependency; a wrong key is found by the CI check, not by the compiler.
- **Fallback:** ngx-translate uses similar JSON files, so a change would touch templates and set-up, not the translations.
- **Follow-up:** CA-76 (set-up, key check in CI), CA-15 (caching of language files).

## References

- Transloco: https://jsverse.gitbook.io/transloco
- ngx-translate: https://ngx-translate.org
- Angular internationalisation: https://angular.dev/guide/i18n
- ADR-010.
