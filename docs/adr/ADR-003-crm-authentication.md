# ADR-003: Connect the hub to each CRM with server-side credentials; no CRM credentials on devices

- **Status:** Accepted; rights of the Salesforce integration user refined by [ADR-016](ADR-016-salesforce-writes-and-matching.md)
- **Date:** 2026-12-08
- **Deciders:** Olawalé Saliman (Lead Developer, approver)
- **Informed:** Esther Muthiora (Business Analyst & PM)
- **Jira:** CA-64

## Context

Leads go to each organisation's own CRM: Salesforce, HubSpot or a CSV file (ADR-009). Scanners use phones that can be lost, and they often have no CRM licence. ADR-001 already states that only the hub talks to the CRM. This ADR decides **how** the hub authenticates with each CRM.

Forces at stake:

- **Security:** a lost phone must never expose access to a CRM.
- **No user in the loop:** the hub sends leads in the background, at any time.
- **Platform changes in 2026:** Salesforce restricts the creation of new Connected Apps and recommends External Client Apps; HubSpot no longer lets accounts create legacy private apps and is retiring its v1–v3 APIs.
- **Beta rule:** a Beta feature is never on the critical path.
- **MVP scale:** a handful of pilot organisations, each connected by the CaptureAnywhere team (CA-93).

## Options

1. **CRM credentials on the phone** (each scanner signs in to the CRM).
   - Cons: a CRM licence per scanner; a lost phone exposes the CRM. Rejected.
2. **One server-side credential per organisation, held only by the hub** (Salesforce Client Credentials flow, HubSpot static token).
   - Pros: no CRM licence for scanners; the connection does not depend on any person; one place to revoke; simple to build.
   - Cons: the hub becomes a sensitive component and its secrets must be encrypted (ADR-011); the app or token is set up in each customer's CRM.
3. **OAuth on behalf of an administrator** (authorization code flow: "Connect your Salesforce / HubSpot" button in the console).
   - Pros: the customer connects their CRM alone, without our help; no secret to copy by hand.
   - Cons:
     - Leads are written under one person's identity. If that person leaves or loses their CRM access, the refresh token stops working and leads stop flowing.
     - More to build: redirect and consent screens in the console, storage and renewal of refresh tokens, handling of revoked consent.
     - A single app usable by every customer org: a distributed External Client App for Salesforce, a public OAuth app for HubSpot (with its own review if listed on the marketplace).
     - Its value, self-service onboarding, only matters once there are many customers. During the pilots, the team connects each CRM.

## Decision

We choose **Option 2** for the MVP. Option 3 moves to **V2**, as part of self-service CRM connection, when the number of customers makes manual set-up too slow.

| CRM | How the hub authenticates |
|---|---|
| Salesforce | **External Client App** with the **OAuth 2.0 Client Credentials flow**, run as a dedicated **integration user** with a least-privilege permission set (create and update `Lead_Capture__c`, read Lead, Contact and Campaign, create CampaignMember). The hub stores the client id and secret, caches the access token and asks for a new one when it expires. |
| HubSpot | **Private app on the HubSpot developer platform with a static access token**, limited to one account and to the contact scopes. Calls use the date-based API versions, not the legacy v1–v3 APIs. **Service Keys** are simpler but were announced as a public beta: use them only once they are generally available. |
| CSV | No CRM credential. The administrator downloads the file from the console (CA-40). |

- The phone only holds its own device tokens (ADR-008). It never sees a CRM token.

## Consequences

- **Positive:** no CRM licence for scanners; a lost phone exposes nothing in the CRM; the connection survives staff changes; one place to revoke access.
- **Negative:**
  - In Salesforce, every lead is created by the integration user. The scanner's name is kept on `Lead_Capture__c` so that reports can show who captured it.
  - Each new organisation needs a set-up by the CaptureAnywhere team (about one hour, documented in a runbook).
  - CRM secrets in the hub must be encrypted and rotated (ADR-011).
- **Follow-up:** CA-35 (Salesforce connection), CA-41 (HubSpot adapter), CA-12 (integration user and permission set), CA-93 (organisation set-up and runbook). Tests: expired token, revoked app, missing permission, wrong organisation.

## References

- Salesforce, OAuth 2.0 Client Credentials Flow with an External Client App: https://help.salesforce.com/s/articleView?id=sf.remoteaccess_oauth_client_credentials_flow.htm&type=5
- Salesforce Spring '26: restriction of new Connected Apps: https://www.salesforce.com/blog/spring-26-release-architect-highlights/
- HubSpot, legacy private app creation sunset: https://developers.hubspot.com/changelog/legacy-private-app-creation-sunset
- HubSpot, Service Keys (public beta): https://developers.hubspot.com/changelog/service-keys
- HubSpot, legacy APIs and apps going unsupported: https://developers.hubspot.com/changelog/legacy-apis-and-legacy-apps-whats-going-unsupported-and-when
- ADR-001, ADR-008, ADR-011.
