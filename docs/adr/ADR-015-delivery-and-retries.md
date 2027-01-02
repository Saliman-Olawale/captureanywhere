# ADR-015: Deliver from the hub at once, retry in the hub, and wake it up with GitHub Actions

- **Status:** Accepted
- **Date:** 2026-12-25 (amended on 2026-12-28: form of the alert; on 2026-12-31: refused contacts in the console; on 2027-01-01: "Resend all")
- **Deciders:** Olawalé Saliman (Lead Developer, approver)
- **Informed:** Esther Muthiora (Business Analyst & PM)
- **Jira:** CA-103

## Context

The hub saves each capture with an outbox row (ADR-004), then sends it to the CRM. Something must also retry failed sends, delete contact details after 30 days and clean expired magic-link tokens (ADR-011).

On a Render free web service (ADR-013), the hub sleeps after 15 minutes without traffic, and cron jobs and background workers are paid. A sleeping hub retries nothing.

Two queues must not be confused:

| Queue | Where | If the scanner removes the app |
|---|---|---|
| Phone to hub | IndexedDB (ADR-005) | Captures not yet received are lost; the app warns and blocks leaving the event |
| Hub to CRM (this ADR) | PostgreSQL | Nothing is lost |

## Options

1. **A scheduler inside the hub only.** Simple, but it stops when the hub sleeps.
2. **A scheduler inside the hub, plus an hourly GitHub Actions workflow that wakes it up.** Free, already used for CI. Runs can be late or skipped.
3. **Ping the hub every few minutes so that it never sleeps.** Uses almost all of the 750 free hours and keeps the database awake too.
4. **A Render cron job, or a paid web service that never sleeps.** The cleanest, but paid.

## Decision

We choose **option 2** while the hub is on the free plan.

**Delivery**

- After saving a batch, the hub answers the phone (`RECEIVED`), then sends to the CRM straight away. The phone does not wait for the CRM.
- Outbox rows are taken with `FOR UPDATE SKIP LOCKED`, so two runs never send the same row at the same time.

**Retries** (outcome `RETRY`, ADR-014)

| When | What happens |
|---|---|
| After 1 minute, then 5 minutes | The hub retries while it is awake |
| Then every hour | The hub retries, woken up by GitHub Actions if needed |
| After 5 failed attempts | The administrator sees an alert in the console; retries go on |
| CRM access refused (401, 403, missing permission) | Same retries, but the alert is immediate: the data is good, the connection is not |
| 24 hours after reception | Status `ERROR`, reason `DELIVERY_EXPIRED`; the capture joins the refused contacts |

**The alert**

The hub works it out from the outbox: 5 failed attempts, or access to the CRM refused. It writes a warning in its log, without personal data, and the console shows it with the refused contacts (CA-47). No email is sent.

**After 24 hours**

- The refused contact is corrected or resent **from the phone** (CA-34). A resend starts a new 24-hour period. In the MVP, the console shows the refused contacts with their reason and exports them as CSV (CA-47): it does not correct them.
- **"Resend all" in the console** (added on 2027-01-01): the administrator sends again, unchanged, all the captures of the event with the reason `DELIVERY_EXPIRED`. Without it, each scanner would have to resend their own captures after an outage of the CRM. The other errors stay as they are.
- `DELIVERY_EXPIRED` is the only error that an unchanged resend sends to the CRM again. For any other reason, the hub answers `ERROR` without calling the CRM.
- If it still fails, the administrator exports the refused contacts as CSV and imports them by hand. They are reported before any deletion (ADR-011).

**Wake-up workflow**

- `.github/workflows/hub-jobs.yml`, hourly and not on the hour (GitHub is busiest then), plus a manual start.
- It calls one protected endpoint, `POST /internal/jobs/run`, with a token kept in GitHub Actions secrets, and waits long enough for the hub to start.
- The endpoint runs due retries, the 30-day purge and the token cleanup. Running it twice is harmless.

## When to remove the workflow

Delete `hub-jobs.yml`, its secret and the endpoint as soon as one of these is true:

- the hub moves to a **paid Render plan** (the instance no longer sleeps: the hub's own scheduler is enough);
- the hub moves to **another host** that keeps it running or offers scheduled jobs.

The delivery and retry rules above do not change.

## Consequences

- **Positive:** no cost; no capture is lost when the hub or a CRM is down; the scanner can remove the app once captures are received.
- **Negative:**
  - A retry can be late, because scheduled workflows can be delayed or dropped.
  - GitHub disables scheduled workflows of a public repository after 60 days without activity.
  - Waking the hub every hour uses free hours on Render and Neon: measure it during Sprint 1, and widen the interval if needed.
- **Follow-up:** CA-31 (resend rules), CA-37 (outbox and retries), CA-14 (deployed hub), CA-47 (alert and refused contacts in the console), CA-259 (30-day purge), CA-34 (refused contacts on the phone).

## References

- GitHub, events that trigger workflows (`schedule`): https://docs.github.com/en/actions/reference/workflows-and-actions/events-that-trigger-workflows
- GitHub, troubleshooting workflows: https://docs.github.com/en/actions/how-tos/troubleshoot-workflows
- Render, cron jobs: https://render.com/docs/cronjobs
- ADR-004, ADR-005, ADR-011, ADR-013, ADR-014.
