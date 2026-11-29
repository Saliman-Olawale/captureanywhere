# CaptureAnywhere

Capture de leads hors ligne et multi-CRM pour les événements EventSpark (Hack the Future 2026, défi 3 Capture).
Équipe : Esther Muthiora (Business Analyst & PM), Olawalé Saliman (Lead Developer).

## Structure du monorepo

| Dossier | Contenu | Story |
|---|---|---|
| `hub/` | Capture Hub : Java 25, Spring Boot 4, Maven, architecture hexagonale | CA-14 |
| `app/` | Application de capture : PWA Angular, file hors ligne IndexedDB | CA-15 |
| `salesforce/` | Projet Salesforce DX : objets, Flows, Apex, rapports | CA-12 |
| `docs/` | Architecture, ADR (`docs/adr/`), contrat de données | CA-16, CA-61 |

## Conventions

- **Branches :** `CA-<numéro>-<description>`, par exemple `CA-11-ci`. La clé Jira dans le nom relie la branche à la story.
- **Pull Requests :** titre au format [Conventional Commits](https://www.conventionalcommits.org/) avec la clé Jira, par exemple `feat(hub): upsert des captures par lots (CA-37)`.
- **Fusion :** « Squash and merge » uniquement. Le titre de la PR devient le commit sur `main`.
- **Protection de `main` :** pas de push direct ; checks `ci-status` et `pr-title` obligatoires.

## Intégration continue

Le workflow `.github/workflows/ci.yml` lance un job par dossier modifié :
- `hub` : `./mvnw verify` (compilation et tests) ;
- `app` : `ng test` puis `ng build` ;
- `salesforce` : `sf project deploy validate` (validation check-only, rien n'est déployé).

Le job `ci-status` résume le résultat. C'est le check à rendre obligatoire.

Secret requis : `SF_CI_AUTH_URL` (URL d'authentification SFDX de l'org de CI).
