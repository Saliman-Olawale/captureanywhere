# Salesforce commands and release path

The Salesforce CLI (`sf`) commands used in this project, with their options, then the path of a change when a company has three orgs: dev, UAT and production. Add a command here when we use it for the first time.

Run the commands from the `salesforce/` folder. Options checked with version 2.162.7 of the CLI.

## 1. In short

| I want to | Command |
|---|---|
| Connect an org | `sf org login web --alias capture-anywhere --set-default` |
| See my connected orgs | `sf org list` |
| Open the org in the browser | `sf org open` |
| Check which org I am using | `sf data query --query "SELECT Id, Name FROM Organization"` |
| Bring a change made in Setup into Git | `sf project retrieve start --metadata "CustomObject:Lead_Capture__c"` |
| Test a deployment without saving anything | `sf project deploy start --source-dir force-app --dry-run --test-level RunLocalTests` |
| Deploy to the org | `sf project deploy start --source-dir force-app` |
| Run the Apex tests | `sf apex run test --code-coverage --result-format human --wait 10` |

**Words:** *metadata* is the configuration and the code (objects, fields, Flows, Apex). *Data* is the records. The CLI deploys metadata; records do not follow. *Retrieve* goes from the org to the computer, *deploy* from the computer to the org.

## 2. Connect to an org

### `sf org login web --alias capture-anywhere --set-default`

Opens the browser. You sign in there; the CLI never sees the password.

| Option | Meaning |
|---|---|
| `--alias` | A short name for this org |
| `--set-default` | The org used when a command has no `--target-org` |
| `--instance-url https://test.salesforce.com` | Needed for a **sandbox**. The default is `https://login.salesforce.com` |

### Other commands for orgs

| Command | Use |
|---|---|
| `sf org list` | The connected orgs and the default one |
| `sf org display --target-org <alias>` | Id, user and API version of an org |
| `sf config set target-org <alias>` | Changes the default org of this project |
| `sf org logout --target-org <alias>` | Disconnects an org from this computer |
| `sf org auth show-sfdx-auth-url --target-org <alias>` | Shows the auth URL for the CI secret. **It is a password:** never in Git, a chat or a screenshot |

`--target-org` (short: `-o`) works on nearly every command. Use it each time the org is not the default one.

## 3. Read an org

| Command | Use |
|---|---|
| `sf data query --query "SELECT ..."` | Runs a SOQL query |
| `sf sobject list --sobject custom` | Lists the custom objects |
| `sf sobject describe --sobject <name> --json` | Fields, types and picklist values of an object |

## 4. Move metadata

**Our org is a Developer Edition: it has no source tracking.** The CLI does not know what changed, and does not warn about conflicts. So always say what to move, with `--metadata` or `--source-dir`, and commit before a retrieve: it overwrites the local files.

### What a deployment does, and does not do

**The CLI never copies one org to another.** Everything goes through the files on your computer:

```
dev org  --retrieve-->  your files (Git)  --deploy-->  uat org  --deploy-->  prod org
```

| Trap | What happens | What to do |
|---|---|---|
| A change made in Setup in dev, never retrieved | It is **not** in UAT after the deployment | `retrieve` from dev, commit, then deploy |
| Files not up to date, or the wrong branch | An old version is deployed | `git status` and `git log -1` before each deployment |
| A component missing from the list or the folder | It stays as it is in the org. **Nothing is deleted** | To delete, use a destructive manifest |
| The wrong alias, or no `--target-org` | The change goes to the default org, maybe production | Always write `--target-org`. Never make production the default org |

### `sf project retrieve start`

| Option | Example |
|---|---|
| `--metadata` (`-m`), by type and name | `"CustomObject:Lead_Capture__c"`, `"Flow:My_Flow"`, `"ApexClass:MyClass*"` |
| `--source-dir` (`-d`), files already in the project | `force-app/main/default/flows` |

### `sf project deploy start`

| Option | Meaning |
|---|---|
| `--source-dir force-app` | What to deploy |
| `--dry-run` | Checks and runs the tests, saves nothing |
| `--test-level RunLocalTests` | Runs all the Apex tests of the org, except those of installed managed and unlocked packages |
| `--wait 30` | Minutes to wait for the result |

Other values of `--test-level`: `NoTestRun`, `RunSpecifiedTests` (with `--tests`), `RunAllTestsInOrg`, and `RunRelevantTests`, which is in **Beta**: we do not use it.

### Deploy a list: `--manifest`

A manifest (`package.xml`) is a list of components. Only what is in the list is deployed, instead of the whole folder.

```
sf project generate manifest --source-dir force-app --name package-deploy.xml --output-dir manifest
sf project deploy start --manifest manifest/package-deploy.xml --target-org uat --dry-run --test-level RunLocalTests
sf project deploy start --manifest manifest/package-deploy.xml --target-org uat --test-level RunLocalTests
```

- One manifest can list all the components of a change, of any type: objects, Flows, Apex, permission sets.
- It only holds **names**, not content. After an edit of a file already in the list, there is nothing to update. Add a line only for a new component.
- It is optional: `--source-dir force-app` deploys the whole project without a manifest. Use a manifest to release only a part.
- List what the change depends on: a Flow that uses a new field needs this field in the list, or in the org already.
- With three orgs, keep the same manifest and the same commit, and change only `--target-org`: `dev`, `uat`, then `prod`. For production, use `validate` then `quick`.
- `--manifest`, `--source-dir` and `--metadata` cannot be used together.

### `sf project deploy validate` and `quick`

Made for **production**. `validate` checks, runs the tests and returns a job ID. `quick --job-id <id>` then deploys the same content without running the tests again. The job ID is valid for 10 days.

Our CI uses `validate` on each pull request, and never deploys. The Salesforce documentation advises `deploy start --dry-run` for a sandbox and says nothing about a Developer Edition. Checked on our org: `validate` works, Apex tests included (CA-36, PR #35).

### `sf project deploy report --use-most-recent`

Shows the state of the last deployment.

### `sf org assign permset --name <permission set>`

Gives a permission set to your user. Useful after a deployment: a new field is not visible until a permission set or a profile gives access to it.

## 5. Today: one org

We have one Developer Edition org, `capture-anywhere`, for development, CI and the demo.

1. Create the branch `CA-<number>-<description>`.
2. Make the change: in Setup then `retrieve`, or in the files then `deploy start`.
3. Run the Apex tests.
4. Commit, push, open the pull request. The CI validates the metadata.
5. Merge. The org already has the change: nothing more to deploy.

**The limit:** we test where we develop. Nothing proves that the change works in another org. The next section shows how a company avoids this.

## 6. With three orgs: dev, UAT and production

We do **not** have this set-up: a Developer Edition cannot create sandboxes. This is the path to follow for a real customer project.

| Org | Type | Who | For what |
|---|---|---|---|
| **dev** | Developer or Developer Pro sandbox: metadata, no records | Developers, admins | Build and run the unit tests. One sandbox per developer |
| **uat** | Partial Copy (a sample of the records, refresh every 5 days) or Full (all the records, every 29 days) | Business users, tester | Acceptance test with realistic data |
| **prod** | The company's real org | Everyone | Real work. **No change is made directly here** |

**Git is the reference, not an org.** A change goes one way: dev, Git, UAT, production.

```
dev  --retrieve-->  branch  --pull request-->  main  --deploy-->  uat  --same commit-->  prod
```

### The path

| Step | Action | Command | To go on |
|---|---|---|---|
| 1. Build | Change in the dev sandbox, then bring it into the branch | `sf project retrieve start -o dev -m "Flow:My_Flow"` | Apex tests pass |
| 2. Review | Pull request; the CI checks the metadata against UAT | `sf project deploy start -o uat -d force-app --dry-run -l RunLocalTests` | CI green, one approval |
| 3. Deploy to UAT | After the merge | `sf project deploy start -o uat -d force-app -l RunLocalTests` | Smoke test passes |
| 4. Accept | Business users run the acceptance tests | none | No blocking bug, **written approval** |
| 5. Validate for production | One or two days before. Put a Git tag on the accepted commit | `sf project deploy validate -o prod -d force-app -l RunLocalTests` | Job ID received |
| 6. Release | At the agreed time, outside busy hours | `sf project deploy quick -o prod --job-id <id>` | Deployment succeeded |
| 7. Check | Manual steps, then smoke test in production | none | Users informed |

If UAT finds a bug, go back to step 1. Never fix it in UAT: the correction would be missing in Git and lost at the next refresh.

### What does not follow the metadata

Write these steps in the release notes, with the name of the person who does them.

- **Records:** configuration records, test data.
- **Secrets and connections:** each org has its own External Client App and integration user. Never use production credentials in a sandbox.
- **Permission sets:** the permission set is deployed, its assignment to users is not.
- **Record Ids:** an Id can be different in each org. Never write one in a Flow or in Apex.

### Differences in production

- **Apex:** at least 75% of the code must be covered by tests.
- **Flows arrive inactive** by default. Activate them by hand, or tick *Deploy processes and flows as active* in Process Automation Settings: the Apex tests must then cover enough active Flows. Sandboxes and Developer Edition orgs deploy them as active, so this surprise only appears in production.
- **Emails:** a new sandbox only sends system emails (Deliverability: *System email only*). Check it before and after each test: a UAT org with real records must never write to real customers.
- **Personal data:** Partial Copy and Full sandboxes contain real people. Mask the data or limit the access.

### If the release fails

- **The deployment fails:** production does not change. By default everything is cancelled. Fix, then start again from step 1.
- **It succeeds but something is wrong:** deactivate the Flow first if it is the cause. Then revert the commit in Git and deploy the previous version by the same path. Components that were *added* stay in the org: they are removed with a destructive manifest (`--post-destructive-changes`).
- **Records already changed do not come back.** Export them before a risky release.

### Urgent fix

Branch from the tag that is in production, make the smallest change, test it in UAT, release, then merge it into `main`. The path is faster, but it does not skip UAT.

### CI secrets with three orgs

One secret per org (`SF_UAT_AUTH_URL`, `SF_PROD_AUTH_URL`), kept in two GitHub *environments*, with a required approval on production.

## 7. Good to know

- **A command answers for the wrong org:** run `sf org list`, then add `--target-org`.
- **"Nothing to deploy" or nothing retrieved:** add `--metadata` or `--source-dir`.
- **Run `sf` from `salesforce/`:** elsewhere it creates a `.sf` folder. Git ignores it.
- **API version:** `sourceApiVersion` in `sfdx-project.json` must not be higher than the version of the org. Sandboxes and production can have different versions during a Salesforce release.

## 8. Connect the hub

The hub signs in as its own user, with the OAuth 2.0 client credentials flow ([ADR-003](adr/ADR-003-crm-authentication.md)). Do this once per org, in Setup.

### The integration user

1. **Company Information:** check that a user license **Salesforce Integration** is free. A Developer Edition has only one.
2. **Users → New User:** license `Salesforce Integration`, profile `Minimum Access - API Only Integrations`. It never opens the interface, so it needs no password.
3. On the user, **Permission Set License Assignments:** `Salesforce API Integration`.
4. Then **Permission Set Assignments:** `Hub Integration`, and nothing else.

Keep the order of steps 3 and 4: `Hub Integration` has no license of its own, so Salesforce asks for the license first.

### The External Client App

1. **External Client App Manager → New External Client App**, distribution state `Local`.
2. **Enable OAuth**, with the scope `Manage user data via APIs (api)` only, and **Enable Client Credentials Flow**. The callback URL is required but not used: `https://login.salesforce.com/services/oauth2/success`.
3. **Policies → Edit:** permitted users `Admin approved users are pre-authorized`, permission set `Hub Integration`, **Enable Client Credentials Flow** again, and **Run As** the integration user.
4. **Settings → OAuth Settings → Consumer Key and Secret:** copy both into a password manager.

**The Consumer Secret is a password:** never in Git, a chat, a screenshot or on a command line.

### What the sales reps need

These settings belong to each org, so they are not in Git: a page layout of Lead also holds the fields of the other packages of the org.

1. **See the captures.** **Setup → Permission Sets → Lead Capture User → Manage Assignments:** add the sales reps, and yourself. Without it, the tab **Lead Captures** does not appear in the App Launcher, even for an administrator.
2. **See the scans of a person.** **Object Manager → Lead → Page Layouts → Lead Layout → Related Lists:** drag **Lead Captures** onto the page, choose its columns with the wrench, and save. Do the same on Contact.
3. **Give the new Leads to someone.** **Setup → Lead Assignment Rules:** the active rule chooses the owner. Without an active rule, the owner is the user of the hub.

### Give them to the hub

Run the command of [hub/README.md](../hub/README.md#connect-an-organisation-to-its-salesforce). It encrypts the secret and tests the connection.

| Message | Cause |
|---|---|
| `invalid_client_id` | Wrong Consumer Key, or an app of another org |
| `invalid_client` | The Consumer Key is known, the Consumer Secret is wrong. Compare the number of characters received with the length of the secret: a paste can fail without being seen |
| `invalid_grant (no client credentials user enabled)` | The flow or the Run As user is missing in **Policies** |
| `I/O error` | Wrong My Domain, or no network |

### Check the rights with Postman

The integration user cannot open the interface, so its rights are checked through the API: it writes a Lead Capture, and nothing else (TC-12-15, TC-36-07, TC-36-09).

**Keep the secret in the Local Vault.** Create `consumer-key` and `consumer-secret` there. The Local Vault is encrypted and stays on your computer. An environment or collection variable can be synced to the Postman cloud.

**Prepare a collection:**

- Variables: `domain`, the address of My Domain, and `captureId`, any new UUID.
- **Authorization** tab, type `OAuth 2.0`, grant type `Client Credentials`:

| Field | Value |
|---|---|
| Access Token URL | `{{domain}}/services/oauth2/token` |
| Client ID | `{{vault:consumer-key}}` |
| Client Secret | `{{vault:consumer-secret}}` |
| Client Authentication | `Send client credentials in body` |

**Send the requests in this order.** Each address starts with `{{domain}}/services/data/v68.0`.

| # | Request | Expected |
|---|---|---|
| 1 | **Get New Access Token**, in the Authorization tab | A token, then **Use Token** |
| 2 | `PATCH /sobjects/Lead_Capture__c/Client_Capture_Id__c/{{captureId}}` with the body below | 201, `"created": true` |
| 3 | The same request again | 200, `"created": false`, same `id` |
| 4 | `GET /query?q=SELECT Name, CreatedBy.Name FROM Lead_Capture__c WHERE Client_Capture_Id__c = '{{captureId}}'` | One record, created by `CaptureAnywhere Hub` |
| 5 | `DELETE /sobjects/Lead_Capture__c/<id of request 2>` | Refused: no right to delete |
| 6 | `GET /query?q=SELECT Id FROM Opportunity LIMIT 1` | Refused: the user does not see this object |

```json
{
  "Capture_Type__c": "LEAD",
  "Source_Format__c": "MANUAL",
  "First_Name__c": "Jane",
  "Last_Name__c": "Doe",
  "Email__c": "jane.doe@example.com",
  "Event_Name__c": "Rights test"
}
```

A new `captureId` gives a new record, even with the same contact: the id identifies a scan, not a person ([ADR-004](adr/ADR-004-idempotent-sync.md)).

**Afterwards**, delete the test record as an administrator, with the name given by request 4:

```
sf data delete record --sobject Lead_Capture__c --where "Name='LC-000001'" --target-org capture-anywhere
```

## Sources

- [Salesforce CLI Command Reference](https://developer.salesforce.com/docs/platform/salesforce-cli-reference/guide/cli_reference_project_deploy_validate.html)
- [Which orgs have source tracking](https://developer.salesforce.com/docs/platform/sfdx-dev/guide/sfdx-dev-source-tracking-which-orgs.html)
- [Sandbox types](https://www.salesforce.com/platform/sandboxes-environments/salesforce-sandbox-guide/)
- [Flow settings of the Metadata API](https://developer.salesforce.com/docs/atlas.en-us.api_meta.meta/api_meta/meta_flowsettings.htm)
- [Integration user and client credentials flow](https://developer.salesforce.com/blogs/2024/02/invoke-rest-apis-with-the-salesforce-integration-user-and-oauth-client-credentials)
- [Integration user: licenses and permission sets](https://admin.salesforce.com/blog/2023/best-practices-for-configuring-your-integration-user)
- [Secrets in the Postman Local Vault](https://learning.postman.com/docs/use/postman-vault/manage-vault-secrets)
- [Test and deploy changes (Trailhead)](https://trailhead.salesforce.com/content/learn/modules/org-development-model/test-and-deploy-changes)
