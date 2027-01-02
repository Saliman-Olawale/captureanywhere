# Web (Angular workspace)

One Angular workspace with the scan app, the web console and a shared library ([ADR-010](../docs/adr/ADR-010-front-end-workspace.md)).

**Status:** both applications open. The scan app can be installed and opens without a network (CA-15). Its 12 screens, still empty, and its navigation bar are in place (CA-72). The console comes with CA-83.

## Commands

You need Node.js 24 or 26. From this folder, `npm install` once, then:

| Need | Command |
|---|---|
| Work on the scan app | `npm start`, then http://localhost:4200 |
| Work on the console | `npm run start:console` |
| Run every test, with the coverage | `npm test`, then open `coverage/<project>/index.html` |
| Build both applications | `npm run build` |
| Check the manifest and the service worker, after a build | `npm run test:pwa` |
| Check the files that go online, after a build | `npm run test:online` |
| Serve the scan app like Cloudflare, with its security headers, after a build | `npm run serve:online`, then http://localhost:4200 |
| Try the installed app, after a build | `npm run serve:pwa`, then http://localhost:4200 |

**The service worker only exists in the build**, not with `npm start`: a cache would hide your changes. To try the offline mode, use `npm run serve:pwa`, open the page, wait 5 seconds, then:

- **The app opens without its server:** stop the command and reload.
- **The app says "Offline.":** press F12, choose **Network**, then **Offline** instead of **No throttling**. The app follows the network of the device: stopping the server is not enough.

**Without a session, every address opens "Join the event".** Until the invitation link exists (CA-79), choose **Start a test session** there. To end it: F12, **Application**, **Local storage**, delete `test-session`, then reload.

**A new version arrives at the next start:** the app opens at once with the version it has, and downloads the new one a few seconds later.

**The tests fail below 80% of lines or branches covered**, in each project, on your computer and in the CI. The threshold is in `angular.json`. A file that no test opens counts too. Only `main.ts` and `app.config.ts` are left out: they start the application, and the build checks them.

## Online

Scan app: https://captureanywhere-scan.captureanywhere.workers.dev · Console: https://captureanywhere-console.captureanywhere.workers.dev

Cloudflare builds and publishes both applications by itself: a pull request gets its own address, a merge updates the stable one ([ADR-007](../docs/adr/ADR-007-zero-budget-hosting.md)). No key of Cloudflare is stored in GitHub.

| File | What it decides |
|---|---|
| `projects/<app>/wrangler.jsonc` | Name of the site, folder to publish, and "any unknown address opens the app" |
| `projects/<app>/public/_headers` | Security headers: which scripts run, which addresses are called, who uses the camera |

**Settings of each site in Cloudflare** (Workers & Pages, the site, Settings, Build):

| Setting | Scan app | Console |
|---|---|---|
| Name of the Worker | `captureanywhere-scan` | `captureanywhere-console` |
| Root directory | `web/projects/scan` | `web/projects/console` |
| Build command | `cd ../.. && npm ci && npx ng build scan` | `cd ../.. && npm ci && npx ng build console` |
| Deploy command | `npx wrangler deploy` | `npx wrangler deploy` |
| Preview command | `npx wrangler versions upload` | `npx wrangler versions upload` |
| Build variable `NODE_VERSION` | `24` | `24` |
| Build watch paths | `web/*` | `web/*` |

- The name of the Worker and the one of `wrangler.jsonc` must be the same, otherwise the build fails.
- We use `versions upload` for the previews, not `wrangler preview`, which is still in open beta.
- The hub only answers to the addresses listed in `SCAN_APP_ADDRESSES` ([hub/README.md](../hub/README.md)).
- Cloudflare does not build pull requests that come from a fork: a stranger cannot publish a page under our address. Checked by others, not written in its documentation: look at the first one that arrives.
- **If a screen works with `npm start` but not online,** open the browser console: a line "Content Security Policy" means that `_headers` blocks something.

**What the headers protect against.** They follow the [OWASP list](https://cheatsheetseries.owasp.org/cheatsheets/HTTP_Headers_Cheat_Sheet.html) and the [Angular guide](https://angular.dev/best-practices/security).

| Header | Protection |
|---|---|
| `Content-Security-Policy` | Only our scripts run, only the hub is called, no other website can show our page in a frame |
| `require-trusted-types-for` | Text, for example the name read from a QR code, can never become code |
| `Permissions-Policy` | Camera for the scan app only; no microphone, no position |
| `Referrer-Policy`, `X-Robots-Tag` | The invitation link is given to no other website and no search engine |
| `Strict-Transport-Security` | Always HTTPS |
| `X-Content-Type-Options`, `Cross-Origin-*` | Other websites cannot misuse our files or our window |

- **Known limit:** `style-src` keeps `'unsafe-inline'`, because Angular adds its styles while it runs. Angular accepts it for files served without a server of ours. It concerns styles only, never scripts.
- **A new library that starts its own script** (camera, OCR) must be approved in `service-worker-file.ts`, otherwise the browser blocks it.

## Folders

The hexagonal layout is for the hub only ([ADR-014](../docs/adr/ADR-014-crm-port-and-registry.md)). The front end follows the Angular workspace structure.

| Folder | Content | Stories |
|---|---|---|
| `projects/scan/` | Scan app (PWA): capture, encrypted offline queue, OCR, check-in | CA-15, CA-72 |
| `projects/console/` | Web console: magic-link sign-in, events, leads, phones | CA-83 |
| `projects/shared/` | Design system, generated API client, FR/EN translations | CA-73, CA-74, CA-76 |

In `scan`, each screen has its own file and its line in `app.routes.ts`:

| Screens | Navigation bar | Session needed |
|---|---|---|
| `/home`, `/leads`, `/sync`, `/settings` | Yes | Yes |
| `/setup`, `/scan`, `/capture/:id/…`, `/leads/:id`, `/check-in` | No: they use the whole height | Yes |
| `/join`, page not found | No | No |

**Rules**

- `scan` and `console` use `shared`, never each other: `import { Brand } from 'shared'`. The applications compile it with their own code, so it needs no build.
- Only `scan` has a service worker.
- The API client is generated from the contract, never written by hand (CA-74).
- The apps talk to the hub only, never to a CRM.

## Related documents

- API contract: [docs/api/openapi-v1.yaml](../docs/api/openapi-v1.yaml)
- Offline queue and sync: [ADR-005](../docs/adr/ADR-005-offline-queue-and-sync.md)
- Contact details kept on the phone: [ADR-017](../docs/adr/ADR-017-phone-retention.md)
- Translations with Transloco: [ADR-018](../docs/adr/ADR-018-translation-library.md)
- Identity and access: [ADR-008](../docs/adr/ADR-008-identity-and-access.md)
- Business card OCR on the phone: [ADR-012](../docs/adr/ADR-012-on-device-ocr.md)
- Screens: [clickable mockup](../docs/mockup/README.md)
