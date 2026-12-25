# ADR-019: Send magic-link emails through the Brevo API

- **Status:** Accepted
- **Date:** 2026-12-25
- **Deciders:** Olawalé Saliman (Lead Developer, approver)
- **Informed:** Esther Muthiora (Business Analyst & PM)
- **Jira:** CA-103 (used by CA-83)

## Context

Administrators sign in with a link sent by email (ADR-008). The hub runs on a Render free web service, which blocks the outbound SMTP ports 25, 465 and 587 (ADR-013), so the provider needs an HTTP API. The team has no domain name yet, and no budget during the hackathon. The volume is a few emails a day.

## Options

1. **Gmail API with a Gmail account.** Free, but in test mode the authorisation expires after 7 days; leaving test mode requires publishing the application, and the send permission is subject to Google's verification.
2. **Resend.** 100 emails a day for free, but without a verified domain it only sends to our own address.
3. **Brevo.** 300 emails a day for free, no card, HTTP API. Accepts a Gmail sender, but replaces the visible address with one of its own.

## Decision

We choose **option 3, Brevo**, behind the `EmailSender` port (ADR-014).

| Stage | Sender |
|---|---|
| Development, hackathon and demo | A Gmail address verified in Brevo |
| Automated tests (CI) | None: a fake `EmailSender` keeps the message in memory |
| Live use | An address on our own domain, authenticated in Brevo |

The API key stays in environment variables, on Render and on the developer's computer, never in Git. Development and demo share the same daily limit of 300 emails.

## Consequences

- **Positive:** no cost; development uses the same path as the demo, so problems show early; the provider can be changed without touching the use cases.
- **Known limit of the demo, to tell the jury:** the recipient sees a replacement address and the email can land in spam. A domain name removes this limit before live use; no code changes.
- **Before the demo:** send a link to the mailbox used on stage, check where it arrives, and keep a session already open as a backup.
- **Follow-up:** CA-83 (sign-in), CA-59 (demo script), domain name before the pilots.

## References

- Brevo, sender requirements: https://help.brevo.com/hc/en-us/articles/14925263522578
- Google, publishing status and test users: https://support.google.com/cloud/answer/15549945
- Gmail API scopes: https://developers.google.com/workspace/gmail/api/auth/scopes
- Resend, sending from the test domain: https://resend.com/docs/knowledge-base/403-error-resend-dev-domain
- ADR-008, ADR-013, ADR-014.
