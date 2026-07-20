# Brand directory — coverage diff (Allure manual TCs vs automated suite)

Comparison of the **Allure TestOps `Brand` directory** (root group `4744`, the team's manual test
documentation) against the **automated Selenide suite** in this repo. Source of truth for the manual
side = the leaves of each US sub-group read live from the Allure REST API on 2026-06-19; for the
automated side = the `@AllureId`-linked `@Test` methods under `io.example.qa.ui.{webhooks,voip}`.

The diff drove a round of new autotests + Allure TCs; this document records what was already covered,
what was **added** in this round, and what is intentionally **out of UI-autotest scope** (with the
reason and where it should live instead).

---

## 1. What was added this round (6 new autotests + 6 Allure TCs)

Each new TC was created **in the correct US sub-group** of the `Brand` directory, marked **automated**,
linked to its single story, and wired to a Selenide `@Test` via `@AllureId`. All 6 are green on
pre-prod (VoIP suite 30/30, Webhooks suite 32/32).

| Allure TC | US sub-group (parent `Brand` 4744) | Manual TC covered | Autotest (`@AllureId`) |
|---|---|---|---|
| **26688** | `6856` EXAMPLE-930 Create SIP Trunk | `11108` Create SIP Trunk - multiplay countryes | `SipTrunkCreateTest.createMultiCountryTrunk` |
| **26689** | `6890` EXAMPLE-930 SIP Trunks view | `11039` Layout … NO TRUNK FOUND issue | `SipTrunksListTest.emptyVoipTabShowsEmptyState` |
| **26690** | `6893` EXAMPLE-930 Delete SIP Trunk | `11114` Delete default SIP Trunk | `SipTrunkDeleteTest.deleteGlobalTrunk` |
| **26691** | `6893` EXAMPLE-930 Delete SIP Trunk | `11116` Delete … reject, outside click | `SipTrunkDeleteTest.backdropDismissesDeleteDialog` |
| **26692** | `5235` EXAMPLE-348 US_3 Edit a webhook | `8662` Update … same URL & different Event_type | `WebhookEditTest.editToUrlOfDifferentEventTypeAccepted` |
| **26693** | `5235` EXAMPLE-348 US_3 Edit a webhook | `8660` Close the Update modal via Close button | `WebhookEditTest.escapeClosesEditFormWithoutSaving` |

### Source-grounded notes for the new tests
- **26688 multi-country** — the app UI `superRefine` requires *"Add at least one number for
  each country"*: every selected country's ISO code must be covered by a phone whose dial code maps to
  it. The test therefore adds a **+44 (GB)** and a **+49 (DE)** number and asserts the persisted trunk
  is non-global with both countries via `GET /brands/{id}/sip` (`SipTrunksApiClient.findCountryNames`).
- **26690 delete-default** — corrects a prior assumption that a global/default trunk is undeletable.
  the delete-trunk API has **no global guard** and the app UI always
  renders the Delete icon, so a global trunk deletes normally.
- **26691 / 26693 dismiss-without-commit** — `FreeDialog` is a plain MUI `Dialog`; its `onClose` is not
  reason-filtered, so it closes on **backdrop click** and **Escape**. The webhook form has **no close
  (X) icon** (only Cancel) — a FE↔spec divergence — so manual TC 8660's "Close button" path is realised
  as the Escape close. The SIP delete dialog backdrop is clicked via a JS click (the backdrop sits
  behind the paper, so a positional click is intercepted).

---

## 2. Already covered before this round (no action)

The bulk of the manual webhook (EXAMPLE-346…582) and SIP-trunk (EXAMPLE-285/930) scenarios were already
automated in the prior coverage passes (Allure TCs 26579–26602 webhooks, 26635–26654 SIP). Examples:
duplicate name/url, same-url-different-event (create side, `26586`), invalid name/url, empty-form
disabled, Cancel-creates-nothing, edit-and-persist, not-dirty-disabled, delete + cancel-delete,
filter positive/negative/reset, turn on/off, layout/columns, seeded-entity-matches-API. See the RTM
in §4 for the full mapping.

---

## 3. Out of UI-autotest scope (documented, deliberately NOT shipped as Selenide tests)

These manual TCs cannot be turned into a reliable, self-contained UI Selenide test against a live
stand. They are recorded here with the verified contract so they can be implemented at the right level
(API/integration/E2E) or kept manual — rather than shipped as green-theater UI tests.

| Manual TC(s) | Why not a UI autotest | Where it belongs |
|---|---|---|
| `8849` Test webhook integration - **error** | The "Test" button result overlaps the open **EXAMPLE-1508** bug (Test button doesn't work) and the FE shows the success banner regardless of up/down — the error/Down state is not deterministically observable from the UI. | Manual, or an API/integration test once EXAMPLE-1508 is fixed. |
| `8742` / `8709` / `8743` / `8851` Webhook **delivery** by event type (Comment / Message / Client status / cross-brand) | Require triggering a **real domain event** (leave a comment, send a message, change client status) and a **webhook receiver** to assert delivery + payload — outside a single-browser UI test. | E2E / integration suite with a capturing endpoint. |
| `9167` EXAMPLE-794 schema endpoint depends on eventType | Pure **API/contract** test of `GET …/webhooks/example?eventType=…`. | API (RestAssured / Postman) suite. |
| `11566` Update SIP Trunk **make default** | api `UpdateSipTrunk` does **not** handle `IsGlobal` in its update map, so toggling Global on the edit form is not a backend-supported state change (likely an FE↔BE gap). Needs product clarification before automating. | Manual + a bug/clarification on the update contract. |
| `9956` Integration settings (`bind-to-manager`, `import-users`, …) | API-level binding endpoints, not a Brand UI surface. | API suite (already an API-test concern). |
| `9229` Select trunk for the call (`14911`/`14912`) | Belongs to the **Calling** feature (softphone), not Brand settings. | Calling/E2E suite. |

---

## 4. Requirements Traceability Matrix (Brand directory)

Legend: ✅ already automated · 🆕 added this round · 📋 out of UI scope (see §3).

### Webhooks (EXAMPLE-346 … EXAMPLE-582)

| US group | Manual TC | Scenario | Status | Automated `@AllureId` |
|---|---|---|---|---|
| US_1 list (5168) | 8647 | Layout & interface structure | ✅ | 26579 |
| US_1 list (5168) | 9167 | EXAMPLE-794 schema by eventType | 📋 | — (API) |
| US_2 create (5202) | 8652 | Close create via Cancel | ✅ | 26583 |
| US_2 create (5202) | 8653 | Webhook name already exists | ✅ | 26584 |
| US_2 create (5202) | 8654 | Webhook url already exists | ✅ | 26585 |
| US_2 create (5202) | 8655 | Same URL, different event type | ✅ | 26586 |
| US_2 create (5202) | 8950 | Same URL, same event type (clone) | ✅ | 26585 |
| US_3 edit (5235) | 8659 | Close update modal (Cancel) | ✅ | 26594 |
| US_3 edit (5235) | 8660 | Close update modal via Close button | 🆕 | **26693** |
| US_3 edit (5235) | 8661 | Update url already exists | ✅ | 26593 |
| US_3 edit (5235) | 8662 | Update same URL, different event type | 🆕 | **26692** |
| US_4 delete (5236) | 8698 | Delete webhook | ✅ | 26595 |
| US_4 delete (5236) | 8702/8703 | Close delete dialog / via Cancel | ✅ | 26596 |
| US_5 filters (5302) | 8708 | Layout & interface structure | ✅ | 26579 |
| US_5 filters (5302) | 8705 | Main table filtering | ✅ | 26597 |
| US_5 filters (5302) | 8707 | Filtering with absent value | ✅ | 26598 |
| US_5 filters (5302) | 8706 | Reset filters | ✅ | 26599 |
| US_6 test (5370) | 8849 | Test integration - error | 📋 | — (EXAMPLE-1508) |
| US_6 test (—) | (success) | Test integration shows banner | ✅ | 26600 |
| US_7 on/off (5369) | 8846/8847 | Turn off (Message / Comment) | ✅ | 26601 |
| US_7 on/off (5369) | (turn on) | Turn on | ✅ | 26602 |
| US_7 on/off (5369) | 8709/8742/8743/8851 | Delivery by event type | 📋 | — (E2E) |

### SIP Trunk / VoIP (EXAMPLE-285 / EXAMPLE-930)

| Group | Manual TC | Scenario | Status | Automated `@AllureId` |
|---|---|---|---|---|
| View (6890) | 10650 | Layout & interface structure | ✅ | 26635 |
| View (6890) | 11039 | Empty state — NO TRUNK FOUND | 🆕 | **26689** |
| Create (6856) | 11109 | Create negative (validation) | ✅ | 26642 / 26644 |
| Create (6856) | 11108 | Create — multiple countries | 🆕 | **26688** |
| Filter (6927) | 11151 | Filter positive | ✅ | 26652 |
| Filter (6927) | 11184 | Filter negative | ✅ | 26653 |
| Update (6892) | 11111 | Update trunk | ✅ | 26645 |
| Update (6892) | 11112 | Update negative | ✅ | 26642 |
| Update (6892) | 11117/11118 | Reject update (cancel / outside click) | ✅ / 📋 | 26647 / see 26691 |
| Update (6892) | 11566 | Make trunk default | 📋 | — (BE gap) |
| Delete (6893) | 11113 | Delete trunk | ✅ | 26650 |
| Delete (6893) | 11114 | Delete default (global) trunk | 🆕 | **26690** |
| Delete (6893) | 11115 | Reject delete (Cancel) | ✅ | 26651 |
| Delete (6893) | 11116 | Reject delete (outside click) | 🆕 | **26691** |
| Select-for-call (9229) | 14911/14912 | Call with/without trunk | 📋 | — (Calling) |
| Get brand ep (9265) | 14919 | GET /brands/{id} | 📋 | — (API) |
| Integration (9956) | 14915… | bind-to-manager / import-users | 📋 | — (API) |

---

## 5. Coverage-by-technique summary (new tests)

| Technique | New tests |
|---|---|
| Equivalence / business rule (uniqueness scoped per URL+eventType) | 26692 |
| State / empty-state (zero-data view) | 26689 |
| Negative / dismiss-without-commit (Escape, backdrop) | 26693, 26691 |
| CRUD happy path on a special entity (global/default trunk) | 26690 |
| Combinatorial (multi-country selection + per-country phone rule) | 26688 |

---

## 6. Files touched

- `api/dto/.../SipTrunksApiClient.java` — `findCountryNames` (country-name oracle via the list endpoint).
- `factory/SipTrunkFactory.java` — `countryNames(...)`, `dePhone()` (libphonenumber-valid +49 mobile).
- `pages/SipTrunkFormPage.java` — `selectCountries(String...)` (multi-select); `selectUnitedKingdom` delegates to it.
- `pages/BrandSipTrunksPage.java` — `emptyState()` element.
- `modalwindow/TrunkActionDialog.java` — `dismissByOutsideClick()` (backdrop JS click).
- `modalwindow/WebhookFormModalWindow.java` — `dismissByEscape()`.
- `ui/voip/SipTrunkCreateTest.java`, `ui/voip/SipTrunksListTest.java`, `ui/voip/SipTrunkDeleteTest.java`,
  `ui/webhooks/WebhookEditTest.java` — the 6 new `@Test` methods (`@AllureId` 26688–26693).
