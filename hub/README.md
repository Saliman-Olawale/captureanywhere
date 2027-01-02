# Capture Hub

Spring Boot service that receives captures from the scan app, stores them and delivers them to each organisation's CRM.

**Status:** the hub receives the captures of a scanner (CA-31), and an organisation can download the captures of an event as CSV (CA-40). It sends the captures to Salesforce at once, then retries for 24 hours (CA-35, CA-37). Scanners cannot sign in yet (CA-19), so online the captures stay closed. The hub is packaged with the `Dockerfile` for Render: 248 MB used out of 512 MB in a local test.

## Run it locally

You need Java 25 and Docker. From this folder:

```
docker compose up -d --wait
./mvnw spring-boot:run
```

- Health of each component: http://localhost:8080/actuator/health
- API documentation: http://localhost:8080/swagger-ui.html
- Tests: `./mvnw verify` (on Windows, use `.\mvnw.cmd`)
- Docker commands and their options: [docs/docker.md](../docs/docker.md)

### With the test scanner

Scanners cannot sign in before CA-19. To send captures from your computer, start the hub with the profile `dev`:

```
./mvnw spring-boot:run "-Dspring-boot.run.profiles=dev"
```

Every phone is then the scanner "Test scanner" of the event "Test event" (`DevelopmentConfiguration`). **Never use this profile on a server:** anyone could send captures. Without it, `/api/v1/captures` answers 401.

### Test by hand with Bruno

The requests are in the folder [`bruno/`](../bruno), versioned with the code. In [Bruno](https://www.usebruno.com/): **Open Collection**, choose this folder, then the environment `local`. Each request checks its answer, and its **Docs** tab says what to look at in Salesforce.

| Folder | What it checks | Hub |
|---|---|---|
| `health` | The hub, the database and Salesforce answer | Any |
| `captures` | A new person, a resend, a second scan, another name on the same email, no email | Profile `dev` |
| `closed-doors` | Every address answers 401 without a token | Without the profile `dev`, or environment `render` |
| `load` | 200 captures in one request | Profile `dev` |

- Run a whole folder with **Run**, in the menu of the folder. Do not run the whole collection: `closed-doors` and `captures` need two different hubs.
- **If the test organisation is connected to an org, the captures really arrive there:** only use fictitious contacts, and delete them afterwards.
- **No secret in these files.** If a request needs one, declare it in the environment with the box **Secret** ticked: Bruno then keeps it out of the file.
- These requests complete the automated tests, which CI runs on each pull request. They are never part of the hub: its `Dockerfile` only copies `hub/`.

To see what still waits, and why:

```
docker compose exec postgres psql -U hub -d captureanywhere -c "SELECT attempts, last_error, count(*) FROM outbox GROUP BY 1, 2"
```

### Encryption key

The secrets of the CRMs are encrypted in the database with AES-256-GCM ([ADR-011](../docs/adr/ADR-011-data-storage-and-retention.md)). The key is the environment variable `ENCRYPTION_KEY`: 32 random bytes in Base64. Create one in PowerShell:

```
$bytes = New-Object byte[] 32
[Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
[Convert]::ToBase64String($bytes)
```

- **It is a password:** keep a copy in a password manager, never in Git, a chat or a screenshot. If it is lost, every CRM must be connected again.
- **One key per environment:** your computer and Render do not share the same key.
- **Without a key** the hub starts and receives captures, but it cannot read or save the secret of a CRM.

### Connect an organisation to its Salesforce

First create the integration user and the External Client App in the org: [docs/salesforce.md](../docs/salesforce.md#8-connect-the-hub). Then, with the database started and `ENCRYPTION_KEY` set:

```
./mvnw spring-boot:run "-Dspring-boot.run.profiles=connect-salesforce"
```

- The command asks for the organisation id, My Domain, the Consumer Key and the Consumer Secret. The secret is not displayed, and it is encrypted before it is saved.
- It ends with `Salesforce: UP`, or `DOWN` with the reason given by Salesforce. Run it again to correct a value.
- The organisation of the profile `dev` has the id `00000000-0000-4000-8000-000000000001`.

**When Salesforce refuses the hub**, `/actuator/health` answers 503 with the component `salesforce` DOWN, and captures are still received. The host must therefore watch `/actuator/health/liveness`, which ignores Salesforce and the database: watching `/actuator/health` would restart the hub for nothing.

## Call the API

Every address is closed by default ([ADR-008](../docs/adr/ADR-008-identity-and-access.md)). Only the health check and the API documentation are open.

| Address | Access |
|---|---|
| `GET /actuator/health`, `GET /actuator/health/liveness` | Open: Render watches the second one |
| `/swagger-ui.html`, `/v3/api-docs` | Open until the first real organisation |
| `POST /api/v1/captures`, `POST /api/v1/captures/statuses` | A scanner. An API key does not open them |
| `GET /api/v1/events/{eventId}/captures/export` | API key of the organisation, in the header `X-API-Key` |
| `POST /internal/jobs/run` | The token of the workflow `hub-jobs`: see [below](#wake-the-hub-up-every-hour) |

- **Export:** `status=ERROR` keeps only the refused captures; `separator=SEMICOLON` suits an Excel in French.
- **Keys:** the database only stores the SHA-256 hash of a key. No screen or command creates a key yet; the tests do it in `TestData`.
- **In Swagger:** use the **Authorize** button to give the key.

**Logs:** a refused capture is logged with its id and the names of the wrong fields, never with their values. `logServerErrorDetail: false` in `application.yaml` stops PostgreSQL from quoting a refused row in its errors.

## Websites that may call the hub

A browser lets a web page call the hub only if the hub accepts the address of this page (CORS). The variable `SCAN_APP_ADDRESSES` lists them, separated by commas, without a slash at the end. Without it, only http://localhost:4200 is accepted.

On Render, service of the hub, **Environment:** add the stable address of the scan app and its previews, where `*` stands for the name of a preview:

```
https://captureanywhere-scan.captureanywhere.workers.dev,https://*-captureanywhere-scan.captureanywhere.workers.dev
```

- This is not a secret, and it does not replace the token: it only tells browsers which pages are ours.
- Bruno and Salesforce are not web pages: nothing changes for them.
- The console is not in the list: it calls the hub through its own address ([ADR-008](../docs/adr/ADR-008-identity-and-access.md)).

## Wake the hub up every hour

The hub sends a capture as soon as it receives it, and retries alone while it is awake. On Render free it falls asleep after 15 minutes without traffic, so the workflow [`hub-jobs`](../.github/workflows/hub-jobs.yml) calls `POST /internal/jobs/run` every hour ([ADR-015](../docs/adr/ADR-015-delivery-and-retries.md)). Set it up once, **before** the workflow is on `main`:

1. Create a token with the three PowerShell lines of [Encryption key](#encryption-key). Use a new value, never the encryption key itself.
2. **Render**, service of the hub, **Environment:** add `JOBS_TOKEN`.
3. **GitHub**, **Settings → Secrets and variables → Actions:** add the secret `JOBS_TOKEN` with the same value, and the variable `HUB_URL` with the address of the hub, without a slash at the end.

To try it, open **Actions → hub-jobs → Run workflow**. The log must show `202`.

| Status | Cause |
|---|---|
| `202` | The hub is awake and sends what is due |
| `401` | The token is missing on Render, or the two values differ |
| `000`, `502`, `503` | Wrong `HUB_URL`, or the hub did not start in time |

## Stack

Java 25, Spring Boot 4, Maven, PostgreSQL (Neon), Flyway, hosted on Render with Docker ([ADR-006](../docs/adr/ADR-006-technology-stack.md), [ADR-011](../docs/adr/ADR-011-data-storage-and-retention.md), [ADR-013](../docs/adr/ADR-013-render-hub-hosting.md)).

## Package layout ([ADR-002](../docs/adr/ADR-002-hexagonal-architecture.md), [ADR-014](../docs/adr/ADR-014-crm-port-and-registry.md))

Under `src/main/java/`:

```
com.captureanywhere.hub
├── domain/
│   ├── model/          Organisation, Event, Scanner, Capture, CrmType, CrmConnection, DeliveryResult
│   └── port/           CrmPort, repositories, EmailSender
├── application/        ReceiveCaptures, DeliverCaptures, ExportCaptures, CrmAdapterRegistry
├── adapters/
│   ├── in/rest/        scan app, console and public API
│   ├── in/cli/         commands for our team, run from a terminal
│   └── out/
│       ├── persistence/
│       ├── email/
│       └── crm/
│           ├── salesforce/
│           ├── hubspot/
│           └── csv/
└── config/             Spring beans, security
```

**Which way the dependencies go:** `adapters` → `application` → `domain`. The domain knows nobody.

| Rule (checked by ArchUnit from CA-14) | Why |
|---|---|
| `domain` imports no Spring, JPA or adapter class | The business rules are tested without a network or a database |
| `application` imports no adapter, and only `@Transactional` from Spring | A use case never names a CRM |
| A package in `crm/` never imports another CRM | Adding or changing a CRM does not touch the others |

**To add a CRM:** add the value to `CrmType`, add the package `adapters/out/crm/<name>/`, make it pass `CrmPortContractTest`, add its connection settings.

- Flyway scripts: `src/main/resources/db/migration/`.
- Tests, in `src/test/java/`: `HexagonalArchitectureTest` (ArchUnit) and `CrmPortContractTest` (same tests for each CRM that receives captures).
- A test that needs the hub and PostgreSQL uses `@IntegrationTest`: all of them share one hub and one database. `TestData` writes the fictitious rows.

OCR is not in the hub: business cards are read on the phone ([ADR-012](../docs/adr/ADR-012-on-device-ocr.md)).

## Related documents

- API contract: [docs/api/openapi-v1.yaml](../docs/api/openapi-v1.yaml)
- CRM authentication: [ADR-003](../docs/adr/ADR-003-crm-authentication.md)
- Adding a CRM: [ADR-014](../docs/adr/ADR-014-crm-port-and-registry.md)
- SQL without JPA: [ADR-020](../docs/adr/ADR-020-jdbc-without-jpa.md)
- Zero duplicates, outbox: [ADR-004](../docs/adr/ADR-004-idempotent-sync.md)
- Delivery and retries: [ADR-015](../docs/adr/ADR-015-delivery-and-retries.md)
- Salesforce writes and matching: [ADR-016](../docs/adr/ADR-016-salesforce-writes-and-matching.md)
- Emails: [ADR-019](../docs/adr/ADR-019-email-delivery.md)
- Identity and access: [ADR-008](../docs/adr/ADR-008-identity-and-access.md)
- Tables: [docs/data-model.md](../docs/data-model.md)
- Test cases: [docs/test-cases-s1.md](../docs/test-cases-s1.md)
