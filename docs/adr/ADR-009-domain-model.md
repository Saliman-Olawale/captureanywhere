# ADR-009: Keep a simple domain model (organisation, event, scanner, capture)

- **Status:** Accepted
- **Date:** 2026-12-06 (amended on 2026-12-31: Salesforce creates its own Campaign, ADR-016)
- **Deciders:** Olawalé Saliman (Lead Developer, approver)
- **Informed:** Esther Muthiora (Business Analyst & PM)
- **Jira:** CA-92

## Context

The first backlog was built around a host event with exhibitor stands. Most customers do not need stands: they run their own roadshows, open days, seminars or conferences, and their own team captures the leads. Some use Salesforce, others HubSpot, others no CRM at all.

The MVP must therefore answer one simple need: **one event, one scan app, leads captured offline, sent to the organisation's own CRM, and a way to follow them.** Events with stands are an improved version (V2).

The canonical data contract (CA-16) and the hub skeleton (CA-14) depend on this decision.

## Options

1. **Model centred on host events and stands** (`Event` → `Exhibitor` → `Capture`).
   - Pros: fits trade shows with sponsors.
   - Cons: forces a stand on every customer; the CRM is tied to the event host; more screens and rules for the MVP.
2. **Simple model, stands as a later optional extension** (`Organisation` → `Event` → `Scanner` → `Capture`).
   - Pros: matches the MVP; one rule for CRM delivery; V2 can add stands without breaking the contract.
   - Cons: events with stands are not covered until V2.
3. **Fully generic model with teams, roles and event types from day one**.
   - Pros: covers every case.
   - Cons: more concepts to explain, build and test than the MVP needs.

## Decision

We choose **Option 2**.

```
Organisation (its connected CRM: Salesforce, HubSpot or CSV)
 └─ Event (name, dates, time zone, invitation link, crmEventRef?)
     └─ Scanner (name typed on the phone, device)
         └─ Capture (type LEAD | CHECK_IN, contact, qualification, consent, clientCaptureId)
```

- **One delivery rule:** a capture always goes to the CRM of the organisation that owns the event.
- **Two ways to create an event, one model:** in the web console, or from the CRM through the public API. For Salesforce, the "Send to scanner" button on a Campaign calls the API with the Campaign id.
- **`crmEventRef`** links our event to the event record in the CRM (a Salesforce Campaign id; the HubSpot equivalent is chosen in CA-41). When the event was created in the console, that record is created with the first lead: in Salesforce by the Flow and Apex of the org, never by the hub (ADR-016); in HubSpot by the adapter (CA-41). Leads per event can then be counted in the CRM with its own reports.
- **Check-in** is a capture of type `CHECK_IN`: same queue, same sync, same adapters (attendance status in the CRM).
- **Capture sources:** QR vCard, manual entry, business card OCR.
- **Extension path for V2 (no breaking change):** an optional `stand` reference (another organisation) on scanners and captures; the EventSpark badge token as a new capture source.

## Consequences

- **Positive:** fewer concepts; the contract, the app and the console stay small; multi-CRM works for every customer, not only for stands.
- **Negative:** trade shows with independent exhibitors wait for V2 (CA-18, CA-67).
- **Follow-up:** CA-16 (contract v1 with `Organisation`, `Event`, `Scanner`, `Capture`, `SyncResult`), CA-17 (create an event in the console), CA-95 (public API), CA-96 (Salesforce Campaign button), CA-39 (link leads to the CRM event), CA-79 (invitation link), CA-93 (organisation and CRM connection), CA-43 (check-in).

## References

- ADR-002 (hexagonal architecture), ADR-008 (identity and access).
- `docs/architecture.md` (system overview).
