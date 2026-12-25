# ADR-016: The hub writes `Lead_Capture__c`; Salesforce automation does the rest

- **Status:** Accepted
- **Date:** 2026-12-25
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

We choose **option 2**, for Salesforce only. The rules below are shared; each CRM applies them its own way:

| Rule | Salesforce | HubSpot | CSV |
|---|---|---|---|
| Who writes | Hub: `Lead_Capture__c`. Automation: the rest | The adapter, through the API | Columns of the file |
| No company | `[Not provided]` (Company is required on a Lead) | Property left empty | Empty cell |
| No email | Lead with an empty email | Contact with an empty email | Empty cell |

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

### Without an email

- A Lead is created with an empty email, listed under "Email to complete".
- We never write a made-up address: everyone without an email would share it and be matched to the same person.
- **Same event, same person:** no second Lead. The hub computes `personKey`, a hash of the event id, first name, last name and phone (or company if there is no phone), after normalising them. The new scan is linked to the Lead that already has this key.
- **Another event:** the key differs, so a new Lead is created.
- Limit: if the phone is given in one scan and not in the other, the person is not recognised.

### Campaign member status

The status only goes up: `Scanned`, then `Attended`. A scan after check-in does not remove the attendance. Both scans stay in `Lead_Capture__c`.

## Consequences

- **Positive:** a leaked integration secret cannot change Leads or Contacts; one call per batch; no lost scan and no invented data.
- **Negative:** Salesforce holds logic that needs its own tests; two people with the same name and no phone or company count as one within an event.
- **To verify in CA-12:** that automation started by the integration user can create a Campaign without the Marketing User option.
- **To confirm by Esther:** the matching order, the two rules for missing data, and the status rule.
- **Follow-up:** CA-12, CA-36 (`Person_Key__c`, `Capture_Type__c`), CA-38, CA-39, CA-26 (opt-out), CA-41 (HubSpot: `personKey` as a unique property, to confirm).

## References

- Salesforce Object Reference, Lead: https://developer.salesforce.com/docs/atlas.en-us.object_reference.meta/object_reference/sforce_api_objects_lead.htm
- HubSpot, Contacts API: https://developers.hubspot.com/docs/api-reference/latest/crm/objects/contacts/guide
- ADR-003, ADR-004, ADR-009, ADR-014.
