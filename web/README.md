# Web (Angular workspace)

One Angular workspace with the scan app, the web console and a shared library ([ADR-010](../docs/adr/ADR-010-front-end-workspace.md)).

**Status:** the three project folders exist and are empty. The Angular CLI generates the workspace with CA-15 in Sprint 1; `ng test`, `ng build` and the service worker come with it.

The hexagonal layout is for the hub only ([ADR-014](../docs/adr/ADR-014-crm-port-and-registry.md)). The front end follows the Angular workspace structure.

| Folder | Content | Stories |
|---|---|---|
| `projects/scan/` | Scan app (PWA): capture, encrypted offline queue, OCR, check-in | CA-15, CA-72 |
| `projects/console/` | Web console: magic-link sign-in, events, leads, phones | CA-83 |
| `projects/shared/` | Design system, generated API client, FR/EN translations | CA-73, CA-74, CA-76 |

**Rules**

- `scan` and `console` use `shared`, never each other.
- Only `scan` has a service worker.
- The API client is generated from the contract, never written by hand (CA-74).
- The apps talk to the hub only, never to a CRM.

## Related documents

- API contract: [docs/api/openapi-v1.yaml](../docs/api/openapi-v1.yaml)
- Offline queue and sync: [ADR-005](../docs/adr/ADR-005-offline-queue-and-sync.md)
- Contact details kept on the phone: [ADR-017](../docs/adr/ADR-017-phone-retention.md)
- Translations with Transloco: [ADR-018](../docs/adr/ADR-018-translation-library.md)
- Identity and access: [ADR-008](../docs/adr/ADR-008-identity-and-access.md)
- Business card OCR on the phone: [ADR-012](../docs/adr/ADR-012-on-device-ocr.md)
- Screens: [clickable mockup](../docs/mockup/README.md)
