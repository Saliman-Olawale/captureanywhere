# ADR-002: Use a hexagonal (ports and adapters) architecture in the hub

- **Status:** Proposed
- **Date:** 2026-11-29
- **Deciders:** Olawalé Saliman (author), Esther Muthiora (reviewer)
- **Jira:** CA-63

## Context

ADR-001 puts a Capture Hub between the scanning app and the CRMs. The hub must:

- send the same lead to different targets: Salesforce (with EventSpark Delegates), a CSV export, HubSpot, and more later;
- resolve attendees from different sources: EventSpark badge tokens, vCard data, OCR results;
- be testable without a live Salesforce org, so CI stays fast and reliable.

If business rules (qualification, consent, deduplication) depend directly on Salesforce classes or HTTP clients, every new CRM forces changes in the core, and every test needs a real org.

## Options

1. **Classic layered architecture** — controller → service → repository, with Salesforce calls inside the service layer.
   - Pros: familiar, fast to start.
   - Cons: business logic mixed with CRM specifics; adding a CRM touches the core; tests need mocks of third-party clients everywhere.
2. **Hexagonal architecture (ports and adapters)** — the domain defines interfaces (ports); each external system is an adapter that implements one port.
   - Pros: the domain never depends on a CRM; a new CRM is a new adapter; the domain is tested with in-memory fake adapters; clear boundaries for a two-person team.
   - Cons: more interfaces and mapping code; a learning curve on where each class belongs.

## Decision

We choose **Option 2: hexagonal architecture**.

Initial ports:

| Port | Role | First adapters |
|---|---|---|
| `CrmAdapter` | Push captures to a CRM | Salesforce + EventSpark, CSV export, HubSpot |
| `AttendeeDirectory` | Resolve a badge or token to an attendee | EventSpark Delegates, vCard parser |
| `OcrService` | Read a business card or badge image | To be chosen (separate ADR) |

Package layout in `hub/`: `domain` (model, rules, ports), `application` (use cases), `adapters/in` (REST API) and `adapters/out` (CRM, directory, OCR, persistence).

## Consequences

- **Positive:** multi-CRM becomes a matter of adapters; domain tests run without network; the architecture is easy to show to the jury.
- **Negative:** more boilerplate (interfaces, mappers); we must review that no CRM type leaks into `domain`.
- **Follow-up:**
  - CA-14 (hub skeleton) creates the package layout above.
  - Add an architecture test (for example with ArchUnit) that fails if `domain` imports an adapter package.
  - The OCR provider gets its own ADR when CA-52 starts.

## References

- Alistair Cockburn, "Hexagonal Architecture" (original article on ports and adapters).
- ADR-001: external Capture Hub.
