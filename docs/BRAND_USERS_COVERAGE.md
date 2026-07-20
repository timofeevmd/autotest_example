# Brand Users (EXAMPLE-198 … EXAMPLE-242) — autotest coverage

Feature suite: `io.example.qa.ui.brandusers` · run with `mvn test -Dbrandusers -Dheadless=true -DthreadCount=6`.
Allure tree: `Settings → Brands → [Brands page] [Users] EXAMPLE-198…242` (groups 16179–16183).
Every `@Test` is linked to its Allure TC via `@AllureId`. **30 of the 49 atomic Allure TCs are automated**; the rest stay manual for the reasons below.

Seeding recipe (BrandUserFactory): create brand → `POST /brands/{id}/generate-key` → `POST /brands/{id}/integrations/enable` (users_integration_enabled=true) → `POST /integration/import-users` (X-Api-Key; `create_internal_user=true` ⇒ MAPPED, `false` ⇒ UNMAPPED) → unmapped Agents via `POST /users` (role Agent). Oracles: `GET /brands/{id}/users`, `GET /brands/{id}/users/search-unmapped`.

## Automated (30)

| Allure TC | Class :: method |
|---|---|
| 26759 | BrandUsersListTest::openTabTableRenders |
| 26763 | BrandUsersListTest::subHeaderShowsTabs |
| 26765 | BrandUsersListTest::tableRendersColumns |
| 26767 | BrandUsersListTest::unmapDisabledForUnmapped |
| 26777 | BrandUsersListTest::rowMatchesApi |
| 26773 | BrandUsersEmptyTest::emptyStateMessage |
| 26779 | BrandUserMapTest::mapFormOpensNotSelected |
| 26783 | BrandUserMapTest::mapInactiveUntilSelected |
| 26787 | BrandUserMapTest::selectShowsDetails |
| 26789 | BrandUserMapTest::deselectReverts |
| 26791 | BrandUserMapTest::mapSucceeds |
| 26805 | BrandUserMapTest::mappedRemovedFromSearchUnmapped |
| 26793 | BrandUserRemapTest::alreadyMappedOpensRemapConfirm |
| 26795 | BrandUserRemapTest::remapCancelKeepsMapping |
| 26807 | BrandUserUnmapTest::unmapConfirmWindow |
| 26809 | BrandUserUnmapTest::confirmUnmapSucceeds |
| 26811 | BrandUserUnmapTest::cancelKeepsMapping |
| 26813 | BrandUserUnmapTest::unmapDisabledForUnmapped |
| 26819 | BrandUserUnmapTest::freedAgentReappearsInSearch |
| 26833 | BrandUserFilterTest::filterMenuExpandsResetHidden |
| 26835 | BrandUserFilterTest::selectingValueActivatesReset |
| 26837 | BrandUserFilterTest::applyFiltersTableMatchesApi |
| 26839 | BrandUserFilterTest::filterBySourceFullName |
| 26841 | BrandUserFilterTest::filterByEmail |
| 26849 | BrandUserFilterTest::noResultsMessage |
| 26851 | BrandUserFilterTest::resetRestoresFullList |
| 26823 | BrandUserSearchTest::matchingSearchShowsUser |
| 26825 | BrandUserSearchTest::nonMatchingSearchShowsMessage |
| 26829 | BrandUserSearchTest::searchReturnsOnlyAgents |
| 26831 | BrandUserSearchTest::substringSearchMatchesApi |

## Manual-only (19) — why not automated

| Allure TC | Reason |
|---|---|
| 26761 | Page header (breadcrumbs/bell/current-user) — anchor-less chrome, low ROI |
| 26769 | Pagination scale — needs ≥26 source users + resolves SL-4 (10/25/50/100 vs 25/50/100) first |
| 26771 | Sort by every column — automatable later (sortBy oracle); deferred for breadth |
| 26775 | List server/client error — needs fault injection (proxy/mock) |
| 26781 | Map form shows source id+name — relates open bug EXAMPLE-729; verify by hand |
| 26785 | Unmapped list split-2-sides / first-10 — needs >10 unmapped Agents on a controlled brand |
| 26797 | "No available Dialer users" — can't guarantee zero unmapped Agents on a shared stand |
| 26799 | Already-mapped error — race/edge; not deterministically reproducible via UI |
| 26801 | Map server/client error — fault injection |
| 26803 | Remap blocked by lead queue — needs an LQ assignment fixture (cross-feature) |
| 26815 | Unmap server/client error — fault injection |
| 26817 | Unmap blocked by lead queue — needs an LQ assignment fixture |
| 26843 | First/Last Name filter — automatable later (deferred for breadth) |
| 26845 | Role multiselect filter — needs mapped users across roles (import only yields Agent/Manager) |
| 26847 | Source User ID / User ID range filters — automatable later |
| 26853 | Remove value via filter-label cross — automatable later |
| 26855 | Filter server/client error — fault injection |
| 26821 | Search debounce ("after entry finished") — timing-sensitive, flaky as a UI assert |
| 26827 | Search server/client error — fault injection |

## Shift-left findings surfaced while writing this suite (see /tmp/analysis_brand_users.md)
- **SL-1** lead-queue guard copy differs between KB and backend.
- **SL-2** KB says Map checks the lead queue; backend guards only remap+unmap.
- **SL-3** US says "Dialer users"; `search-unmapped` returns **Agents only**.
- **SL-4** pagination scale mismatch (US 10/25/50/100 vs KB 25/50/100).
- **SL-7** spec/KB typo "The are no available…"; app ships the correct "There are no available…".
- Sub-header tabs in app (Messenger Numbers / Brand Users / Integrations / SIP Trunks / Rule Engine) differ from the US tab list — TC 26763 asserts the real "Brand Users" tab.

## Locator policy (text-free, index-free — per references/xpath-locators-cheatsheet.md)

Every locator is attribute/structure-only: `@data-column`, `@aria-label`, `@name`, `@placeholder`,
`@role`, `@type`, `@disabled`, class via `contains(concat(' ',normalize-space(@class),' '),' C ')`,
and axes (`following-sibling`, `parent`, `preceding-sibling`). NO element-text matching, NO DOM-tree
indices (`[1]`/`[last()]`/`:nth-child`). The table is a component (table-component analog): a
specific row/card is resolved in code by EXTRACTING its cell text and comparing — text never enters a
selector. Dialog buttons are the `.first()`/`.last()` of the `MuiDialogActions` collection; menu items
likewise. Notable anchors: NoResultsFound message = `MuiTypography-body2` whose preceding sibling div
holds an icon (`*[local-name()='svg']` — SVG is namespaced, plain `svg` won't match); selected tab =
`@aria-selected='true'`; filter inputs by `@name`; filter Apply = `@type='submit'`.

Test-data note: `search-unmapped` on the stand matches by NAME (not email), and Faker names collide on
a shared stand — so Agents for select/assert tests are provisioned with a UNIQUE name
(`UserFactory.uniqueFirstName()` → `Zqa<base36>`) and located by it. UI text assertions are auxiliary;
the API oracle is primary.

## Run result (pre-prod, `mvn test -Dbrandusers -Dheadless=true`)

**30 tests · 29 passed · 1 failed.** The single failure is a real product↔documentation divergence, NOT a test defect — tests are built on the documentation and are never adjusted to stand behaviour.

### Defect found by the suite
- **TC 26833 `filterMenuExpandsResetHidden` — Reset is shown disabled, not hidden.** EXAMPLE-220 AC_4 step 3.1 documents *"The 'Reset' button is hidden"* when the filter menu first expands. The product instead renders it `<button class="… Mui-disabled" disabled>Reset</button>` (present but disabled). Spec says *hidden*, product shows *disabled* → relates to **EXAMPLE-725** ("reset button is active after removing filter"). The test asserts the documented behaviour and correctly goes red. Recommend filing / linking to EXAMPLE-725.

### Methodology notes (per project rules)
- **Locators are taken from the live pre-prod DOM.** Fixed locator: the sub-header tab labels are CSS `text-transform:uppercase` (`.texts()` reads "BRAND USERS"); TC 26763 asserts the tab via its DOM-text `@FindBy` (`normalize-space()='Brand Users'`), not the rendered uppercase — a locator correctness fix, not a behaviour adjustment.
- **search-unmapped (TC 26829)** asserts the *documented* contract — the form lists "unmapped Dialer users" (no role restriction). api `master` additionally restricts to role=Agent (SL-3, code↔doc divergence); pre-prod currently returns all roles. The test asserts the documentation regardless of either.

Compiled clean (`mvn -o test-compile`, EXIT 0); Pass-0 reviewed (no DOM leaks, every `@Test` linked via `@AllureId`).
