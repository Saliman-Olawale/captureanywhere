# ADR-008: Sign in administrators with a magic link and scanners with an event invitation link

- **Status:** Accepted
- **Date:** 2026-12-06 (amended on 2026-12-28 and 2026-12-29: duration of the phone session, export with the API key; amended on 2026-12-31: optional email of the scanner, no invitation between administrators; amended on 2027-01-01: end of scanning, two devices per administrator, access cut by our team; amended on 2027-01-02: renewal of the refresh token, joining on iPhone, secret of the link after a `#`)
- **Deciders:** Olawalé Saliman (Lead Developer, approver)
- **Informed:** Esther Muthiora (Business Analyst & PM)
- **Jira:** CA-82

## Context

The MVP is deliberately simple: **one event, one scan app, leads captured offline, sent to the organisation's own CRM (Salesforce, HubSpot or CSV), and a way to follow them.** Events with stands are a later version (V2).

Two kinds of people need access:

- **Administrators** of a customer organisation use a web console to create events, share the invitation link and follow leads.
- **Scanners** (colleagues on site) only use the scan app on their phone. They have no account and often no CRM licence.

Forces at stake:

- **Multi-CRM:** identity must not depend on any CRM. A HubSpot or CSV customer has no Salesforce login.
- **Simplicity and deadline:** the MVP must be demo-ready on 4 March 2027 with one developer. Passwords bring storage, reset flows and brute-force protection.
- **Offline:** a scanner must stay signed in for the whole event without network.
- **Security:** a lost phone must be revocable; no CRM credentials on devices (ADR-001).

## Options

1. **Username and password for administrators** — classic form login.
   - Pros: familiar.
   - Cons: password storage and hashing, reset by email anyway, brute-force and credential-stuffing protection; more code for no MVP value.
2. **Magic link by email for administrators** (Spring Security One-Time Token Login) — the administrator types an email address and receives a single-use link.
   - Pros: no password to store or reset; built into Spring Security; the email address is verified by design.
   - Cons: needs an email delivery service; depends on the user's mailbox.
3. **Passkeys (WebAuthn)** — Spring Security supports them.
   - Pros: strongest, phishing-resistant.
   - Cons: registration flow and device management; too much for the MVP.
4. **"Sign in with Salesforce / Google" (OpenID Connect)**.
   - Pros: no identity to manage for those users.
   - Cons: one provider per customer type; does not cover every customer; app registration per provider.
5. **Admin screens inside Salesforce only** (Lightning components).
   - Pros: no sign-in to build for Salesforce customers.
   - Cons: excludes HubSpot and CSV customers, so it cannot be the only admin entry point.

For scanners, only one option fits the constraints: an **event invitation link** followed by device-bound tokens (already described in CA-19).

## Decision

**Administrators (web console): Option 2, magic link by email.**

- The first administrator of each pilot organisation is created by the CaptureAnywhere team (CA-93). There is no public sign-up in the MVP.
- A link is single-use, valid for 15 minutes, and sent only to a registered address. The page always answers "if this address is registered, a link has been sent", so it never reveals which addresses exist.
- The team also adds the other administrators in the MVP (CA-93). Inviting one from the console comes later (V2).
- The team can cut the access of an administrator, for example after a hacked mailbox, and give it back: no link is sent any more and the open sessions are closed (CA-93, CA-83; added on 2027-01-01).
- At most one link per minute and per address. The page shows the same message, so the limit reveals nothing (added on 2026-12-28).
- Console session: HTTP-only, secure cookie, 8 hours maximum. The console calls the hub through its own address, because Safari blocks third-party cookies (added on 2026-12-28). CA-83 checks that this relay accepts the start time of the hub.
- In a browser with an active session, the sign-in page opens "My events" and no email is sent (added on 2027-01-01).
- **Two devices at most per administrator** (added on 2027-01-01). A third sign-in closes the oldest session, which says why. Refusing the new device instead would let an intruder who is already signed in lock out the real administrator. "Sign out of all devices" closes every session. This limit does not concern scanners: their number stays unlimited.
- No blocking by IP address: the address of a real administrator changes between Wi-Fi and mobile network, often on the day of the event.
- The sessions are kept in the database: the hub sleeps on Render free, and sessions in memory would be lost ([ADR-013](ADR-013-render-hub-hosting.md)).
- Salesforce customers also follow their leads with Salesforce reports and dashboards (CA-48), using their usual Salesforce login. This is reporting, not a second admin entry point.

**Scanners (scan app): event invitation link + device-bound tokens.**

- Each event has one invitation link, created by the hub when the event is created (from the console or through the public API). It holds a random secret of at least 128 bits. The hub keeps a hash to verify it and an encrypted copy so that the console can show the link again at any time. It is valid until the event ends. The administrator can replace it; phones already registered stay active.
- **The secret comes after a `#`** (added on 2027-01-02, CA-79): `https://<scan app>/j#<secret>`. A browser never sends this part of an address, so the secret cannot stay in the logs of Cloudflare, in those of a messaging app that shows a preview of the link, or in those of another website. The app reads it, removes it from the address bar, and sends it only to the hub, in the body of `POST /scanners`.
- Opening the link registers the phone: 15-minute JWT access token + refresh token bound to the device, revocable from the console (CA-80). The session works offline.
- The scanner types their name and, if they want, their **work email**. The email only gives them their new leads in the CRM (ADR-016, CA-261): a note on the screen says so. It is not verified and never gives an access. It is deleted with the registration of the phone.
- Scanning stops **24 hours** after the end of the last day of the event, in its time zone: at the end of the next day. It was 5 days until 2027-01-01; a shorter delay keeps people unrelated to the event out of its reports. The refresh token stays valid until **30 days** after the end, only to send the captures left on a phone that stayed offline (CA-17, CA-19).

- **The refresh token changes at each renewal** (added on 2027-01-02, CA-19). The previous one stays valid until the new one is used once, then it is refused. RFC 9700 asks for this change, or for a token tied to the device by cryptography. Without the tolerance, one answer lost on a bad network would lock the phone out with its captures.
- The answer of the renewal also carries the event: a phone already registered learns the new name and dates (added on 2027-01-02, CA-95).
- The same phone that joins the same event twice stays one scanner, with the last name typed (added on 2027-01-02).
- **On iPhone, the app is installed first** (added on 2027-01-02, CA-79, CA-75). An app on the Home Screen does not share its storage with Safari, so a session opened in Safari is lost there. The page asks to add the app to the Home Screen, and the "Join" screen has a field to paste the link. To confirm on a real iPhone before building it.

**Systems (public API): one API key per organisation.**

- Used by the "Send to scanner" button on the Salesforce Campaign (CA-96) to create an event through `POST /api/v1/events` (CA-95).
- Created by the CaptureAnywhere team in the MVP, shown once, stored hashed, revocable. In Salesforce it lives in an External Credential, never in code.
- It also protects the CSV export (CA-40), so that the export is safe online before the console exists (CA-83). The key then opens contact details: each use has its own key, so that one can be revoked without stopping the others.
- Every address of the hub is closed by default. Only the health check and, until the first real organisation, the API documentation are open.

**Later (V2):** passkeys, "Sign in with Salesforce / Google", inviting another administrator, stand administrators, a Salesforce component on the EventSpark event record.

## Consequences

- **Positive:** no password anywhere; one identity model for every CRM; little security code to write and test.
- **Negative:** the console depends on email delivery. The provider is Brevo, in development too ([ADR-019](ADR-019-email-delivery.md)). Secrets stay outside Git.
- **Negative:** someone who reads the mailbox of an administrator also receives the sign-in link. The limit of two devices and the cut of the access reduce the damage; only passkeys (V2) prevent it.
- **Negative:** on iPhone, joining takes one more step: install, then paste the link.
- **Negative:** revoking a phone takes effect when its access token expires (15 minutes at most), and its unsynced leads can no longer be sent.
- **Follow-up:** CA-83 (console sign-in), CA-79 (invitation link), CA-19 (scanner session), CA-80 (revocation), CA-93 (organisation set-up), CA-95 (public API key), CA-261 (email of the scanner). Tests: single-use and expired links, unknown address, replaced invitation link, revoked device, missing or revoked API key, third device, sign-out of all devices, disabled administrator, both limits at the end of the event.

## References

- Spring Security, One-Time Token Login: https://docs.spring.io/spring-security/reference/servlet/authentication/onetimetoken.html
- Spring Security, Passkeys: https://docs.spring.io/spring-security/reference/servlet/authentication/passkeys.html
- RFC 3986, section 3.5 (the part after `#` is used by the browser only): https://www.rfc-editor.org/rfc/rfc3986#section-3.5
- RFC 9700, OAuth 2.0 security, section 2.2.2 (refresh tokens): https://datatracker.ietf.org/doc/rfc9700/
- WebKit bug 181849, storage of Home Screen apps: https://bugs.webkit.org/show_bug.cgi?id=181849
- ADR-001 (no CRM credentials on devices), ADR-009 (domain model).
