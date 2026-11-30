# ADR-001: Use an external Capture Hub rather than a 100% Salesforce solution

- **Status:** Accepted
- **Date:** 2026-11-30
- **Deciders:** Olawalé Saliman (Lead Developer, approver)
- **Informed:** Esther Muthiora (Business Analyst & PM)
- **Jira:** CA-62

## Context

Challenge 3 "Capture" asks for a universal lead scan: check-in, lead capture, link to contact, CRM sync or CSV export, offline sync and dashboard reporting.
The organisers confirmed that the solution must be a new build that plugs into several CRMs, not an extension of EventSpark's existing apps.

Forces at stake:

- **Who scans:** sponsors, partners and stand staff are mostly external to the host's Salesforce org. Giving each of them a Salesforce user in the host org costs a licence per person and exposes the org to external users.
- **Offline:** venue networks fail at peak times. Captures must survive with no signal for hours.
- **Multi-CRM:** each stand wants leads in its own CRM (Salesforce, HubSpot, or a CSV file).
- **System of record:** for EventSpark customers, Salesforce remains the place where Leads, Contacts, Campaigns and Delegates live.
- **Team and time:** two people, six two-week sprints, demo on 4 March 2027. The lead developer is strongest in Java and Spring Boot.

## Options

1. **100% Salesforce** — Lightning Web Components in the Salesforce mobile app, Flows and Apex.
   - Pros: no extra infrastructure; data never leaves Salesforce; native to the EventSpark ecosystem.
   - Cons:
     - **Licences:** every scanner needs a Salesforce user in the host org. On top of that, offline use of custom LWCs in the Salesforce mobile app (LWC Offline / Mobile Offline) requires the separate **Salesforce Mobile App Plus** licence, an add-on priced on request.
     - **Built for employees, not external scanners:** Mobile App Plus targets internal users. External users (Experience Cloud, Mobile Publisher) only get limited offline caching.
     - **Only primed data is offline:** offline users see only the records primed to the device through Briefcase Builder (for example at most 5 active briefcases per org and 50,000 records per user). Scanning an attendee who was not primed cannot be resolved against Salesforce until the network returns.
     - **No server logic offline:** Apex triggers, validation rules and Flows do not run offline; `@wire` and imperative Apex calls and external callouts fail without signal. Badge-token resolution, deduplication and multi-CRM delivery would all wait for the network.
     - **Device and platform constraints:** the LWC barcode scanner works only in the Salesforce mobile app and Mobile Publisher, not in a browser; not every base component is optimised for offline use, and Salesforce notes that the LWC Offline documentation is still evolving.
     - **Multi-CRM:** delivering leads to a stand's own non-Salesforce CRM is outside its scope.
2. **External Capture Hub (Spring Boot) with CRM adapters, Salesforce as system of record** — an installable web app (PWA) for scanners, a hub that owns the canonical lead model and syncs to each CRM through adapters.
   - Pros: scanners need no Salesforce licence; full control of the offline queue in the PWA; one canonical model feeding several CRMs; matches the team's strongest skills.
   - Cons: extra infrastructure to host and secure (hub, PostgreSQL); one more integration point with Salesforce to monitor; data transits outside Salesforce before reaching it.

## Decision

We choose **Option 2: an external Capture Hub with CRM adapters**, with Salesforce kept as the system of record for the host.
It is the only option that serves external scanners without per-user Salesforce licences, controls offline behaviour end to end, and meets the multi-CRM requirement confirmed by the organisers.

This ADR decides the **shape** of the solution (a PWA, a hub, adapters). It deliberately does not choose languages or frameworks: that is a separate decision, recorded in ADR-006 (technology stack).

## Consequences

- **Positive:** stands can be onboarded with an invitation only; adding a CRM means adding an adapter; offline behaviour is testable in our own code.
- **Negative:** we must host the hub, protect personal data in transit and at rest, and keep the Salesforce integration user secure.
- **Follow-up:**
  - ADR-002: structure the hub with ports and adapters (CA-63).
  - ADR-003: hub authentication to Salesforce with OAuth Client Credentials (CA-64).
  - ADR-004: idempotent sync with the client UUID as External ID (CA-65).
  - ADR-005: encrypted offline queue in the PWA (CA-66).
  - ADR-006: technology stack for the PWA, the hub and the database (CA-68).
  - ADR-007: zero-budget hosting (CA-69).

## References

- Hack the Future 2026 Participant Pack, Challenge 3 must-haves.
- Organiser answers (Noelle, November 2026): new build, must plug into several CRMs.
- EventSpark documentation: https://sparksmiths.aha.site/kb/eventspark-documentation
- Salesforce, Mobile Offline developer guide (introduction): https://developer.salesforce.com/docs/platform/mobile-offline/guide/intro.html
- Salesforce, LWC Offline-enabled apps (Mobile App Plus licence requirement): https://developer.salesforce.com/docs/platform/mobile-offline/guide/intro-enabled-apps.html
- Swapnil Zambare, "LWC Offline and the Mobile SDK" (priming, Apex and callouts offline): https://swapnilzambare.com/blog/lwc-offline-mobile-sdk/
- Jitendra Zaa, "Salesforce Mobile Offline complete guide 2026" (Briefcase limits, offline limitations for custom LWCs): https://www.jitendrazaa.com/blog/salesforce/salesforce-mobile-offline-complete-guide-2026-briefcase-2/
