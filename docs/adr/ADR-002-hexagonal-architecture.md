# ADR-002: Use a hexagonal (ports and adapters) architecture in the hub

- **Status:** Accepted; port list and package layout superseded by [ADR-014](ADR-014-crm-port-and-registry.md) (OCR moved to the phone by ADR-012, `AttendeeDirectory` moved to V2 by ADR-009)
- **Date:** 2026-11-29
- **Deciders:** Olawalé Saliman (Lead Developer, approver)
- **Informed:** Esther Muthiora (Business Analyst & PM)
- **Jira:** CA-63

## Context

ADR-001 puts a Capture Hub between the scanning app and the CRMs. The hub must:

- send the same lead to different targets: Salesforce (with EventSpark Delegates), a CSV export, HubSpot, and more later;
- resolve attendees from different sources: EventSpark badge tokens, vCard data, OCR results;
- be testable without a live Salesforce org, so CI stays fast and reliable;
- be built, run and explained by a team of two (one developer) in six two-week sprints.

The question is how to structure the hub's code and deployment so that the business rules (qualification, consent, deduplication) do not depend on any CRM.

## Options

1. **Layered (n-tier) architecture** — controller → service → repository, with CRM calls inside the service layer.
   - Pros: the most familiar Spring Boot structure; fastest to start.
   - Cons: business rules end up mixed with Salesforce and HubSpot client code; each new CRM touches the core services; unit tests need mocks of third-party clients everywhere.
2. **Hexagonal architecture (ports and adapters)** — the domain defines interfaces (ports); each external system is an adapter that implements one port. Deployed as a single application (modular monolith).
   - Pros: the domain never depends on a CRM; a new CRM is a new adapter; the domain is tested with in-memory fake adapters; few, well-defined concepts (domain, ports, adapters).
   - Cons: more interfaces and mapping code than a layered design; discipline needed to keep CRM types out of the domain.
3. **Clean Architecture / Onion Architecture** — concentric layers (entities, use cases, interface adapters, frameworks) with dependencies pointing inwards.
   - Pros: same core benefit as hexagonal (the domain is independent); very explicit rules for each layer.
   - Cons: more layers and naming conventions than the hub needs; the extra ceremony costs time for a single developer without changing the outcome. In practice it is a stricter variant of the same idea.
4. **Microservices** — separate services for capture intake, sync, and each CRM adapter, communicating over HTTP or a message broker.
   - Pros: each adapter deploys and scales independently; failures are isolated.
   - Cons: several deployables, service discovery, distributed tracing, network failures between services, a broker to run; far too much operational load for one developer and twelve weeks; the expected load (a few events, hundreds to thousands of scans) does not need independent scaling.
5. **Event-driven serverless** — cloud functions triggered by a queue (one function per step or per CRM).
   - Pros: pay per use; natural fit for asynchronous sync.
   - Cons: ties the hub to one cloud provider's services; harder to run and test locally and in CI; cold starts; the team's strongest skill (Spring Boot) brings less benefit.
6. **Integration platform (iPaaS, for example MuleSoft)** — build the CRM connectors as flows in an integration product.
   - Pros: ready-made connectors for Salesforce and other CRMs; native to the Salesforce ecosystem.
   - Cons: licence cost well beyond a hackathon budget; the offline queue, capture rules and consent logic still need custom code elsewhere; adds a second platform to learn.

### Comparison

Team assessment against the hub's needs (H = high, M = medium, L = low):

| Criterion | Layered | **Hexagonal** | Clean / Onion | Microservices | Serverless | iPaaS |
|---|---|---|---|---|---|---|
| Domain independent from each CRM | L | **H** | H | H | M | M |
| Add a CRM without touching the core | L | **H** | H | H | M | H |
| Domain testable without a live org | L | **H** | H | M | L | L |
| Effort for one developer in 12 weeks (H = low effort) | H | **M** | L | L | M | L |
| Operational simplicity (one deployable) | H | **H** | H | L | M | M |
| Cost during the hackathon | H | **H** | H | M | M | L |
| Easy to explain to the jury | H | **H** | M | M | M | M |

## Decision

We choose **Option 2: a hexagonal architecture, deployed as a single application (modular monolith)**.

Why it fits this hub specifically:

- **The problem is shaped like a hexagon.** One core (capture, qualification, consent, deduplication) connected to many interchangeable external systems (several CRMs, several attendee sources, an OCR service). Ports and adapters is the pattern built for that shape; the multi-CRM requirement confirmed by the organisers becomes a list of adapters rather than a rewrite.
- **It keeps CI fast and reliable.** The domain and use cases run against fake adapters in memory; only adapter tests need Salesforce.
- **It costs little more than a layered design**, while Clean/Onion adds layers without adding value here, and microservices or serverless add operational work the team cannot absorb.
- **It can evolve.** If one adapter ever needs to scale on its own, it can be extracted into a separate service later, because its boundary already exists.

Initial ports:

| Port | Role | First adapters |
|---|---|---|
| `CrmAdapter` | Push captures to a CRM | Salesforce + EventSpark, CSV export, HubSpot |
| `AttendeeDirectory` | Resolve a badge or token to an attendee | EventSpark Delegates, vCard parser |
| `OcrService` | Read a business card or badge image | To be chosen (separate ADR) |

Package layout in `hub/`: `domain` (model, rules, ports), `application` (use cases), `adapters/in` (REST API) and `adapters/out` (CRM, directory, OCR, persistence).

## Consequences

- **Positive:** multi-CRM is a matter of adapters; domain tests run without network; the structure is easy to show on an architecture slide.
- **Negative:** more boilerplate (interfaces, mappers); a review rule is needed so that no CRM type leaks into `domain`.
- **Follow-up:**
  - CA-14 (hub skeleton) creates the package layout above.
  - Add an architecture test (for example with ArchUnit) that fails if `domain` imports an adapter package.
  - The OCR provider gets its own ADR when CA-52 starts.

## References

- Alistair Cockburn, "Hexagonal Architecture" (original article on ports and adapters).
- ADR-001: external Capture Hub.
- ADR-006: technology stack.
