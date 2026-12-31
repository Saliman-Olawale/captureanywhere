# ADR-004: Make sync idempotent with a client-generated capture id, used as an External ID in the CRM

- **Status:** Accepted
- **Date:** 2026-12-08 (amended on 2026-12-31: a HubSpot contact already known is not changed, ADR-016)
- **Deciders:** Olawalé Saliman (Lead Developer, approver)
- **Informed:** Esther Muthiora (Business Analyst & PM)
- **Jira:** CA-65

## Context

With a poor network, the same lead can be sent several times:

- the phone sends, the hub saves, but the answer is lost, so the phone sends again;
- the hub sends a batch to the CRM, the call times out, so the hub sends it again.

The promise is **zero duplicates**. A duplicate lead in the CRM costs sales time and trust.

## Options

1. **Rely on CRM duplicate rules** (Salesforce matching rules, HubSpot de-duplication by email).
   - Cons: a lead without an email is duplicated; rules differ per CRM; a blocked duplicate becomes a sync error.
2. **The hub assigns an id when it first receives a capture.**
   - Cons: if the answer to the phone is lost, the phone does not know that id and sends again: a new id, a duplicate.
3. **The phone generates a UUID when the capture is created (`clientCaptureId`), and every step uses it as its idempotency key.**
   - Pros: works offline; the same id from the phone to the CRM; every retry is safe.
   - Cons: an External ID field is needed in each CRM.

## Decision

We choose **Option 3**.

- **Phone:** `clientCaptureId` is a UUID v4 (`crypto.randomUUID()`), created when the capture is saved. It never changes, even when the lead is edited before sync.
- **Hub API:** `POST /api/v1/captures` accepts a batch and returns a result per capture. The `capture` table has a unique constraint on `client_capture_id`. A capture received twice is not created twice: the hub updates the existing row if the content changed and returns the same result.
- **Hub to Salesforce:** **upsert with sObject Collections** on `Lead_Capture__c`, External ID field `Client_Capture_Id__c` (unique), up to **200 records per call**, `allOrNone=false`, so a failing record does not block the others. A record-triggered Flow then links the capture to a Lead or Contact (CA-38) and to the Campaign (CA-39).
- **Hub to HubSpot:** the contact is found by its email, which is always present (ADR-016). An unknown email creates a contact; a known contact is **not changed**, and the scan is added to it as a note. `clientCaptureId` is kept with the scan, so that sending again adds nothing. The exact calls are confirmed by a test in CA-41.
- **CSV:** `clientCaptureId` is a column of the file, so a re-import into any tool can de-duplicate.
- **Outbox:** the hub sends to the CRM from an `outbox` table filled in the same transaction as the capture. A crash between "saved" and "sent" cannot lose or duplicate a lead.

## Consequences

- **Positive:** retries are safe everywhere (phone, hub, CRM); an edit after sync updates the same CRM record; the rule is easy to test.
- **Negative:**
  - One more field per CRM (`Client_Capture_Id__c` in Salesforce, a unique property in HubSpot).
  - Two scans of the same person are two captures (two meetings). The person is de-duplicated at Lead or Contact level by the Flow (Salesforce) or by email (HubSpot).
- **Follow-up:** CA-31 (idempotent hub API), CA-36 (field in Salesforce), CA-37 (batch upsert), CA-41 (HubSpot). Tests: same batch sent twice; lost answer; 201 captures (two calls); one invalid record among 200; edit after sync.

## References

- Salesforce REST API, Upsert Records Using sObject Collections: https://developer.salesforce.com/docs/atlas.en-us.api_rest.meta/api_rest/resources_composite_sobjects_collections_upsert.htm
- HubSpot CRM API, batch upsert by unique property value: https://developers.hubspot.com/docs/api-reference/latest/crm/objects/objects/batch/upsert-objects
- ADR-002, ADR-005, ADR-009.
