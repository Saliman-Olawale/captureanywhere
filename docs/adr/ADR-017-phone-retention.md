# ADR-017: Keep contact details on the phone for 24 hours after delivery

- **Status:** Accepted
- **Date:** 2026-12-25
- **Deciders:** Olawalé Saliman (Lead Developer, approver)
- **Informed:** Esther Muthiora (Business Analyst & PM)
- **Jira:** CA-103
- **Supersedes:** the minimisation rule of ADR-005 (deletion as soon as a capture is `RECEIVED`)

## Context

ADR-005 deletes contact details as soon as the hub has the capture. But scanners must be able to correct a lead (CA-27), CA-53 and the mockup say 24 hours, and the hub may still discover an error when it sends to the CRM.

## Options

1. **Delete at `RECEIVED`.** The least data on the phone, but no correction is possible.
2. **Delete 24 hours after delivery.** Covers the event day and late corrections.
3. **Keep until the scanner leaves the event.** Personal data can stay for weeks.

## Decision

We choose **option 2**.

| State on the phone | Contact details |
|---|---|
| Not yet delivered (`PENDING`, `SENDING`, `RECEIVED`) | Kept, encrypted |
| Delivered (`IN_CRM`, `READY_TO_EXPORT`) | Deleted 24 hours after delivery |
| `ERROR` | Kept until corrected and delivered, or deleted by the scanner |

- After deletion, the phone keeps the id, name, company, temperature and status, as in ADR-005.
- A web app cannot run while it is closed: if the delay ends then, deletion happens at the next opening.
- Leaving the event still deletes everything at once, and stays blocked while captures are not `RECEIVED`.

## Consequences

- **Positive:** corrections work; the mockup, CA-27 and CA-53 agree.
- **Negative:** contact details stay on the phone one day longer, encrypted.
- **Follow-up:** CA-53, CA-27, CA-29, CA-78. Tests: boundary values around 24 hours.

## References

- ADR-005, ADR-011, ADR-014.
