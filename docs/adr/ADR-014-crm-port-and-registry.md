# ADR-014: Deliver captures through one `CrmPort`, one adapter per CRM and a registry

- **Status:** Accepted
- **Date:** 2026-12-25 (amended on 2026-12-28: a CRM type without an adapter no longer stops the hub)
- **Deciders:** Olawalé Saliman (Lead Developer, approver)
- **Informed:** Esther Muthiora (Business Analyst & PM)
- **Jira:** CA-102
- **Refines:** ADR-002, which stays valid for the choice of a hexagonal hub. This ADR replaces its port list and package layout.

## Context

ADR-002 makes each CRM an adapter, but leaves four questions open that CA-14 (hub skeleton), CA-37 (Salesforce), CA-40 (CSV) and CA-41 (HubSpot) all depend on:

- **Selection:** each organisation has its own CRM (ADR-009). Nothing says how the hub picks the adapter; without a rule, `if (salesforce)` tests spread through the use cases.
- **Results:** each CRM has its own errors and batch limits. The core needs one vocabulary.
- **CSV:** there is no remote system to push to. The administrator downloads a file.
- **Names:** the port is called `CrmAdapter`, although a port is the interface and an adapter implements it. Its list still includes `OcrService` (moved to the phone by ADR-012) and `AttendeeDirectory` (V2, ADR-009).

A throwaway trial with three simulated adapters, then a fourth, checked the design below: adding the fourth CRM changed one enum value and added one package.

## Options

1. **One port, and a `switch` on the CRM type in the use case.**
   - Pros: nothing to design.
   - Cons: every new CRM changes the core, which ADR-002 wants to avoid.
2. **One port, one adapter per CRM, and a registry keyed by CRM type.**
   - Pros: use cases never name a CRM; a missing adapter is detected when the hub starts.
   - Cons: one small extra class.
3. **One deployable or plug-in per CRM.**
   - Pros: complete isolation.
   - Cons: several services for one developer and one free Render instance (ADR-013). Already rejected in ADR-002.

## Decision

We choose **option 2**.

### Port and registry

```java
public interface CrmPort {
    CrmType type();
    List<DeliveryResult> deliver(CrmConnection connection, List<Capture> captures);
}
```

- `CrmPort` replaces the name `CrmAdapter`. Implementations are `SalesforceCrmAdapter`, `HubSpotCrmAdapter` and `CsvCrmAdapter`.
- `CrmAdapterRegistry` receives every `CrmPort` and returns the one that matches the organisation's `CrmType`. The hub refuses to start if a type has two adapters. A type without an adapter is allowed: the hub starts, and an organisation cannot be created for this CRM (CA-93). This lets the Salesforce and CSV adapters go live before HubSpot (CA-41).
- The connection of the organisation is a parameter: one adapter instance serves every organisation that uses that CRM.
- Each adapter splits the list to fit its own CRM limits (200 records per call for Salesforce, ADR-004). The core does not know these limits.
- CRM identifiers (`crmEventRef`, `crm_record_id`) are opaque strings for the core.

### Delivery results

`deliver` returns exactly one result per capture, matched by `clientCaptureId`:

| Outcome | Meaning | What the hub does |
|---|---|---|
| `DELIVERED` | The CRM has the capture; carries the CRM record id | Status `IN_CRM` |
| `READY_TO_EXPORT` | CSV organisation: the capture can be downloaded | Status `READY_TO_EXPORT` |
| `REJECTED` | The data is refused; carries a reason such as `INVALID_DATA` | Status `ERROR`, to fix by a person |
| `RETRY` | Temporary problem: network, timeout, quota, 5xx | Stays in the outbox |

- Adapters translate the errors of their CRM into these outcomes. No CRM exception or error code drives a decision in the core; the original message is kept for diagnosis.
- **An existing Lead or Contact is not a rejection:** the capture is recorded and linked to it (CA-38).

### CSV

- `CsvCrmAdapter` calls no one: it answers `READY_TO_EXPORT`.
- The file is produced on request by a separate use case, `ExportCaptures`, called by the console (CA-40).
- `READY_TO_EXPORT` is final for the phone, like `IN_CRM`. Retention follows the CSV rule of ADR-011.

### Package layout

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

The API contract (CA-16) lives in `docs/api/openapi-v1.yaml`, because the hub and the web workspace both depend on it.

### Rules checked in CI (ArchUnit)

- `domain` imports no Spring, JPA or adapter class.
- `application` imports no adapter. The only Spring type it may use is `@Transactional` (a capture and its outbox row are written together, ADR-004).
- An adapter in `crm/` never imports another CRM's package.

### Adding a CRM

1. Add the value to `CrmType` (and a Flyway migration if the database checks `crm_type`).
2. Add `adapters/out/crm/<name>/`.
3. Make it pass `CrmPortContractTest`.
4. Add its connection settings.

## Consequences

- **Positive:** use cases never name a CRM; adding one does not touch the others; every push adapter passes the same tests.
- **Negative:** one more status to show on the phone and in the console; a new CRM still needs a small change in `domain` (the enum).
- **Follow-up:**
  - CA-14: create this layout, the registry and the ArchUnit test.
  - CA-16: add `READY_TO_EXPORT` and the rejection reasons to the contract.
  - CA-37, CA-41: `CrmPortContractTest` (one result per capture, an isolated error, a resend without duplicate).
  - CA-40: `CsvCrmAdapter` and `ExportCaptures`.
  - The ADR on background processing (decision D2) becomes ADR-015.

## References

- ADR-002 (hexagonal architecture), ADR-004 (idempotent sync), ADR-009 (domain model), ADR-011 (retention), ADR-012 (OCR on the phone), ADR-013 (hosting).
- Alistair Cockburn, "Hexagonal Architecture".
- ArchUnit user guide: https://www.archunit.org/userguide/html/000_Index.html
