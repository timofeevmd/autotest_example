# Leads page — coverage extension (Waves 5–6, 2026-06-26)

Branch `feat/leads-page-coverage` off `origin/main` (which holds the 39-test Waves 1–4 suite;
`dev` does not). Extends the Allure **Leads page** section with 6 new UI-automatable tests that the
RTM flagged automatable but had not been built. No new shared-fixture changes; reuses the verified
`BaseLeadProfileUiTest` seeding recipe. Verified GREEN on pre-prod.

## Added (6 tests → existing suite `testng-leadsprofile.xml`)

| @AllureId | Story | Class | Scenario |
|---|---|---|---|
| 22316 | EXAMPLE-2078 | `AgentLeadCallTest` (+1) | Agent on a PERSONAL lead assigned to himself sees call controls (canCall via assignee branch, not in-queue) |
| 22318 | EXAMPLE-2078 | `ManagerLeadCallTest` (+1) | Manager on a lead assigned to ANOTHER agent → no call controls (canCall=false), profile still opens |
| 22279 | EXAMPLE-2046 | `AdminLeadProfileTest` (+1) | Admin opens leads from two different brands sequentially |
| 22083 | EXAMPLE-2044 | `AgentLeadsListTest` (new) | A lead name on `/leads` is a link that opens that lead's profile |
| 22084 | EXAMPLE-2044 | `AgentLeadsListTest` (new) | Other-brand leads are NOT shown in the Agent's `/leads` list |
| 22156 | EXAMPLE-2044 | `AgentLeadsListTest` (new) | A lead assigned to another user is NOT shown in the Agent's `/leads` list |

New PO: `pages/LeadsListPage` (the `/leads` MUI table). Covered count on the section: 39 → **45**.

## SUT facts verified live this session (code + pre-prod)
- **Leads list `/leads`** is fed by `GET /customers/leads-view` and is **ASSIGNED-SCOPED for an Agent**:
  a fresh agent's list holds exactly the leads assigned to that agent (verified: 1 row for 1 assigned
  lead; an other-brand lead and a lead assigned to the manager were both absent).
- The `leadName` cell carries the stable attribute **`data-column="leadName"`** and contains the
  lead-name link `<a href="/leads/{X}">`. **`X` (the list link id) is NOT the profile path id** returned
  by `GET /leads/{internalId}` — so list rows are matched by the EXTRACTED `leadName` cell text in code
  (the sanctioned table pattern), never by the href id.
- **Login `@BeforeClass` is intermittently slow** on pre-prod (the React login form's `//input[@name='email']`
  can take >15 s to render; `RetryAnalyzer` does NOT retry `@BeforeClass` config failures). Mitigation:
  kill stray Chrome processes between runs and raise `-Dtimeout=30000`–`45000`. Not a product defect
  (curl shows front/API healthy, admin `POST /auth` returns a token).
- Run locally: admin creds bridge `PRE_PROD_APP_ADMIN_*` → `-DadminEmail=… -DadminPassword=…`
  (Config reads `UI_AUTO_ADMIN_*`/`adminEmail`, empty locally).

## Deferred automatable gaps (recipe recorded; NOT shipped to avoid flaky/unverifiable tests)
- **22663** (Manager sees *Assign to me* on an unassigned lead) and **22347** (Manager reassigns a lead
  A→B): both need the MANAGER to be a member of a lead queue that the unassigned lead is routed into
  (`canAssign` requires `LeadInUserLeadQueue`). The shared fixture's LQ contains only the agent.
  Implementing them needs an additive base helper that creates a manager-membership LQ + an RE ruleset
  routing a lead into it — and RE is first-match-wins, so a second queue ruleset must not be shadowed by
  the agent-queue rule. 22347 also needs a 2nd agent. Out of this pass to keep the shared fixture LOCKED.
- **22263 / 22264 / 22268** (EXAMPLE-2037 field rendering: 255-char-name truncation+tooltip, no-name fallback
  identifier, partial-data render): need an additive `LeadFactory` method to import a lead with a custom /
  empty name (the BE accepts 255-char and single-space names — proven by the UNIVERSAL feeder) plus a
  `LeadProfilePage` field getter and app grounding of the fallback string + MUI tooltip-on-hover.
  Medium flake risk (tooltip portal). Recipe: `importNamed(apiKey, brand, lq, "GB", phone, first, last)`
  → open profile → assert `leadName()` text / tooltip.
- **22155 / 22158** ("remains on Leads list after Access denied"): NOT shipped — the FE keeps the URL at
  `/leads/{id}` and renders the access-denied screen **in place** (it does not bounce back to the list),
  so the TC's "remains on list" expectation contradicts actual behavior. The access-denied screen itself
  is already covered by 22154. Flag the TC wording.
- **22317** (Manager call controls on his own personal lead): already covered behaviorally by the existing
  **22315** test (same `seedLeadAssignedTo(managerExternalId,false)` seeding) — a literal duplicate, not added.
- **22260 / 22262** (open from search results / double-click opens once): need a Filters-form search PO;
  low value, deferred.

## Still manual / backend-suite (unchanged from Waves 1–4 handoff)
Telephony live-call + after-call mandatory modal + Recall (callState not injectable); trunk-precedence
combos + populated trunk selector (SIP-registration eligibility); 5xx fault injection; RE/LQ engine &
personal-import processing; messenger account-state badges + chat readonly affordance (external pkg).

## NO Allure launch (deferred, consistent with the Waves 1–4 decision). NOT pushed.
