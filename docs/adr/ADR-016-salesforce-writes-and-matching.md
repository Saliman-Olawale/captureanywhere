# ADR-016: The hub writes `Lead_Capture__c`; Salesforce automation does the rest

- **Status:** Accepted
- **Date:** 2026-12-25 (amended on 2026-12-26: the email is required, and one matching rule for every CRM, CA-16; amended on 2026-12-28: check-in and refused consent; amended on 2026-12-29: content of a new Lead; amended on 2026-12-31: owner of a new Lead, correction of a Lead; amended on 2027-01-01: owner in HubSpot)
- **Deciders:** Olawalé Saliman (Lead Developer, approver)
- **Informed:** Esther Muthiora (Business Analyst & PM)
- **Jira:** CA-103
- **Refines:** ADR-003 (rights of the integration user) and ADR-009 (creation of the Campaign)

## Context

One capture leads to several records in Salesforce: a Lead or an existing Contact, a Campaign, its member statuses, a Campaign member and an email opt-out. ADR-003 gives the integration user a short permission set that does not cover all of them.

`Lead_Capture__c` keeps **every scan**. The Lead or Contact is **the person**. One person can have several scans.

## Options

1. **The hub writes every record through the API.** One place for the logic, but wide rights for the integration user and many calls per capture.
2. **The hub writes `Lead_Capture__c` only; automation in the org writes the rest.** Few rights, one call per batch, and rules an administrator can read. Part of the logic lives in Salesforce.

## Decision

We choose **option 2**, for Salesforce only.

The hub talks to every CRM through the same port, `CrmPort` (ADR-014). Behind it, each adapter calls the API of its own CRM: Salesforce and HubSpot have different APIs, and neither can be used for the other. The rules below are shared; only the way to apply them changes:

| Rule | Salesforce | HubSpot | CSV |
|---|---|---|---|
| Entry point in the hub | `CrmPort` | `CrmPort` | `CrmPort` |
| What the adapter calls | Salesforce REST API | HubSpot CRM API | No API: marks the capture as ready to export |
| What the adapter writes | `Lead_Capture__c` | The contact and its scan details | Nothing: `ExportCaptures` writes the file |
| Who finds or creates the person | Flow and Apex in the org | The adapter | Nobody: one row per scan |
| No company | `[Not provided]` (Company is required on a Lead) | Property left empty | Empty cell |
| No email | Refused by the hub | Refused by the hub | Refused by the hub |

### In Salesforce

- A record-triggered **Flow** on `Lead_Capture__c` calls a bulk **Apex** action for matching: two captures of the same new person can arrive in one batch, and one person must give one Lead.
- The integration user gets a versioned permission set: create, edit and read `Lead_Capture__c`, and read what its lookups need. No right to write Lead, Contact, Campaign or CampaignMember.
- Apex states its access mode explicitly, and allows the save when a standard duplicate rule only warns.
- The Campaign comes from the "Send to scanner" button. Otherwise the automation creates it with the first capture, finding it again by the id of our event.

### Finding the person

The hub trims emails and puts them in lower case for every CRM.

1. **A Contact with this email and this name**, before a Lead. Several: the most recently modified.
2. **Otherwise an unconverted Lead with this email and this name.** Several: the most recently modified.
3. **Otherwise a Contact, then an unconverted Lead, with this email and another name.** Several: the most recently modified. The record is not changed.
4. **Otherwise a new Lead**, linked to the capture.

In every case, the capture is saved in `Lead_Capture__c` and linked to the person. There is **one `Lead_Capture__c` per scan and one Lead or Contact per person**.

A new Lead receives, in standard fields only: first name, last name, email, phone, job title, company, rating (Hot, Warm, Cold), the lead source "CaptureAnywhere", and a description with the event, for example "Captured at Roadshow Abidjan". Answers, notes and consent stay on the capture.

**Owner of a new Lead**, in this order:

1. The person who scanned, if the work email they gave is the email of an active user of the org (CA-261). Apex finds the user: the hub only sends the email with the capture.
2. Otherwise, the active lead assignment rule of the org (CA-38).
3. Otherwise, the integration user.

**In HubSpot, the same first rule** (added on 2027-01-01, CA-41): the adapter finds the active owner with this email through the Owners API and writes it on the new contact. Otherwise the contact has no owner. A CSV export has no owner.

The owner of an existing record never changes.

The same rule applies to a **check-in**: an unknown person becomes a Lead, because a Campaign member must be a Lead or a Contact. Nobody asks for consent at the entrance, so `Consent__c` stays unticked and `Consent_At__c` stays empty, which means "not asked".

### Email required, phone optional

- The app does not save a contact without an email, and the hub refuses it (`INVALID_DATA`, field `contact.email`). This is our rule: Salesforce itself requires a last name and a company on a Lead, not an email.
- We never write a made-up address: everyone without an email would share it and be matched to the same person.
- The phone number is optional.

### One rule for every CRM

The email finds the record. The name only chooses between several records with the same email.

| Email | First and last name | Result |
|---|---|---|
| Known | Same | Linked to the existing record |
| Known | Different, for example a shared address `info@` | Linked to the existing record, which stays unchanged; the scan keeps its own name |
| Unknown | Any | New record |

- **The scan keeps its own name** on `Lead_Capture__c` (Salesforce), in the note (HubSpot) or on its row (CSV).
- **In Salesforce, a different name is flagged:** when the capture is linked, Apex ticks `Name_Differs__c` on `Lead_Capture__c`. The list view "Names to check" shows these captures, so that nobody is forgotten. The sales rep creates a Lead for a new person, or clears the box for a typing mistake. HubSpot and CSV need no flag: the name is in the note or on the row.
- **Why not a second record:** in HubSpot, the email is the unique identifier of a contact. The same rule everywhere avoids one logic per CRM.
- **Names are compared** without letter case, accents and extra spaces. If the record in the CRM has no first name, the last name is enough.
- **Phone numbers are never compared.**

### Refused consent

This is the **only change** the automation makes to a record it did not create.

| Person | Email opt-out |
|---|---|
| New Lead | Ticked |
| Existing record, same email and same name | Ticked |
| Existing record, same email and another name | Unchanged: the refusal stays on the capture. On a shared address, one person must not opt another one out |
| Consent given later | Never unticked: only the person, or the organisation, removes an opt-out |

HubSpot follows the same rule through its communication preferences API (CA-41).

### Correction after delivery

A scanner can correct a capture that is already in the CRM (CA-27). The capture is always updated. Its Lead is updated too, but only if CaptureAnywhere created it **and** it is linked to this capture only. Otherwise the Lead does not change: it may hold the work of a sales rep, or the details of another scan.

### Campaign member status

The status only goes up: `Scanned`, then `Attended`. A scan after check-in does not remove the attendance. Both scans stay in `Lead_Capture__c`.

## Consequences

- **Positive:** a leaked integration secret gives no direct right on Leads or Contacts (at worst, false captures add Leads or tick an opt-out); one call per batch; no lost scan and no invented data.
- **Negative:** Salesforce holds logic that needs its own tests; an attendee who gives no email cannot be captured; a person who gives two emails has two Leads until someone merges them; a second person who shares an address has no Lead of their own until a sales rep handles the flagged scan.
- **To verify in CA-12:** that automation started by the integration user can create a Campaign without the Marketing User option.
- **Business rules** (matching order, missing data, same person, status) validated by Olawalé on 25 and 26/12/2026; Esther is informed.
- **Follow-up:** CA-12, CA-36 (`Capture_Type__c`, `Name_Differs__c`), CA-38, CA-39, CA-26 (opt-out), CA-41, CA-261 (owner), CA-27 (correction).

## References

- Salesforce Object Reference, Lead: https://developer.salesforce.com/docs/atlas.en-us.object_reference.meta/object_reference/sforce_api_objects_lead.htm
- HubSpot, Contacts API: https://developers.hubspot.com/docs/api-reference/latest/crm/objects/contacts/guide
- ADR-003, ADR-004, ADR-009, ADR-014.
