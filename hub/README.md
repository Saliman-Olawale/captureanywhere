# Capture Hub

Spring Boot service that receives captures from the scan app, stores them and delivers them to each organisation's CRM.

**Status:** empty on purpose. The hackathon rules allow no code before 19 December 2026; the skeleton comes with CA-14 in sprint S1.

## Stack

Java 25, Spring Boot 4, Maven, PostgreSQL (Neon), Flyway ([ADR-006](../docs/adr/ADR-006-technology-stack.md), [ADR-011](../docs/adr/ADR-011-data-storage-and-retention.md)).

## Planned layout (hexagonal, [ADR-002](../docs/adr/ADR-002-hexagonal-architecture.md))

```
hub/
├── pom.xml
└── src/
    ├── main/java/.../
    │   ├── domain/          model, rules, ports (CrmAdapter)
    │   ├── application/     use cases (receive captures, deliver to CRM, purge)
    │   └── adapters/
    │       ├── in/          REST API (scan app, console, public API)
    │       └── out/         persistence, crm/salesforce, crm/hubspot, crm/csv
    ├── main/resources/db/migration/   Flyway scripts
    └── test/
```

OCR is not in the hub: business cards are read on the phone ([ADR-012](../docs/adr/ADR-012-on-device-ocr.md)).

## Related decisions

- CRM authentication: [ADR-003](../docs/adr/ADR-003-crm-authentication.md)
- Zero duplicates, outbox: [ADR-004](../docs/adr/ADR-004-idempotent-sync.md)
- Identity and access: [ADR-008](../docs/adr/ADR-008-identity-and-access.md)
- Tables: [docs/data-model.md](../docs/data-model.md)
