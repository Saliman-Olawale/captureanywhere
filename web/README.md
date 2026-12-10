# Web (Angular workspace)

One Angular workspace with the scan app, the web console and a shared library ([ADR-010](../docs/adr/ADR-010-front-end-workspace.md)).

**Status:** empty on purpose. The hackathon rules allow no code before 19 December 2026; the workspace comes with CA-15 in sprint S1.

| Folder | Content | Stories |
|---|---|---|
| `projects/scan/` | Scan app (PWA): capture, encrypted offline queue, OCR, check-in | CA-15, CA-72 |
| `projects/console/` | Web console: magic-link sign-in, events, leads, phones | CA-83 |
| `projects/shared/` | Design system, generated API client, FR/EN translations | CA-73, CA-74, CA-76 |

## Related decisions

- Offline queue and sync: [ADR-005](../docs/adr/ADR-005-offline-queue-and-sync.md)
- Identity and access: [ADR-008](../docs/adr/ADR-008-identity-and-access.md)
- Business card OCR on the phone: [ADR-012](../docs/adr/ADR-012-on-device-ocr.md)
- Screens: [clickable mockup](../docs/mockup/README.md)
