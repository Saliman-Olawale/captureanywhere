# ADR-016: The hub writes `Lead_Capture__c`; Salesforce automation does the rest

- **Status:** Accepted
- **Date:** 2026-12-25 (amended the same day: the email is required, CA-16)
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

1. **A Contact with this email**, before a Lead. Several: the most recently modified.
2. **Otherwise an unconverted Lead with this email.** Several: the most recently modified.
3. **Otherwise a new Lead**, linked to the capture.

In every case, the capture is saved in `Lead_Capture__c` and linked to the person.

### Email required, phone optional

- The app does not save a contact without an email, and the hub refuses it (`INVALID_DATA`, field `contact.email`). This is our rule: Salesforce itself requires a last name and a company on a Lead, not an email.
- We never write a made-up address: everyone without an email would share it and be matched to the same person.
- The phone number is optional.

### Same person, same event

The hub also recognises a person by first and last name. It does this once, for every CRM. Now that every capture has an email, this gives the same result as the email match; the rule is kept as it was validated:

- **Same person:** same first name and last name (case, accents and spaces ignored) in the same event, and nothing contradicts it. Two different emails, or two different companies, mean two people. A missing value contradicts nothing.
- **The phone number is not used**, because people do not always give it.
- The hub gives these captures the same `personKey`. Each adapter sends it, so the new scan joins the Lead or Contact that the first one created.
- An email match (above) always comes first.
- **Another event:** no comparison by first and last name, only by email.

### Campaign member status

The status only goes up: `Scanned`, then `Attended`. A scan after check-in does not remove the attendance. Both scans stay in `Lead_Capture__c`.

## Consequences

- **Positive:** a leaked integration secret cannot change Leads or Contacts; one call per batch; no lost scan and no invented data.
- **Negative:** Salesforce holds logic that needs its own tests; an attendee who gives no email cannot be captured.
- **To verify in CA-12:** that automation started by the integration user can create a Campaign without the Marketing User option.
- **Business rules** (matching order, missing data, same person, status) validated by Olawalé on 25/12/2026; Esther is informed.
- **Follow-up:** CA-12, CA-36 (`Person_Key__c`, `Capture_Type__c`), CA-38, CA-39, CA-26 (opt-out), CA-41 (HubSpot: `personKey` as a unique property, to confirm).

## References

- Salesforce Object Reference, Lead: https://developer.salesforce.com/docs/atlas.en-us.object_reference.meta/object_reference/sforce_api_objects_lead.htm
- HubSpot, Contacts API: https://developers.hubspot.com/docs/api-reference/latest/crm/objects/contacts/guide
- ADR-003, ADR-004, ADR-009, ADR-014.
