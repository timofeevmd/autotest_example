# Notifications — Coverage & Traceability (EXAMPLE-1399 / EXAMPLE-1461)

Allure feature **Notifications** (id 2683): EXAMPLE-1399 *System notification management* (group 14491),
EXAMPLE-1461 *Notification management* (group 14490), E2E (group 14492). **48 manual TCs** authored by QA;
this suite automates the deterministic, bell-side slice and documents — with verified reasons — why the
rest stay manual.

**Automated: 8 TCs** — `SystemNotificationsTest` (EXAMPLE-1399): 24259, 24352, 24353, 24354 ·
`NotificationCenterTest` (EXAMPLE-1461): 24230, 24232, 24236, 24258. All `@AllureId`-linked, each TC linked
to its story, serial 8/8 + 6-thread 8/8 ×2 green on STAGE (`retryCount=0`).

## How notifications are triggered (ground truth from api)

A notification has **no create endpoint** — it is emitted by a backend event (`notif.Emit`) and is scoped
to a **single recipient** (the JWT user, a brand audience, or the assigned agent). Delivery to the UI is
**hybrid**: the bell list + unread count poll every **15 s** (`refetchInterval`), while toasts are pushed
over **WebSocket**. Notifications are gated by **no feature flag** → every environment.

| Source | Category | Trigger (route / event) | Sync? | Recipient | API-triggerable by a logged-in Admin? | Autotest |
|---|---|---|---|---|---|---|
| `csv_import_done` (leads) | system | `POST /import/import-leads` (multipart) | sync | importer | **Yes** — no brand needed | 24352 |
| `csv_import_done` (users) | system | `POST /brands/{id}/import-users` | sync | importer | **Yes** — brand + `UsersIntegrationEnabled` | 24353 |
| `csv_import_done` (clients) | system | `POST /brands/{id}/import-clients` | sync | importer | **Yes** — brand + `ClientsIntegrationEnabled` | 24354 |
| `leads_recalculate_done` | system | `POST /customers/recalculate` | **async** | initiator | Emits (verified), but **not isolatable** — see note | — (manual 24355) |
| `agent_status_change` | system | RabbitMQ from the messenger gateway | async | brand Admins/Superusers | **No** — needs a real agent connection event | manual |
| `wa_message` / `tg_message` | messenger | RabbitMQ inbound WA/TG message | async | assigned agent | **No** — needs a real inbound message | manual |
| `scheduled_comm_result` | system | *no emit call site in api* | — | — | **N/A — not implemented** | manual/blocked |

**Recalculate note (24355):** the emit was VERIFIED live (`leads_recalculate_done`, total≈396). But
recalculation is async and processes **every lead in the caller's scope**; the `brandId` query filter does
**not** isolate it for an Admin (a `?brandId=<mine>` recalc still processed all ~396 stage leads), and the
recalc-*selected* path needs a seeded lead's internal id that is not cleanly resolvable on the shared
stand (`GET /customers?brandId=<mine>` returns empty; there is no `/leads` list). A clean isolated autotest
would reprocess/mutate all shared demo leads on every run, so it is deferred — not because the trigger
can't fire, but because it can't fire **in isolation** here.

## Determinism constraints that shape the suite

- **15 s poll** → tests seed via API then **reload the page** (a fresh mount refetches immediately) instead
  of waiting on the interval.
- **5 s auto-mark-read** (`useAutoMarkRead`, opening the popover marks visible rows read after 5 s) → the
  unread **badge** is asserted on the Navbar *before* opening the popover; row presence is asserted after
  (rows persist through mark-read; only dismiss/clear remove them).
- **per-user scope** → each test class owns a unique session user = its own bell ⇒ parallel-safe.
- Leads CSV import rejects the **Ofcom test range** (`+44 7700 900xxx`); a real `+4474…` succeeds (this is
  why the leads test uses a guaranteed-emit junk row, while users/clients CSVs carry **no phone** at all).

## Requirements traceability

### EXAMPLE-1399 — System notification management

| FR / AC | TC | Status | Covered by |
|---|---|---|---|
| FR-1 System tab access · AC_1 | 24259 | ✅ automated | `systemTabIsAccessibleFromBell` |
| FR-2 visible in System + All | 24232 (EXAMPLE-1461) | ✅ automated | `systemTabDisplaysOnlySystemNotifications` |
| System event → bell (leads) | 24352 | ✅ automated | `leadsCsvImportDeliversSystemNotificationToInitiator` |
| System event → bell (users) | 24353 | ✅ automated | `usersCsvImportDeliversSystemNotificationToInitiator` |
| System event → bell (clients) | 24354 | ✅ automated | `customersCsvImportDeliversSystemNotificationToInitiator` |
| System event → bell (recalculate) | 24355 | ⛔ manual | not isolatable (see note) |
| AC_2 toast + Close · result-counter/state rendering | 24261, 24262 | ⛔ manual | WS-push toast |
| AC_3 toast-click → System tab, mark read, decrement | 24264 | ⛔ manual | WS-push toast + nav |
| FR-4 on-click → System tab | 24265 | ⛔ manual | WS-push toast |
| FR-3 role-scoped visibility (Agent/Manager/Admin) | 24266, 24267, 24268 | ⛔ manual | needs ≥2 concurrent role sessions on one event |
| FR-7 retention pruning (env-configured X) | 24269 | ⛔ manual | time-based, env-configured |

### EXAMPLE-1461 — Notification management

| FR / AC | TC | Status | Covered by |
|---|---|---|---|
| FR-1/2/3 bell + 4 tabs · AC_1.2 | 24230 | ✅ automated | `bellOpensCenterWithFourTabs` |
| FR-3 System tab filters to system · AC_1.4 | 24232 | ✅ automated | `systemTabDisplaysOnlySystemNotifications` |
| FR-23 Clear All + counter reset | 24258 | ✅ automated | `clearAllRemovesAllAndResetsCounter` |
| AC_1.9 relative time (<3h) | 24236 | ✅ automated | `freshNotificationShowsRelativeTime` |
| AC_1.7 All-tab mixed, newest-first | 24231 | ⛔ manual | needs WA+TG notifications (messenger) |
| AC_1.8 date sections Today/Yesterday/{Day} | 24235 | ⛔ manual | needs backdated / cross-day data |
| AC_1.9 absolute time (>3h) | 24237 | ⛔ manual | needs a >3h-old notification |
| FR-3 WhatsApp / Telegram tab content | 24233, 24234 | ⛔ manual | messenger-inbound |
| AC_2 toast appears + Close | 24238, 24239 | ⛔ manual | WS-push toast |
| AC_9 auto-dismiss 3 s + hover-pause | 24240, 24241 | ⛔ manual | WS-push toast timing |
| FR-15 configurable toast duration | 24242 | ⛔ manual | WS-push toast |
| AC_3/5 stack + FIFO max-5 | 24243, others | ⛔ manual | WS-push toast stack |
| AC_4 show more / less | (stack) | ⛔ manual | WS-push toast stack |
| FR-22/24 collapsed-stack nav / close | 24246, 24247 | ⛔ manual | WS-push toast stack |
| AC_10 Close all toasts | 24248, 24249 | ⛔ manual | WS-push toast stack |
| AC_6 open chat from WA/TG notif | 24250, 24251 | ⛔ manual | messenger-inbound + chat |
| AC_7 suppress during active chat | 24252 | ⛔ manual | messenger-inbound |
| FR-26 messenger history cleared on chat open | 24254 | ⛔ manual | messenger-inbound |
| FR-4 role-scoped message visibility | 24255, 24256 | ⛔ manual | messenger-inbound + roles |
| FR-13 real-time WS delivery (no poll) | 24257 | ⛔ manual | WebSocket |
| E2E_1..E2E_9 | 24270–24278 | ⛔ manual | WS / messenger / cross-day |

## What it would take to automate the rest

- **Toast behaviours (the bulk of EXAMPLE-1461)** — a WebSocket-injection test hook or a Centrifuge fixture to
  push notifications and assert toast appear/auto-dismiss/hover/stack deterministically (see
  `project_telephony_test_strategy` — CDP/Centrifuge spike).
- **WhatsApp / Telegram** — an inbound-message simulation through the messenger gateway (deferred infra).
- **recalculate (24355)** — a dedicated stand (so reprocessing all leads is acceptable) or a verified
  internal-lead-id resolution for recalc-selected.
- **role-scoped delivery** — a multi-session harness driving the same event for Agent/Manager/Admin.
- **absolute time / cross-day sections** — backdated `created_at`, which the API does not expose.
