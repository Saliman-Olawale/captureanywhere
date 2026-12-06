# Salesforce DX project

Salesforce side of CaptureAnywhere: custom objects (`Lead_Capture__c`), Flows, Apex, reports and Agentforce assets.
Metadata lives in `force-app/main/default/` and is validated by CI on every pull request.

## One org for the hackathon

We use a single Developer Edition org with the EventSpark trial installed (namespace `evsprk`).
It serves development, CI validation and the demo.

## Connect your machine

```bash
npm install --global @salesforce/cli      # once
sf org login web --alias ca-dev --set-default
sf org display                             # check the org and its API version
```

Run the commands from the `salesforce/` folder.

## Daily commands

| Need | Command |
|---|---|
| Pull changes made in the org | `sf project retrieve start` |
| Deploy to the org | `sf project deploy start` |
| Validate without deploying (what CI does) | `sf project deploy validate --source-dir force-app` |
| Run Apex tests | `sf apex run test --wait 10` |

## CI secret

CI validates against the same org through the GitHub Actions secret `SF_CI_AUTH_URL`:

1. Run `sf org display --target-org ca-dev --verbose` and copy the `Sfdx Auth Url` value (it starts with `force://`).
2. In GitHub: Settings → Secrets and variables → Actions → New repository secret → name `SF_CI_AUTH_URL`.

Treat this value as a password: never commit it, never paste it in an issue or chat.
CI only logs in when `force-app/` contains metadata, so the secret is needed from the first metadata pull request.

## Test data

`data/delegates-test.csv` holds 20 fictitious Delegates with `@example.com` addresses (reserved domain, no email can reach a real person).
Import it with the Data Import Wizard (Delegate/Guests tab → Import) after replacing `PASTE_EVENT_FUNCTION_ID` with the Id of the test Event/Function.

## API version

`sourceApiVersion` is set to `66.0`. If `sf org display` shows a higher API version, you can raise it; never set it above the org's version.
