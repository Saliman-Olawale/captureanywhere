# Salesforce DX project

Salesforce side of CaptureAnywhere: custom objects (`Lead_Capture__c`), Flows, Apex, reports and Agentforce assets.
Metadata lives in `force-app/main/default/` and is validated by CI on every pull request that changes this folder.

**Status:** the `Lead_Capture__c` object, its page, its permission sets and its key tests (CA-36).

## What goes here

The hub writes `Lead_Capture__c` only. The Flow and Apex of this project do the rest: Lead, Contact and Campaign ([ADR-016](../docs/adr/ADR-016-salesforce-writes-and-matching.md)).

| Folder in `force-app/main/default/` | Content | Story |
|---|---|---|
| `objects/` | `Lead_Capture__c`, its fields and list views | CA-36 |
| `permissionsets/` | `Hub_Integration` for the integration user, `Lead_Capture_User` for sales reps | CA-36 |
| `flows/` | Record-triggered Flow on `Lead_Capture__c` | CA-38 |
| `classes/` | Apex matching and its tests | CA-38 |
| `reports/`, `dashboards/` | Leads per event | CA-48 |

The Salesforce CLI creates these folders with the first metadata.

## One org for the hackathon

We use a single Developer Edition org with the EventSpark trial installed (namespace `evsprk`).
It serves development, CI validation and the demo.

## Connect your machine

```bash
npm install --global @salesforce/cli      # once
sf org login web --alias capture-anywhere --set-default
sf org display                             # check the org and its API version
```

Run the commands from the `salesforce/` folder. If one answers `NoDefaultEnvError`:

1. Run `sf org list`. If the org is not in the list, connect it again with the second command above.
2. Choose it for this folder: `sf config set target-org capture-anywhere`. Do not add `--global`: a local choice, kept in `.sf/config.json`, always wins over the global one.

## Daily commands

| Need | Command |
|---|---|
| Pull a change made in the org | `sf project retrieve start --metadata "CustomObject:Lead_Capture__c"` |
| Deploy to the org | `sf project deploy start --source-dir force-app` |
| Validate without deploying (what CI does) | `sf project deploy validate --source-dir force-app` |
| Run Apex tests | `sf apex run test --wait 10` |

A Developer Edition org has no source tracking: always name what to move. All commands and the dev, UAT, production path: [docs/salesforce.md](../docs/salesforce.md).

## CI secret

CI validates against the same org through the GitHub Actions secret `SF_CI_AUTH_URL`:

1. Run `sf org auth show-sfdx-auth-url --target-org capture-anywhere`, confirm, and copy the value (it starts with `force://`). Recent CLI versions hide it in `sf org display --verbose`.
2. In GitHub: Settings → Secrets and variables → Actions → New repository secret → name `SF_CI_AUTH_URL`.

Treat this value as a password: never commit it, never paste it in an issue or chat.
CI only logs in when `force-app/` contains metadata, so the secret is needed from the first metadata pull request.

## Test data

`data/delegates-test.csv` holds 20 fictitious Delegates with `@example.com` addresses (reserved domain, no email can reach a real person).
Import it with the Data Import Wizard (Delegate/Guests tab → Import) after replacing `PASTE_EVENT_FUNCTION_ID` with the Id of the test Event/Function.

## API version

`sourceApiVersion` is set to `68.0`, the version of the org on 27/12/2026. If `sf org display` shows a higher API version, you can raise it; never set it above the org's version.
