# Capture Hub

Spring Boot service that receives captures from the scan app, stores them and delivers them to each organisation's CRM.

**Status:** the hub starts, creates its schema and answers on `/actuator/health`. It is packaged with the `Dockerfile` for Render: 248 MB used out of 512 MB in a local test.

## Run it locally

You need Java 25 and Docker. From this folder:

```
docker compose up -d --wait
./mvnw spring-boot:run
```

- Health: http://localhost:8080/actuator/health
- API documentation: http://localhost:8080/swagger-ui.html
- Tests: `./mvnw verify` (on Windows, use `.\mvnw.cmd`)
- Docker commands and their options: [docs/docker.md](../docs/docker.md)

## Stack

Java 25, Spring Boot 4, Maven, PostgreSQL (Neon), Flyway, hosted on Render with Docker ([ADR-006](../docs/adr/ADR-006-technology-stack.md), [ADR-011](../docs/adr/ADR-011-data-storage-and-retention.md), [ADR-013](../docs/adr/ADR-013-render-hub-hosting.md)).

## Package layout ([ADR-002](../docs/adr/ADR-002-hexagonal-architecture.md), [ADR-014](../docs/adr/ADR-014-crm-port-and-registry.md))

Under `src/main/java/`:

```
com.captureanywhere.hub
├── domain/
│   ├── model/          Organisation, Event, Scanner, Capture, CrmType, CrmConnection, DeliveryResult
│   └── port/           CrmPort, repositories, EmailSender
├── application/        ReceiveCaptures, DeliverCaptures, ExportCaptures, CrmAdapterRegistry
├── adapters/
│   ├── in/rest/        scan app, console and public API
│   └── out/
│       ├── persistence/
│       ├── email/
│       └── crm/
│           ├── salesforce/
│           ├── hubspot/
│           └── csv/
└── config/             Spring beans, security
```

**Which way the dependencies go:** `adapters` → `application` → `domain`. The domain knows nobody.

| Rule (checked by ArchUnit from CA-14) | Why |
|---|---|
| `domain` imports no Spring, JPA or adapter class | The business rules are tested without a network or a database |
| `application` imports no adapter, and only `@Transactional` from Spring | A use case never names a CRM |
| A package in `crm/` never imports another CRM | Adding or changing a CRM does not touch the others |

**To add a CRM:** add the value to `CrmType`, add the package `adapters/out/crm/<name>/`, make it pass `CrmPortContractTest`, add its connection settings.

- Flyway scripts: `src/main/resources/db/migration/`.
- Tests, in `src/test/java/`: `HexagonalArchitectureTest` (ArchUnit) and `CrmPortContractTest` (same tests for each CRM).

OCR is not in the hub: business cards are read on the phone ([ADR-012](../docs/adr/ADR-012-on-device-ocr.md)).

## Related documents

- API contract: [docs/api/openapi-v1.yaml](../docs/api/openapi-v1.yaml)
- CRM authentication: [ADR-003](../docs/adr/ADR-003-crm-authentication.md)
- Adding a CRM: [ADR-014](../docs/adr/ADR-014-crm-port-and-registry.md)
- Zero duplicates, outbox: [ADR-004](../docs/adr/ADR-004-idempotent-sync.md)
- Delivery and retries: [ADR-015](../docs/adr/ADR-015-delivery-and-retries.md)
- Salesforce writes and matching: [ADR-016](../docs/adr/ADR-016-salesforce-writes-and-matching.md)
- Emails: [ADR-019](../docs/adr/ADR-019-email-delivery.md)
- Identity and access: [ADR-008](../docs/adr/ADR-008-identity-and-access.md)
- Tables: [docs/data-model.md](../docs/data-model.md)
- Test cases: [docs/test-cases-s1.md](../docs/test-cases-s1.md)
