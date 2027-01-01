# ADR-007: Host the PWA, hub and database on free tiers

- **Status:** Accepted; partially superseded by [ADR-013](ADR-013-render-hub-hosting.md) for the hub host (Render instead of Cloud Run); front-end host changed on 2026-12-31 (Cloudflare Workers instead of Pages, CA-86)
- **Date:** 2026-11-29
- **Deciders:** Olawalé Saliman (Lead Developer, approver)
- **Informed:** Esther Muthiora (Business Analyst & PM)
- **Jira:** CA-69

## Context

ADR-006 chose Angular (PWA), Java 25 + Spring Boot 4 (hub) and PostgreSQL. The team has **no hosting budget and no domain name** for the hackathon.

Forces at stake:

- **HTTPS is mandatory** for the PWA on a phone: camera access and service workers only work in a secure context (`https://` or `localhost`).
- **Java costs more memory and starts slower** than Node.js or Go. On free tiers this shows up as slower cold starts, not as a bill.
- **Free tiers sleep.** A service or database that goes to sleep must wake up fast enough for a pilot or a jury demo.
- **Card requirement:** some free tiers require a billing account (credit card) even when usage stays free.
- **Portability:** the hub and database must stay easy to move if a free tier changes. Several providers reduced their free tiers in 2025-2026.

Free-tier figures below were checked on 2026-11-29 and must be re-checked before the first deployment.

## Options

### PWA (static files)

1. **Cloudflare Pages** — 500 builds per month, unlimited sites, static requests and bandwidth; free `*.pages.dev` HTTPS address; preview URL per pull request.
2. **Netlify / Vercel** — similar developer experience; bandwidth capped on free plans.
3. **GitHub Pages** — free, but no per-PR previews and fewer header and redirect controls (service worker caching headers).
4. **Cloudflare Workers with static assets** (added on 2026-12-31) — the Cloudflare documentation now tells new projects to start here rather than on Pages. Static requests are free, `_headers` files work, each pull request gets a preview URL. A Worker can also relay the calls of the console to the hub.
   - Cons: the single-page fallback is not automatic, it needs one setting.

### Hub (Spring Boot container)

1. **Google Cloud Run** — pay per use with a monthly free tier (180,000 vCPU-seconds, 360,000 GiB-seconds, 2 million requests for request-based billing); scales to zero; free `*.run.app` HTTPS address.
   - Cons: a billing account (card) is required; cold start on the first request after idle.
2. **Render (free web service)** — 512 MB RAM, 0.1 CPU, no card.
   - Cons: sleeps after 15 minutes without traffic and takes about a minute to wake up; 0.1 CPU makes a Spring Boot start slow.
3. **Oracle Cloud Always Free (Ampere A1 VM)** — a full VM, now limited to 2 OCPU and 12 GB RAM.
   - Cons: we administer the server ourselves (OS, TLS, updates); users report frequent "out of capacity" errors when creating A1 instances.

### Database (PostgreSQL)

1. **Neon (Free)** — 1 GB storage and 100 CU-hours per project per month, scale to zero after 5 minutes, no card, no time limit. A suspended compute resumes in a few hundred milliseconds.
2. **Supabase (Free)** — dedicated Postgres, 500 MB per project, 2 active projects, no card.
   - Cons: **a Free project is paused after one week of low activity** and must be resumed before use. Supabase also bundles Auth, Storage and Realtime, which the hub does not need (Spring Boot covers them).
3. **Render Postgres (free)** — Cons: the free database expires 30 days after creation. Rejected.

## Decision

| Component | Choice | Fallback |
|---|---|---|
| Scan app and console | Cloudflare Workers with static assets (Pages until 2026-12-31) | Cloudflare Pages |
| Hub | Google Cloud Run (with a 1 USD budget alert) | Render free web service (no card) |
| Database | Neon Free | Supabase Free |

**Why:**

- **Zero cost, no domain:** every choice gives a free HTTPS address.
- **Workers over Pages:** nothing is online yet, so the change costs nothing today and avoids a migration later. The console needs a relay on its own address, because Safari blocks third-party cookies (CA-83): a Worker can do it.
- **Neon over Supabase:** both are standard PostgreSQL and meet our needs (size, no card, JDBC). The difference is idle behaviour. Neon sleeps after 5 minutes and **wakes automatically in milliseconds**; Supabase pauses after a week and needs a manual resume. Weeks without traffic are likely between pilots and the final, so Neon removes a demo-day risk.
- **Cloud Run over Render:** Cloud Run bills only real processing time, so its free allowance is large for demos, and it starts a Java container with a full vCPU. Render stays the no-card fallback.
- **Portability:** the hub is a standard container and the database is plain PostgreSQL. Moving provider means changing a deployment target and a connection string, not code.

## Testing locally vs hosted

| What | Local | How |
|---|---|---|
| Hub + PostgreSQL | Yes | Docker / Testcontainers |
| PWA in a desktop browser, offline included | Yes | `localhost` is a secure context |
| Hub → Salesforce (OAuth, upsert) | Yes | Outbound calls from the developer machine |
| PWA on a real phone (camera, install, airplane mode) | Through a tunnel | `cloudflared tunnel --url http://localhost:4200` (temporary `*.trycloudflare.com` HTTPS address, no account) |
| Cold start, real network behaviour | No | Only once hosted |
| Jury demo and pilots | No | Stable hosted URLs |

## Consequences

- **Positive:** no hosting cost; HTTPS everywhere; every pull request can get a PWA preview URL.
- **Negative:**
  - Cold starts on the hub (Java) and the database after idle periods.
  - A card is needed for Cloud Run.
  - Free-tier terms can change without notice.
- **Follow-up:**
  - Reduce hub start time: cap JVM memory; evaluate Spring Boot AOT / CDS, or a GraalVM native image (longer builds, to be tested).
  - Add a deployment workflow (GitHub Actions) on merge to `main`, from sprint 3, when offline sync is ready.
  - Before each demo, send a warm-up request a few minutes ahead.
  - Re-check every free-tier limit before the first deployment and before the final.

## References

- Cloudflare Pages pricing and limits: https://pages.cloudflare.com/
- Cloudflare Pages documentation, advice for new projects: https://developers.cloudflare.com/pages/llms-full.txt
- Cloudflare, Migrate from Pages to Workers: https://developers.cloudflare.com/workers/static-assets/migrate-from-pages/
- Google Cloud Run pricing: https://cloud.google.com/run/pricing
- Render free tier: https://render.com/docs/free
- Neon plans: https://neon.com/docs/introduction/plans
- Supabase pricing: https://supabase.com/pricing
- Oracle Cloud Always Free resources: https://docs.oracle.com/en-us/iaas/Content/FreeTier/resourceref.htm
- Cloudflare Quick Tunnels: https://developers.cloudflare.com/cloudflare-one/networks/connectors/cloudflare-tunnel/do-more-with-tunnels/trycloudflare/
- ADR-006: technology stack.
