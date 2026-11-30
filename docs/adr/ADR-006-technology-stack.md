# ADR-006: Choose the technology stack (PWA, hub, database)

- **Status:** Proposed
- **Date:** 2026-11-29
- **Deciders:** Olawalé Saliman (Lead Developer, approver)
- **Informed:** Esther Muthiora (Business Analyst & PM)
- **Jira:** CA-68

## Context

ADR-001 fixes the shape of the solution: an installable web app (PWA) for scanners, a Capture Hub, CRM adapters, Salesforce as system of record. ADR-002 structures the hub with ports and adapters. This ADR chooses the languages, frameworks and database.

Forces at stake:

- **Delivery risk:** one developer, six two-week sprints, demo on 4 March 2027. Learning a new language during the build is the largest avoidable risk.
- **Skills:** the lead developer is strongest in Java and Spring Boot, with some Angular and Express.js experience.
- **Hackathon guidance:** the participant pack recommends, without imposing, Angular or React, an API-first design and a platform-agnostic solution.
- **Offline:** the scanning app must work with no network (service worker, IndexedDB, Web Crypto).
- **Data:** captures, an outbox of pending CRM syncs, idempotency keys, audit trail; consistency matters more than raw scale.
- **Cost:** free or very low-cost hosting during the hackathon and the pilots.

## Options

### Hub

1. **Java 25 + Spring Boot 4** — Spring Boot 4 supports JDK 17 to 25.
   - Pros: the developer's strongest stack; mature support for REST, validation, security, scheduling and testing; strong typing for the canonical lead model.
   - Cons: heavier runtime and slower start-up than Node.js; the contract types are not shared with the TypeScript front end.
2. **Node.js + NestJS (TypeScript)**
   - Pros: one language across PWA and hub; contract types shared between front and back end; light runtime.
   - Cons: the developer would learn NestJS during the sprints; weaker personal experience with its testing and security tooling.
3. **.NET (C#)**
   - Pros: mature and fast; good fit if Azure services are used.
   - Cons: no existing skill in the team; no advantage specific to this problem.
4. **Apex only (no external hub)**
   - Cons: rejected by ADR-001 (licences for external scanners, multi-CRM).

### Scanning app

1. **Angular PWA** — Pros: listed in the hackathon guidance; the developer has some Angular experience; built-in service worker support and strong typing. Cons: more framework concepts than React.
2. **React PWA** — Pros: listed in the hackathon guidance; largest ecosystem. Cons: no existing skill in the team; more choices to make (routing, state, forms).
3. **Lightning Web Components** — Cons: tied to Salesforce; rejected by ADR-001.

### Database

1. **PostgreSQL** — Pros: transactions for the outbox pattern; unique constraints for idempotency; JSONB for raw capture payloads; widely available free tiers. Cons: one more managed service to run.
2. **MySQL** — Pros: similar capabilities. Cons: weaker JSON support; no reason to prefer it.
3. **MongoDB** — Pros: flexible documents. Cons: the outbox and idempotency rules rely on transactions and constraints that a relational database gives more simply.

## Decision

- **Hub:** Java 25 and Spring Boot 4.
- **Scanning app:** Angular, as a PWA.
- **Database:** PostgreSQL.

**Why:** the architecture (ADR-001, ADR-002) follows from the problem; the languages follow from the delivery risk.
An all-TypeScript stack (Angular + NestJS) would be slightly more efficient on paper, mainly through shared contract types.
That gain does not outweigh the risk of learning a new back-end framework while delivering alone in twelve weeks.
Spring Boot lets the developer spend the sprints on the hard parts (offline sync, idempotency, Salesforce integration) rather than on the framework.
Angular matches the hackathon guidance and builds on existing experience.

## Consequences

- **Positive:** lowest delivery risk; strong typing end to end; a stack the jury will recognise as production-grade.
- **Negative:** two languages (Java and TypeScript); the data contract must be kept in sync between hub and app.
- **Follow-up:**
  - Publish the data contract as an OpenAPI specification from the hub and generate the TypeScript client for the app, so that both sides stay aligned (CA-16).
  - Choose the hosting platform for the hub and database in a separate ADR before the first deployment.
  - Revisit this ADR if the team grows or after the hackathon.

## References

- Spring Boot 4 system requirements (JDK 17 to 25).
- Hack the Future 2026 Participant Pack: recommended stack (Angular or React, API-first, platform-agnostic).
- ADR-001: external Capture Hub. ADR-002: hexagonal architecture.
