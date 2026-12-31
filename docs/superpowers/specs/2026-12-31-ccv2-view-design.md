# CCv2 Subscriptions View — Design

Date: 2026-12-31
Status: Draft (awaiting approval)

## Intent

Developers should be able to work with SAP Commerce Cloud (CCv2) without leaving
Eclipse: see builds, environments and deployments of their subscriptions, trigger a
build and start a deployment directly from the IDE.

API reference: SAP Commerce Cloud management API —
https://help.sap.com/docs/SAP_COMMERCE_CLOUD_PUBLIC_CLOUD/452dcbb0e00f47e88a69cdaeb87a925d/66abfe678b55457fab235ce8039dda71.html
Reference implementation: the SAP Commerce IntelliJ plugin
(`sap-commerce-intellij-idea-plugin/modules/ccv2`) already implements the same feature
against the same API, including the OpenAPI specs
(`modules/ccv2/core/resources/specs/commerce-cloud-management-api-v1.yaml` and `-v2.yaml`).
That plugin is LGPL-3 and this one is Apache-2.0: use it as a reference for API behaviour
only, and do not copy code from it.

## Goals

- Register multiple CCv2 subscriptions in the IDE.
- Authenticate per subscription with OAuth 2.0 client credentials (client ID + secret).
- Show builds and environments (with current deployment, deployment history, endpoints).
- Trigger a build; follow its progress; deploy a finished build.
- Start a deployment with explicit, safe choices.

## Non-goals (first version)

- Customer properties / environment variables (view or edit).
- Backups and restores.
- Service/pod health and metrics.
- Downloading build/deployment logs into the IDE (beyond showing build log text, if the
  API returns it inline — builder may defer).
- Generating a client from OpenAPI.

## Anti-goals

- Accidental production deployment or production database initialization.
- Secrets stored in plain preferences or logged.
- UI freezes: no network calls on the display thread.

## Constraints

- Java 21, Tycho/OSGi, Eclipse 2026-09; follow `AGENTS.md` (explicit types, no `var`/records,
  NLS bundles, `com.hybris.hyeclipse.commons.Log`, Jobs for long work, Javadoc on public API).
- Dependencies declared via `Require-Bundle` / `Import-Package`; Gson from Eclipse Orbit
  must be available in the target platform.

## Approaches considered

- **A. New bundle `com.hybris.hyeclipse.ccv2`, JDK `java.net.http.HttpClient` + Gson** —
  self-contained, no new HTTP dependency, small hand-written client. **Chosen.**
- B. Extend `com.hybris.hyeclipse.hac`, reuse Apache HttpClient 4 — couples unrelated
  features; HttpClient 4 is EOL; HAC's trust-all SSL client is unacceptable for a cloud API.
- C. Generated OpenAPI client — heavy deps (Jackson/OkHttp) painful in OSGi; overkill.

## Design

### Bundle layout

New bundle `com.hybris.hyeclipse.ccv2`, added to root `pom.xml` modules and
`com.hybris.hyeclipse.feature/feature.xml`. Tests in `com.hybris.hyeclipse.tests`.

### Subscription configuration (preference page)

Preference page "SAP Commerce Cloud (CCv2)" with a table of subscriptions and
Add / Edit / Remove. Fields per subscription:

| Field | Storage | Notes |
|---|---|---|
| Display name | preferences | required |
| Subscription ID | preferences | required |
| Client ID | **Eclipse Secure Storage** | required |
| Client secret | **Eclipse Secure Storage** | required, masked input |
| Token endpoint URL | preferences | default `https://ycloud.accounts.ondemand.com/oauth2/token`, editable |
| Resource | preferences | default `urn:sap:identity:application:provider:name:cp-dependency`, editable |
| API base URL | preferences | default `https://portalapi.commerce.ondemand.com`, editable |
| Linked Git repository | preferences | optional, chosen from workspace projects' repos |
| Allow production deployments | preferences | checkbox, **default off** |
| Allow DB initialize on production | preferences | checkbox, default off, enabled only when previous is on |

"Test connection" button: fetches a token and performs one cheap read call.

Secure storage helper in `com.hybris.hyeclipse.commons` (small class wrapping
`SecurePreferencesFactory`), keyed by subscription internal ID. Removing a subscription
removes its secret.

### Authentication

OAuth 2.0 client-credentials grant: `POST <tokenEndpoint>` with
`Content-Type: application/x-www-form-urlencoded` and body
`client_id`, `client_secret`, `grant_type=client_credentials`, `resource=<resource>`.
The response field `access_token` is sent as `Authorization: Bearer <token>` on API calls.
Access token cached in memory per subscription; refreshed when expired (or on 401, once).
Never persisted, never logged.

### API client

Hand-written `CCv2Client` on `java.net.http.HttpClient` + Gson, covering only these
calls (paths relative to `<apiBaseUrl>/v2/subscriptions/{subscriptionCode}`):

| Purpose | Call |
|---|---|
| List / create builds | `GET` / `POST /builds` |
| Build details | `GET /builds/{buildCode}` |
| Build progress | `GET /builds/{buildCode}/progress` |
| Build logs | `GET /builds/{buildCode}/logs` |
| List / create deployments | `GET` / `POST /deployments` |
| Deployment progress | `GET /deployments/{deploymentCode}/progress` |
| Allowed modes per environment | `GET /deploymentmodes` |
| List environments | `GET /environments` |
| Environment endpoints | `GET /environments/{environmentCode}/endpoints` |

The exact request and response fields come from the v2 OpenAPI spec.
Deployment enum values: `strategy` is `ROLLING_UPDATE` or `RECREATE`, and
`databaseUpdateMode` is `NONE`, `UPDATE` or `INITIALIZE`.
Environment `type` is `DEV`, `STG` or `PROD`.
Errors mapped to a single exception type with HTTP status + API message (English).

### View

View "CCv2 Subscriptions" (new category). Tree:

```
CCv2 Subscriptions                     [↻] [+ Build] [⚙]
▾ ACME Prod (abc123)
  ▾ Builds
     ✔ develop-20261230-1412   SUCCESS   12m   [Deploy]
     ⟳ feature-x-20261231-0910 BUILDING  4m
     ✖ release-20261229-1700   FAIL           [Log]
  ▾ Environments
     ▾ d1 (DEV)       deployed: develop-20261230-1412
        Deployments: history…
        Endpoints:   backoffice, api, storefront → open in browser
     ▸ s1 (STAGING)
     ▸ p1 (PROD) 🔒
```

- Lazy loading per node in Jobs; manual refresh action.
- Details of selected node (status, timestamps, triggered by, build log) via Properties view.
- Context menu: Build → Deploy…, View log; Environment → Deploy…; Endpoint → Open in browser.
- Toolbar: Refresh, New Build…, Open preferences.

### Trigger build

Dialog: subscription, branch, build name.
- Branch pre-filled from the subscription's linked Git repository's current branch (via
  EGit/JGit if installed; optional dependency); blank otherwise; always editable.
- Name defaults to `<branch>-<yyyyMMdd-HHmm>`; editable.
- After triggering: build appears in the tree, polled ~every 30 s while in progress.
  On finish, a notification with a "Deploy…" action.

### Start deployment

Dialog: environment, build (pre-selected if launched from a build), deployment mode
(rolling / recreate), database update mode (none / update / initialize).
- No pre-selected modes for production.
- The mode choices offered come from `GET /deploymentmodes` for the chosen environment.
- An environment is treated as production when its `type` is `PROD`. Any type the
  plugin doesn't recognize is also treated as production, to be safe.
- Production environments are not selectable unless "Allow production deployments" is on.
- "Initialize" on production is unavailable unless "Allow DB initialize on production" is on.
- Production deployment, or "initialize" on any environment, requires typing the
  environment code to confirm.

## Calls made during design (check these)

- "Allow production deployments" and "Allow DB initialize on production" are set per
  subscription, not once for the whole IDE.
- Client ID is kept in Secure Storage together with the secret.
- An environment type the plugin doesn't recognize counts as production.
- Defaults for the token endpoint, resource and API base URL are taken from the IntelliJ
  plugin. The Resource field was added because the token request needs it.

## Left to the builder

- Internal class structure, label providers, icons.
- Exact polling mechanism and notification style (e.g. `AbstractNotificationPopup` vs. status line).
