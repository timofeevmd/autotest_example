package io.example.qa.ui.leadqueue;

import io.example.qa.BaseLeadQueuesUiTest;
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

import static com.codeborne.selenide.CollectionCondition.sizeGreaterThan;
import static com.codeborne.selenide.Condition.visible;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * EXAMPLE-1087 "Lead Queue filter" (FR_3). Filtering is driven via the URL query (the FE reads the
 * leadQueueName filter from the URL); one seeded queue with a unique name is the probe. One Chrome
 * session per class.
 */
@Epic("Lead Queue")
@Feature("Lead Queue")
@Story("EXAMPLE-1087 Lead Queue filter")
public class LeadQueueFilterTest extends BaseLeadQueuesUiTest {

    private TestBrand brand;
    private TestLeadQueue queue;
    private TestLeadQueue otherQueue;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        brand = brandFactory.create();
        queue = leadQueueFactory.createForBrand(brand.getId(), brand.getName());
        // A second, differently-named queue that the name filter MUST exclude — the keyed anchor for the
        // "clear restores the list" re-confirm below.
        otherQueue = leadQueueFactory.createForBrand(brand.getId(), brand.getName());
    }

    @Test(description = "Filtering by Lead queue name narrows the table to matching rows")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("27212")
    public void filterByLeadQueueName() {
        LeadQueuesPage page = new LeadQueuesPage(driver).openWithNameFilter(queue.getName());
        page.rows().shouldHave(sizeGreaterThan(0));
        page.rowByName(queue.getName()).shouldBe(visible);
        assertThat(page.nameCells().texts())
                .as("every visible row matches the name filter")
                .allMatch(n -> n.contains(queue.getName()));
    }

    @Test(description = "Clearing the name filter restores the full list")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("27219")
    public void clearFilterRestoresList() {
        LeadQueuesPage filteredPage = new LeadQueuesPage(driver).openWithNameFilter(queue.getName());
        filteredPage.nameCells().shouldHave(sizeGreaterThan(0));
        // The filter narrows to the probe queue and EXCLUDES the differently-named otherQueue.
        filteredPage.rowByName(otherQueue.getName()).shouldNotBe(visible);
        int filtered = filteredPage.nameCells().size();

        LeadQueuesPage fullPage = new LeadQueuesPage(driver).openByUrl();
        fullPage.nameCells().shouldHave(sizeGreaterThan(0));
        // Keyed re-confirm: the previously-filtered-out queue is present again after clearing the filter
        // (the real oracle — a bare count could be satisfied by unrelated rows).
        fullPage.rowByName(otherQueue.getName()).shouldBe(visible);
        // Additional count check: the unfiltered list is strictly larger than the name-filtered one.
        int unfiltered = fullPage.nameCells().size();
        SoftAssert softly = new SoftAssert();
        softly.assertTrue(unfiltered > filtered, "unfiltered list is larger than the name-filtered one");
        softly.assertAll();
    }
}
