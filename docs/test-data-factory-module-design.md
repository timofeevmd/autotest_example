# Design — Test-Data Factory Module + CI Data Generator

- **Date:** 2026-06-24
- **Branch:** `feat/test-data-factory-module`
- **Status:** DESIGN — for review. No implementation until approved.
- **Repo:** `gitlab.example.io:dialer/automation_test` (current: single Maven module `example:ui-auto`)

---

## 1. Goal

1. Extract the data-fabrica (factories + API clients + config + models) out of the
   autotest module into a **standalone, reusable Maven library module**. All autotests
   and their preconditions consume that library.
2. Build a **CI/CD data generator**: a parameterised GitLab pipeline job that pumps
   test data into any environment for developers and manual testers. The user opens
   *Run pipeline*, chooses the mode, fills in counts, runs — and **downloads nothing**;
   everything executes inside the GitLab runner.

The generator must specify, at run time:

| # | Input | Notes |
|---|---|---|
| 1 | brands | how many brands to create |
| 2 | users per brand | brand-scoped agents (own `external_id`) |
| 3 | country-specific SIP trunks + country (ISO alpha-2 per trunk) | e.g. `GB:2,DE:1` |
| 4 | global SIP trunks | `isGlobal=true` |
| 5 | statuses | global |
| 6 | lead queues | trunk→LQ distribution: **even** or **remainder** |
| 7 | customers | distribution across the brand's agents: **even** or **remainder** |
| 8 | leads | distribution across the brand's agents: **even** or **remainder** |

---

## 2. Current state (verified)

- Single module `example:ui-auto` (Java 17, Selenide 7.5.1, RestAssured 5.5.0,
  TestNG 7.10.2, Allure 2.29.0, DataFaker 2.4.2, Lombok, Jackson, AssertJ).
- The **library/UI boundary does not follow `src/main` vs `src/test`** — it runs
  *inside* `src/main`:
  - `src/main/java/io/example/qa/` → `api/`, `factory/`, `factory/model/`, `config/`,
    `data/` (`Role`, `UiText`), `util/` (`Fake`) **and also** `core/`, `pages/`,
    `modalwindow/` (Selenide page objects).
  - `src/test/java/io/example/qa/` → `ui/*` (test classes), `assertions/`,
    `listeners/`, `data/`, plus the base classes (`BaseFeatureUiTest`,
    `BaseUiTest`, `Base{Feature}UiTest`, `ReproducibleTest`).
- **Verified clean cut:** `factory/`, `api/`, `config/` contain **no** Selenide or
  page-object imports. So the library can be carved out without untangling spaghetti —
  this is a boundary formalisation, not a rewrite.
- 9 factories exist: `User, Brand, SipTrunk, Status, LeadQueue, RuleEngine, Webhook,
  BrandUser, IntegrationSettings`. **No `Customer`/`Lead` factory or client exists** —
  that is a real gap to fill for inputs #7 and #8.
- SIP-trunk country is a **numeric id array** (`"countries":[226]`), resolved from the
  ISO code via `GET /countries` (`code` field = ISO alpha-2). Already encapsulated:
  `SipTrunkFactory.countryId("GB")` / `CountriesApiClient.findIdByCode`.
- `isGlobal=true ⇒ countries=[]`; `isGlobal=false ⇒ countries=[≥1]` (backend-validated).
  A trunk requires ≥1 `phoneNumber`.

---

## 3. Target module architecture

Convert to a **Maven reactor (parent POM) with three children**:

```
automation-test (parent pom, packaging=pom)
├── data-fabrica          ← library: pure API/data provisioning. NO Selenide.
│     api/{client,dto}, factory/, factory/model/, config/, data/Role, util/Fake
│     + NEW: CustomerFactory, LeadFactory, CustomersApiClient, ImportApiClient,
│            model/TestCustomer, model/TestLead
│
├── test-data-generator   ← CLI app. Depends on data-fabrica.
│     GenerationPlan, DistributionStrategy, GenerationOrchestrator,
│     GenerationManifest, Main (picocli). Shaded fat-jar.
│
└── autotests             ← Selenide/TestNG suite. Depends on data-fabrica.
      core/, pages/, modalwindow/, data/UiText,
      ui/* tests, assertions/, listeners/, base classes, testng*.xml
```

**Dependency rule (one-directional):** `autotests → data-fabrica` and
`test-data-generator → data-fabrica`. Nothing depends on `autotests`; `data-fabrica`
depends on neither. A Selenide import inside `data-fabrica` is a design violation.

### Package migration table

| Current package (`src/main`) | Destination module | Reason |
|---|---|---|
| `api/client`, `api/dto/**` | data-fabrica | RestAssured clients — pure API |
| `factory/**`, `factory/model/**` | data-fabrica | provisioning — pure API |
| `config/Config` | data-fabrica | env/secret resolution, no Selenide (see §3.1) |
| `data/Role` | data-fabrica | enum used by factories |
| `util/Fake` | data-fabrica | DataFaker wrapper used by factories |
| `core/`, `pages/`, `modalwindow/` | autotests | Selenide page objects |
| `data/UiText` | autotests | FE copy fragments for UI oracles |
| `src/test/**` (ui, assertions, listeners, base classes) | autotests | the test suite |

### 3.1 Config

`Config` resolves `-D` → `$ENV` → `config.properties` → demo default and has **no
Selenide dependency** — it merely exposes UI getters (`browser/headless/browserSize`).
Decision: **keep `Config` whole in `data-fabrica`** (minimal churn; the UI getters are
trivial property reads). Optional future cleanup: split `CoreConfig` (env/api/secrets,
lib) from `UiConfig` (browser/headless, autotests). Not done now — YAGNI.

### 3.2 What does *not* change

- All factory internals (token caching, `AtomicLong` unique names, `provisioned()`
  tracking, best-effort `cleanup()`, `@Step` annotations, API-oracle `fetch*`).
- Every base class, listener, locator and page object in autotests.
- testng XML suites — only the `<class>` package paths are unaffected (same FQNs).

This keeps the diff almost entirely *moves* (git-tracked renames) + new pom files +
the new Customer/Lead factories + the generator module. The locked ui-auto baseline
(`feedback_ui_auto_baseline_locked`) is preserved verbatim.

---

## 4. `data-fabrica` library

### 4.1 Reuse, don't duplicate

The generator and the autotests call **the same factory methods**. There is no second
implementation of "create a brand" anywhere — the single source of truth is the factory.
This is the core "minimum-govnokod" guarantee.

### 4.2 New: Customer & Lead provisioning (closes the #7/#8 gap)

Product facts (verified in `api`):

- **Customer** (`is_lead=false`): `POST /customers` — `CustomerCreateRequest`
  (`firstName`, `lastName`, `agentId *int64`, `brandId *uint`, `country`, `statusId?`,
  `email` mandatory).
- **Lead** (`is_lead=true`): `POST /integration/import-leads` (brand-scoped via API key)
  — `ImportLeadRequest` (`client_id`, `first_name`, `last_name`, `phone_number`,
  `agent_id`, `country`, …). A lead is a customer row with `is_lead=true`; there is no
  separate leads table.
- ⚠️ **FK quirk:** `customers.agent_id` and the import `agent_id` reference the agent's
  **`external_id`**, *not* `users.id`. This is exactly why per-brand users are created
  via the integration import (§5) — those users carry an `external_id`.

New library classes:

| Class | Responsibility |
|---|---|
| `api/client/CustomersApiClient` | `POST /customers`, `GET /customers` (oracle), `DELETE` |
| `api/client/ImportApiClient` | `POST /integration/import-leads` (uses brand API key) |
| `factory/CustomerFactory` | `createForAgent(brandId, agentExternalId, …)` → `TestCustomer`; `fetch*`; `provisioned()`; `cleanup()` |
| `factory/LeadFactory` | `importForAgent(brandId, agentExternalId, …)` → `TestLead`; `fetch*` |
| `factory/model/TestCustomer`, `TestLead` | `@Value` models (id, brandId, agentExternalId, name, email/phone, isLead) |

These follow the existing factory contract exactly (token cache, unique names,
`provisioned()`, `@Step`), so autotests/preconditions can use them too.

---

## 5. `test-data-generator` (CLI)

Small, pure, unit-testable core orchestrating the library. **Four classes:**

### 5.1 `GenerationPlan` (immutable input)
Parsed and validated from CLI args (picocli). Holds: `env`, `brands`,
`usersPerBrand`, `countryTrunks` (`Map<isoCode,count>`), `globalTrunks`, `statuses`,
`leadQueues`, `customers`, `leads`, and three `DistributionStrategy` fields
(LQ-trunks, customers, leads), plus optional `runLabel` and `dryRun`. Validates ranges
(non-negative, country codes resolvable, trunks→LQ feasible) and **fails fast** before
touching the API.

### 5.2 `DistributionStrategy` (pure, no I/O)
`int[] split(int total, int buckets)` — fully unit-tested in isolation.

- `EVEN` — round-robin balanced; the `total % buckets` remainder is spread one-each to
  the first buckets. Counts differ by at most 1. `split(10,3) = [4,3,3]`.
- `REMAINDER` ("по остаточному принципу") — each bucket gets `floor(total/buckets)`;
  the whole leftover `total % buckets` is appended to the **last** bucket.
  `split(10,3) = [3,3,4]`.

> ⚠️ **Confirm during review:** the precise meaning of "по остаточному принципу".
> The definition above is my reading. If you mean something stronger (e.g. fill each
> bucket to a fixed quota and dump *all* surplus on one), say so and I'll adjust the
> single `split()` method — nothing else changes.

### 5.3 `GenerationOrchestrator` (sequences the factories)
Executes in FK-safe dependency order; appends every created entity to the manifest.
**Never calls `cleanup()`** — generated data is meant to persist.

Per-brand loop (see §7 for the per-brand interpretation):
1. `BrandFactory.create()` → brand.
2. `BrandUserFactory`: enable integration, import `usersPerBrand` agents → each has an
   `external_id`; set a known password → recorded in the manifest so testers can log in.
3. `SipTrunkFactory`: `countryTrunks` (country-specific, `isGlobal=false`) +
   `globalTrunks` (`isGlobal=true`), under the brand.
4. `LeadQueueFactory`: `leadQueues` queues; distribute the brand's trunks across them
   per the LQ strategy; assign the brand's agents to each queue.
5. `CustomerFactory`: `customers` customers, distributed across the brand's agents
   (customer strategy) by `external_id`.
6. `LeadFactory`: `leads` leads, distributed across the brand's agents (lead strategy).

`statuses` are **global** (not brand-scoped) → created once via `StatusFactory`.

### 5.4 `GenerationManifest` (output)
Accumulates every created entity. Serialised to **(a)** pretty text in the job log and
**(b)** a JSON file published as a GitLab artifact. Contents per brand: brand id/name,
each agent's login + password + `external_id`, trunk ids (+ country), LQ ids and their
trunk/agent assignment, customer/lead counts per agent. This is the deliverable the
developer/manual-tester actually reads.

### 5.5 Packaging & run
`maven-shade-plugin` builds a self-contained jar in the generator module. The **GitLab
job** runs `java -jar test-data-generator.jar --env=… --brands=… …` on the runner.
The user never downloads it — they only fill the pipeline form. (picocli parses args
and renders `--help`.)

---

## 6. SIP-trunk country & phone strategy

- Country code → id: reuse `CountriesApiClient.findIdByCode("GB")`. Input #3 format:
  `GEN_COUNTRY_TRUNKS="GB:2,DE:1,US:3"` (counts per ISO alpha-2). Unresolvable codes
  fail validation in `GenerationPlan`.
- **Phone-per-country (honest limitation):** a trunk needs ≥1 phone. The factory has
  real test ranges only for GB (`gbPhone`, Ofcom) and DE (`dePhone`, Telekom). For other
  countries the generator will synthesise an E.164-shaped number from the dial code —
  **valid in shape, not a routable/registerable number.** Fine for data-seeding and UI
  population; **not** for placing live calls. Documented; extend the per-country map as
  real test ranges become available.

---

## 7. Per-brand vs total — interpretation (confirm)

Only input #2 explicitly says "per brand". For a useful generator I interpret all
**brand-scoped** counts (users, country-trunks, global-trunks, lead-queues, customers,
leads) as **per brand** → "N identically populated brands". **Statuses are global**
(created once). Global trunks are still created under each brand with `isGlobal=true`
(the API has no brand-less trunk endpoint).

> ⚠️ **Confirm during review:** per-brand (my default) vs totals split across brands.
> This only changes loop bounds in the orchestrator.

---

## 8. CI/CD — two-mode pipeline

The user's mental model ("open pipeline → choose what I want") maps to a single
`PIPELINE_MODE` variable gating job sets via `workflow:`/`rules:`.

```yaml
PIPELINE_MODE:
  value: "autotests"
  options: ["autotests", "test_data_generator"]
```

- `autotests` → the existing jobs run unchanged (their rules gain
  `&& $PIPELINE_MODE != "test_data_generator"`).
- `test_data_generator` → only one job runs: **`generate:test-data`** (manual/web),
  which builds the shaded jar (or pulls a cached build artifact) and runs it.

### Generator job — pipeline form variables

| Variable | Maps to | Example |
|---|---|---|
| `ENV` | target env (reuse existing) | `pre-prod` |
| `GEN_BRANDS` | #1 | `3` |
| `GEN_USERS_PER_BRAND` | #2 | `5` |
| `GEN_COUNTRY_TRUNKS` | #3 | `GB:2,DE:1` |
| `GEN_GLOBAL_TRUNKS` | #4 | `1` |
| `GEN_STATUSES` | #5 | `6` |
| `GEN_LEAD_QUEUES` | #6 | `2` |
| `GEN_LQ_TRUNK_DISTRIBUTION` | #6 | `even` \| `remainder` |
| `GEN_CUSTOMERS` | #7 | `40` |
| `GEN_CUSTOMER_DISTRIBUTION` | #7 | `even` \| `remainder` |
| `GEN_LEADS` | #8 | `80` |
| `GEN_LEAD_DISTRIBUTION` | #8 | `even` \| `remainder` |
| `RUN_LABEL` | optional name prefix for created entities | `demo24` |
| `DRY_RUN` | validate plan + print intended counts, create nothing | `false` |

- Admin credentials come from the existing CI secrets (`UI_AUTO_ADMIN_*`), per env.
- **No cleanup job.** Generated data is persistent by design. A future, separate,
  explicitly-scoped cleanup job (by `RUN_LABEL` / id list, never by name pattern alone —
  see `feedback_db_cleanup_narrow_regex`) is out of scope here.
- The manifest JSON is published as a job artifact; the pretty manifest is echoed to the
  job log.

---

## 9. How tests & preconditions consume the module (requirement #1)

The `autotests` module declares `<dependency>data-fabrica</dependency>`. Every
`@BeforeClass seed()` already calls factory methods; after the move they resolve from the
dependency with **zero code change** (same FQNs, same signatures). The base classes'
`sessionFactory = new UserFactory()` etc. keep working. Net: requirement #1 is satisfied
structurally — there is exactly one factory implementation, shared by both consumers.

---

## 10. Non-goals / out of scope

- Messenger/chat seeding, Rule-Engine rulesets in the generator (not in the 8 inputs).
- A cleanup/teardown pipeline (separate, explicitly-scoped task).
- Changing any locked autotest baseline behaviour, locators, or page objects.
- Real per-country registerable phone numbers (see §6).

## 11. Risks & open points

1. **Distribution semantics** (§5.2) — confirm "remainder".
2. **Per-brand vs total** (§7) — confirm.
3. **Brand-agent login** — confirm imported integration agents are loginnable after a
   known-password set (memory: import users need `POST /users/{id}/change-password`,
   camelCase `newPassword`); the generator must set + record it.
4. **Reactor build time in CI** — building 3 modules per generator run is slower than
   today's single module; mitigate with `.m2` cache (already configured) and `-pl
   test-data-generator -am` to build only the needed reactor path.
5. **Git rename hygiene** — the extraction is mostly file moves; do it as `git mv` so
   history is preserved and the review diff stays readable.

## 12. Implementation outline (after approval — not done yet)

1. Introduce parent pom + three child modules; `git mv` packages per §3 table.
2. Wire dependencies; `mvn -o test-compile` green; run one existing suite to prove the
   autotests still pass through the dependency.
3. Add `CustomersApiClient`, `ImportApiClient`, `CustomerFactory`, `LeadFactory`,
   models — with focused API checks against a live env.
4. Build the generator core (`GenerationPlan`, `DistributionStrategy` + unit tests,
   `GenerationOrchestrator`, `GenerationManifest`, picocli `Main`); shade jar.
5. Add `PIPELINE_MODE` + `generate:test-data` to `.gitlab-ci.yml`; `DRY_RUN` first, then
   a small real run on a non-prod env; verify the manifest.
6. Self-review (code-test-review). **Do not push to `origin/dev` without explicit
   instruction.**
