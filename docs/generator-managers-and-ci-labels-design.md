# Generator: managers + agent↔manager linking, combined customer/lead distribution, CI variable labels & always-on Slack

**Goal:** Extend the `test-data-generator` so it can create **managers** (not only agents),
link agents to managers with an even/conditionally-even distribution, distribute customers and
leads across the combined agent+manager pool, and make the GitLab "Run pipeline" form
self-documenting (module tags + rich descriptions) with Slack alerting that always fires.

**Branch:** `feat/generator-managers-ci-labels` (off `origin/dev` @ ba21d34). No push without explicit instruction.

## Backend facts (verified against repo/api)

- Roles: `Superuser | Admin | Manager | Agent` (`internal/domain/role.go`). Default `Agent`.
- A **manager** is created by the SAME import the agents use: `POST /integration/import-users`
  with `is_manager: true` (`internal/.../integration/service.go:836-839`). `create_internal_user:true`
  also yields a Dialer user + login + `external_id` (so the manager is loginable and assignable).
- **Agent↔Manager link** lives in the `manager_relations` table. Two ways:
  - at import: `manager_source_id` (single) / `manager_source_ids` (array) on `ImportUserRequest`;
  - post-creation: `POST /integration/bind-to-manager`.
  We use the **import-time `manager_source_id`** (one manager per agent → no extra endpoint).
- Customers (`POST /customers`, `agent_id`) and leads (`POST /integration/import-leads`,
  `assigned_agent_id`) are assigned by **external_id**, which both agents AND managers have. The
  backend does NOT role-check the assignee — so assigning customers/leads to a manager is
  **technically allowed** (we use this for req 6). ⚠ Per the CRM permission model a manager is a
  supervisor, not a direct owner; this is test data, not production-realistic ownership.

## Decisions (confirmed with the user)

1. **Slack always** — per-mode message, never silently off: autotests/MR/push → `notify:slack`
   run-summary always; generator → `post_report.sh` entity report always. The `SLACK_NOTIFY` and
   `GEN_POST_REPORT` toggles are removed (both scripts already no-op when no destination is set).
2. **Customers/Leads** — single combined pool `agents + managers`, ONE distribution each
   (reuses `GEN_CUSTOMER_DISTRIBUTION` / `GEN_LEAD_DISTRIBUTION`). Order = agents first, then
   managers, so the EVEN remainder lands on agents (the intended owners).
3. **Lead Queues** — every LQ gets BOTH agents and managers (all mapped brand users' Dialer ids).

## Global constraints (unchanged repo rules)

- Artifacts (code, CI, docs, Slack) in English.
- data-fabrica stays a pure RestAssured library (no Selenide).
- Existing `BrandUserFactory.importMapped(brandId)` / `importUnmapped(brandId)` signatures and
  behaviour must NOT change (Brand Users autotests depend on them).
- Variable NAMES are not renamed; new variables are additive.
- Generator NEVER calls any factory `cleanup()`.

## File-by-file changes

### data-fabrica
- `api/dto/request/ImportUserRequest.java` — add `manager_source_id` (Long) and
  `manager_source_ids` (List<Long>); `@JsonInclude(NON_NULL)` already drops them when unset.
- `factory/model/TestBrandUser.java` — add `String role` (Role.apiValue()) and
  `Long managerSourceId` (the manager this user reports to, null if none).
- `factory/BrandUserFactory.java` — refactor private `importExternal` to take `(brandId, mapped,
  Role role, Long managerSourceId)`; keep `importMapped`/`importUnmapped` delegating as today
  (Agent, no manager). Add `importManager(brandId)` (Manager, mapped) and
  `importAgentUnderManager(brandId, managerSourceId)` (Agent, linked).

### test-data-generator
- `GenerationPlan.java` — add `int managersPerBrand`, `DistributionStrategy agentDistribution`;
  `validate()` adds `nonNeg("managersPerBrand")` and changes the customers/leads guard to
  `usersPerBrand + managersPerBrand < 1` (customers/leads now need ≥1 agent OR manager).
- `Main.java` — add `--managers-per-brand` (default 0) and `--agent-distribution` (default even).
- `GenerationManifest.java`:
  - `AssignableEntry` interface (`getExternalId`, `roleLabel`, `setCustomerCount`, `setLeadCount`).
  - `AgentEntry implements AssignableEntry` + `Long managerExternalId`.
  - new `ManagerEntry implements AssignableEntry` (dialerUserId/externalId/login/password +
    `agentCount`/`customerCount`/`leadCount`).
  - `BrandEntry.managers` list.
  - `CustomerRec`/`LeadRec` gain `assigneeRole`.
  - Totals line adds `managers`; per-brand adds a **Managers** table; Agents table adds a
    `manager (ext-id)` column; Customers/Leads tables show `assignee (ext-id)` + `role`; the LQ
    members column header becomes `users` (agents + managers).
- `GenerationOrchestrator.java`:
  - import managers first (mapped, password set), record `ManagerEntry`.
  - distribute agents across managers via `agentDistribution.split(usersPerBrand, managers)`;
    import each agent with its `managerSourceId`; set each manager's `agentCount`.
  - LQ user list = mapped managers + mapped agents (Dialer ids); members emails likewise.
  - customers/leads pool = agents then managers; one `customerDistribution`/`leadDistribution`
    split each; record per-assignee counts + per-item recs (with assignee role).

### CI (`.gitlab-ci.yml`)
- Every visible variable gets a `[GENERATOR] | [AUTOTEST] | [COMMON] | [CONTROL]` tag + a rich,
  uniform description (`… Accepts: <type/range>. Example: …`; enums use `options:` + listed values).
- Add `GEN_MANAGERS_PER_BRAND` and `GEN_AGENT_DISTRIBUTION`; pass them to the jar.
- Slack always-on: drop the `SLACK_NOTIFY` gate from `notify:slack` rules and the
  `GEN_POST_REPORT` gate from the generator post step; remove both now-obsolete variables.

## Tests
- `GenerationPlanTest` — add `agentDistribution` to the valid builder; add managers-nonneg-rejected
  and customers-with-managers-but-no-agents-allowed cases. Keep existing cases green.
- `GenerationManifestTest` — update to the new columns; assert the Managers table, the agent
  `manager (ext-id)` column, and the `assignee … role` customer/lead columns render.
- `DistributionStrategyTest` — unchanged (the agent↔manager and combined-pool splits reuse it).

## Out of scope
- No autotests for the manager flow (this is generator/CI tooling, not a DIA story).
- No Allure launch.
- No `bind-to-manager` endpoint client (import-time linking suffices).
