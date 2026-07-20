# Test coverage gaps — tracked, with grounded recipes

These are known-missing scenarios from the Brand (EXAMPLE-111/112/125/219) and Statuses (EXAMPLE-390)
features. Each entry records the **verified product contract** (from `app` / `api` source)
and the **recipe** to implement it. They are documented rather than shipped as tests because each needs
either heavy live seeding or anchor-less DOM that cannot be validated without a pre-prod run — writing
them blind would be unverifiable "green theater". Implement against a live stand, then link to Allure.

---

## 1. Delete a STATUS that is assigned to a customer → 409 (EXAMPLE-390 AC_4.2)

**Contract (verified):** `api` `status.go#DeleteStatus` returns **HTTP 409 Conflict**:
```json
{ "error": "Cannot delete status that is assigned to customers. Please unassign the status first." }
```
Existing TC 26484 only covers the *happy* delete (no assigned clients). The negative is missing.

**Recipe:**
1. Add a `CustomersApiClient` + factory able to create a customer with `statusId` set (confirm the
   field name against `POST /customers` swagger; see memory `reference_customer_agent_fk`).
2. Seed: a status via `statusFactory`, then a customer assigned to it.
3. UI: open Statuses, `clickDeleteByName(status)`, confirm delete.
4. Assert: the delete is blocked — the status still exists (`statusFactory.fetch(id)` non-null with the
   same name) AND the error banner / dialog shows "unassign the status first".
5. Cleanup must delete the customer before the status (FK order).

---

## 2. Delete a BRAND that has assigned phone numbers → 400 + pre-check (EXAMPLE-219 FR_1 / AC_4)

**Contract (verified — note: 400, NOT 409):** `api` `brand.go#DeleteBrand` returns **HTTP 400**:
```json
{ "error": "cannot delete brand with associated phone numbers" }
```
The front-end pre-checks with `GET /brands/{id}/validate-delete` → `{ canDelete, brandName }` and, when
`canDelete=false`, shows the alert **"You must unassign phone numbers from the brand first"** WITHOUT
calling DELETE. Existing TC 26415 only covers the happy delete (no numbers).

**Recipe:**
1. Provision a brand, then assign a phone number to it (needs the phone-numbers API; respect the phone
   pool discipline in memory `reference_phone_numbers` — one seed = one pool, never blend).
2. UI: open the brand's delete confirmation.
3. Assert the UI surfaces "unassign phone numbers" and the brand is NOT deleted
   (`brandFactory.fetchByName` still returns it).
4. Optionally assert the API contract directly via `BrandsApiClient.deleteExpectingError(id)` → 400 with
   the message above.

---

## 3. Pick a NON-DEFAULT status colour and assert it persists (EXAMPLE-390 AC_2 — colour field)

**Contract (verified):** the Create-Status form pre-selects red `#FF2300`
(`StatusFactory.FE_DEFAULT_NEW_STATUS_COLOR`). Current happy-path TC 26472 rides this default and asserts
it persists, but never *chooses* a colour. The picker (`app` the app UI,
the app UI) renders:
- preset swatches as plain `<Box>` styled only via Emotion `sx={{ backgroundColor }}` (NO class/id/data
  attribute — not addressable by a stable selector);
- a custom-colour popover with a `react-colorful` `HexColorPicker` + a monospace `<TextField>` accepting
  `#XXXXXX` (regex `^#[0-9A-Fa-f]{6}$`) and an **OK** button (enabled only when the hex is valid).

**Recipe (use the addressable custom-hex path, not the anchor-less swatches):**
1. Add to `StatusFormModalWindow`: open-custom-picker action, `setHexColor(String)` (type into the
   `TextField`), and confirm-OK — all as `@FindBy` fields scoped to the popover paper.
2. In the create flow, set a colour distinct from the FE default (e.g. `StatusFactory.DEFAULT_COLOR`
   `#0090FF`), create, then assert `GET /statuses?search` returns that exact colour
   (`isEqualToIgnoringCase`).
3. Add an edit-colour variant: change an existing status's colour and assert `GET /statuses/{id}`.

---

## 4. Lower-risk gaps (documented, intentionally not automated here)

- **Empty state / pagination** — needs a controlled stand (an empty or multi-page list); the shared
  filled environment can't guarantee either. Cover with dedicated seed control.
- **Server/client error branches** (5xx on submit, network drop) — need fault injection the stand
  doesn't offer; candidates for API-level contract tests or mocked-FE tests instead.
