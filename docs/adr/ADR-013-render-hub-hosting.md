# ADR-013: Host the Capture Hub on a Render free web service instead of Cloud Run

- **Status:** Accepted
- **Date:** 2026-12-25
- **Deciders:** Olawalé Saliman (Lead Developer, approver)
- **Informed:** Esther Muthiora (Business Analyst & PM)
- **Jira:** CA-101
- **Supersedes:** ADR-007, for the hub host only (the PWA and database choices stay)

## Context

ADR-007 chose Google Cloud Run for the hub, with Render as the no-card fallback. Creating the Cloud Run billing account asks for a card and a 30 USD charge. The team has no hosting budget for the hackathon, so Cloud Run is no longer an option.

The hub skeleton (CA-14) is the first story that deploys the hub, so the host must be settled before it starts.

Forces at stake:

- **Zero cost and no card.**
- **A Java 25 + Spring Boot 4 container** (ADR-006) must start and run within the host's limits.
- **Offline-first app:** the phone keeps its queue and retries (ADR-005), so a slow first request is acceptable; a lost capture is not.
- **Background work:** sending the outbox, retries, the 30-day purge (ADR-011) and the cleanup of magic-link tokens.
- **Demo on 4-5 March 2027:** the hub must answer quickly during the jury demo.

Render figures below were checked on 2026-12-25 in Render's documentation and must be re-checked before the final.

## Options

1. **Google Cloud Run** (ADR-007's choice) — large free allowance, a full vCPU per instance.
   - Cons: a card and a 30 USD charge to open the billing account. Rejected for this reason.
2. **Render free web service** (ADR-007's fallback) — no card; builds a Docker image from the repository; free HTTPS address; custom domains supported.
   - Cons:
     - 0.1 CPU and 512 MB RAM;
     - spins down after 15 minutes without inbound traffic and takes about a minute to spin up;
     - one instance only;
     - local files are lost on every redeploy, restart or spin-down;
     - no free background workers or cron jobs;
     - outbound ports 25, 465 and 587 are blocked;
     - 750 free instance hours per workspace per month.
3. **Oracle Cloud Always Free VM** — more CPU and memory.
   - Cons: we administer the server ourselves (OS, TLS, updates), and users report "out of capacity" errors when creating instances (ADR-007).

## Decision

We choose **option 2, a Render free web service**, because it is the only option that costs nothing, needs no card and runs our container without server administration. ADR-007 had already kept it as the fallback, and the hub stays a standard container, so moving later means changing a deployment target, not code.

| Setting | Value |
|---|---|
| Service type | Web service, Free instance type |
| Runtime | Docker, built from `hub/Dockerfile` (Dockerfile path set in the service settings) |
| Region | An EU region close to the Neon project (to confirm at creation) |
| Health check | Spring Boot Actuator health endpoint |
| Secrets | Render environment variables, never in Git |
| Database | Neon (unchanged): pooled URL for the application, direct URL for Flyway |

How we live with the limits:

- **Memory and CPU:** cap the JVM heap and use a small connection pool. CA-14 measures memory use and start time on Render and records them.
- **Spin-down:** the phone's queue and retries (ADR-005) absorb a slow first request. The console and the Salesforce button show a waiting state. We send a warm-up request before the demo.
- **No free background jobs:** background work runs inside requests or is triggered from outside. The design is decision D2, to be recorded in ADR-014 before CA-37.
- **No SMTP:** magic-link emails go through an email provider with an HTTP API (decision D6, before CA-83).
- **One service only:** we deploy one free web service and do not keep it awake around the clock, so the 750 hours are enough.

## Consequences

- **Positive:** no hosting cost and no card; HTTPS address included; deployment from the same repository and Dockerfile; Neon and Cloudflare Pages are unchanged.
- **Negative:**
  - The first request after 15 minutes of idle time takes about a minute.
  - 0.1 CPU makes the Spring Boot start slow, and 512 MB leaves little room.
  - Background work needs its own design (ADR-014).
  - Render's documentation gives no figure for the included outbound bandwidth or for the traffic threshold that can suspend a free service.
  - Free-tier terms can change without notice.
- **Follow-up:**
  - CA-14: Dockerfile under `hub/`, Render service, health check, JVM memory settings; acceptance criterion "the hub starts and runs within 512 MB", start time recorded.
  - ADR-014 (decision D2): background processing without a cron job, before CA-37.
  - Decision D6: an email provider with an HTTP API, before CA-83.
  - CA-96: the Apex callout to the hub must handle the spin-up time (default timeout 10 s, maximum 120 s).
  - ADR-011: the "host's secret store" for the encryption key is now Render's environment variables.
  - Re-check Render's free-tier limits before the final, and send a warm-up request before the demo.

## References

- Render, Deploy for Free: https://render.com/docs/free
- Render, Do Render apps sleep or have cold starts?: https://render.com/articles/do-render-apps-sleep-or-have-cold-starts
- Render, Docker on Render: https://render.com/docs/docker
- ADR-005 (offline queue and sync), ADR-006 (technology stack), ADR-007 (zero-budget hosting), ADR-011 (data storage and retention).
