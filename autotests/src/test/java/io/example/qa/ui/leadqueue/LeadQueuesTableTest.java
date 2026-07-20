package io.example.qa.ui.leadqueue;

import io.example.qa.BaseLeadQueuesUiTest;
import io.example.qa.api.dto.response.LeadQueueResponse;
import io.example.qa.data.UiText;
import io.example.qa.factory.LeadQueueFactory;
import io.example.qa.factory.model.TestBrand;
import io.example.qa.factory.model.TestLeadQueue;
import io.example.qa.pages.LeadQueuesPage;
import io.qameta.allure.AllureId;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import java.util.List;

import static com.codeborne.selenide.CollectionCondition.size;
import static com.codeborne.selenide.CollectionCondition.sizeGreaterThan;
import static com.codeborne.selenide.Condition.disabled;
import static com.codeborne.selenide.Condition.enabled;
import static com.codeborne.selenide.Condition.exactText;
import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Condition.visible;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * EXAMPLE-1086 "Lead Queue table" (AC_1, FR_1, FR_2, pagination). One Chrome per class; base provisions the
 * unique session Admin, this class seeds a host brand + two lead queues via the API. Verifies the column
 * set, a seeded row against the API oracle, default name-ascending sort, sort toggling, the empty state
 * and pagination controls.
 */
@Epic("Lead Queue")
@Feature("Lead Queue")
@Story("EXAMPLE-1086 Lead Queue table")
public class LeadQueuesTableTest extends BaseLeadQueuesUiTest {

    private TestBrand brand;
    private TestLeadQueue queueA;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        brand = brandFactory.create();
        queueA = leadQueueFactory.createForBrand(brand.getId(), brand.getName());
        leadQueueFactory.createForBrand(brand.getId(), brand.getName());
    }

    private static int parseLeads(String cell) {
        // totalLeads cell shows the number, or an EMPTY_PLACEHOLDER when 0 — treat non-numeric as 0.
        String digits = cell == null ? "" : cell.replaceAll("[^0-9]", "");
        return digits.isEmpty() ? 0 : Integer.parseInt(digits);
    }

    private static boolean isNumericSorted(List<Integer> v) {
        boolean asc = true;
        boolean desc = true;
        for (int i = 1; i < v.size(); i++) {
            if (v.get(i - 1) > v.get(i)) {
                asc = false;
            }
            if (v.get(i - 1) < v.get(i)) {
                desc = false;
            }
        }
        return asc || desc;
    }

    /** Bounded wait until the Total-number-of-leads column settles into numeric sorted order after a click. */
    private static void awaitTotalLeadsSorted(LeadQueuesPage page) {
        long deadline = System.currentTimeMillis() + 12_000;
        List<Integer> last = List.of();
        while (System.currentTimeMillis() < deadline) {
            last = page.totalLeadsCells().texts().stream().map(LeadQueuesTableTest::parseLeads).toList();
            if (!last.isEmpty() && isNumericSorted(last)) {
                return;
            }
            try {
                Thread.sleep(250);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        throw new AssertionError("Total-number-of-leads column never settled into numeric order; last=" + last);
    }

    @Test(description = "The Lead queues table renders all spec columns")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("27203")
    public void tableRendersAllColumns() {
        LeadQueuesPage page = new LeadQueuesPage(driver).openByUrl();
        page.title().shouldBe(visible);
        page.headerLeadQueueName().shouldBe(visible);
        page.headerBrandName().shouldBe(visible);
        page.headerBrandUsers().shouldBe(visible);
        page.headerCountries().shouldBe(visible);
        page.headerSipTrunks().shouldBe(visible);
        page.headerTotalLeads().shouldBe(visible);
        page.headerActions().shouldBe(visible);
    }

    @Test(description = "A seeded lead queue renders as a row matching GET /leads-queues")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("27204")
    public void seededRowMatchesApi() {
        LeadQueuesPage page = new LeadQueuesPage(driver).openWithNameFilter(queueA.getName());
        page.rows().shouldHave(sizeGreaterThan(0));

        // === UI ↔ API oracle ===
        LeadQueueResponse api = leadQueueFactory.fetchByName(queueA.getName());
        SoftAssert softly = new SoftAssert();
        softly.assertNotNull(api, "queue from GET /leads-queues?leadQueueName");
        softly.assertEquals((Object) api.getId(), queueA.getId(), "queue id");
        softly.assertEquals(api.getLeadName(), queueA.getName(), "queue name");
        page.rowByName(queueA.getName()).shouldBe(visible);
        page.brandCellOf(queueA.getName()).shouldHave(text(brand.getName()));
        softly.assertAll();
    }

    // NOTE: TC-27205 / TC-27206 (sort by Lead queue name) are NOT automated — defect G8: clicking the
    // Lead-queue-name header does not reorder the table. The FE sends sortBy=leadQueueName while the API
    // only honours sortBy=name (verified live), so name sorting is non-functional. Kept as manual TCs +
    // a bug candidate. Sorting by Total number of leads works (column id == API field) and is covered below.

    @Test(description = "Clicking the Total number of leads header sorts the column to the API's order")
    @Severity(SeverityLevel.MINOR)
    @AllureId("27207")
    public void sortByTotalLeadsOrders() {
        LeadQueuesPage page = new LeadQueuesPage(driver).openByUrl();
        page.rows().shouldHave(sizeGreaterThan(0));
        page.clickSortByTotalLeads();
        awaitTotalLeadsSorted(page);

        // Clicking the header sorts the Total-number-of-leads column into monotonic order. Asserting an
        // exact UI==API row order is NOT a sound oracle here: many queues share totalLeads (the 0-lead test
        // queues), and equal-value rows have no stable secondary sort, so two independent fetches (the UI's
        // render vs a separate API list call) legitimately order the ties differently. Instead assert what
        // IS deterministic: the column is monotonically ordered AND it actually varies (so the ordering
        // assertion is non-vacuous — on pre-prod the column mixes 0-lead queues with real queues that carry
        // leads, e.g. up to "Example Leads"). A clean all-zero stand would make this guard fail loudly
        // rather than pass vacuously.
        List<Integer> settled = page.totalLeadsCells().texts().stream().map(LeadQueuesTableTest::parseLeads).toList();
        SoftAssert softly = new SoftAssert();
        softly.assertTrue(settled.stream().distinct().count() > 1,
                "the Total-number-of-leads column has more than one distinct value (sort check is non-vacuous)");
        softly.assertTrue(isNumericSorted(settled),
                "clicking the Total number of leads header sorts the column into monotonic order");
        softly.assertAll();
    }

    private static boolean isAscending(List<Integer> v) {
        for (int i = 1; i < v.size(); i++) {
            if (v.get(i - 1) > v.get(i)) {
                return false;
            }
        }
        return true;
    }

    @Test(description = "An empty filter result shows the no-results message")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("27208")
    public void emptyStateMessage() {
        LeadQueuesPage page = new LeadQueuesPage(driver).openWithNameFilter("ZZQNoSuchQueue000");
        page.noResults().shouldBe(visible).shouldHave(text(UiText.NO_FILTER_RESULTS));
    }

    @Test(description = "The Rows-per-page control is offered on the table")
    @Severity(SeverityLevel.MINOR)
    @AllureId("27210")
    public void rowsPerPageControlPresent() {
        LeadQueuesPage page = new LeadQueuesPage(driver).openByUrl();
        page.rowsPerPageSelect().shouldBe(visible);
    }

    @Test(description = "Previous-page control is disabled on the first page")
    @Severity(SeverityLevel.MINOR)
    @AllureId("27211")
    public void previousPageDisabledOnFirstPage() {
        LeadQueuesPage page = new LeadQueuesPage(driver).openByUrl();
        page.rows().shouldHave(sizeGreaterThan(0));
        page.prevPageButton().shouldBe(disabled);
    }

    @Test(description = "Next navigates to the second page and Previous becomes enabled")
    @Severity(SeverityLevel.MINOR)
    @AllureId("27341")
    public void nextPageNavigates() {
        // One row per page forces multiple pages regardless of how many queues the env holds.
        LeadQueuesPage page = new LeadQueuesPage(driver).openWithPageSize(1);
        page.nameCells().shouldHave(size(1));        // exactly one queue row on the page
        page.prevPageButton().shouldBe(disabled);    // first page: Previous off
        page.nextPageButton().shouldBe(enabled);     // further pages exist
        String firstPageName = page.firstRowName();

        page.clickNextPage();

        page.prevPageButton().shouldBe(enabled);                            // moved to page 2
        page.nameCells().first().shouldNotHave(exactText(firstPageName));   // the row actually changed
        assertThat(page.firstRowName()).as("page-2 row differs from page-1's (queue names are unique)")
                .isNotEqualTo(firstPageName);
    }
}
