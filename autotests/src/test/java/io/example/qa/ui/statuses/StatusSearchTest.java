package io.example.qa.ui.statuses;

import io.example.qa.BaseStatusesUiTest;
import io.example.qa.factory.StatusFactory;
import io.example.qa.factory.model.TestStatus;
import io.example.qa.pages.StatusesPage;
import io.qameta.allure.AllureId;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import static com.codeborne.selenide.CollectionCondition.size;
import static com.codeborne.selenide.Condition.visible;

/**
 * EXAMPLE-390 AC_5 "Search status" — substring search by status name. One Chrome session per class;
 * the class seeds a status to find.
 */
@Epic("Settings")
@Feature("Statuses page — EXAMPLE-390 Status management")
@Story("AC_5 Search status")
public class StatusSearchTest extends BaseStatusesUiTest {

    private TestStatus searchStatus;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        searchStatus = statusFactory.create();
    }

    @Test(description = "Searching by name shows the matching status row")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("26486")
    public void searchByNameShowsMatch() {
        StatusesPage statuses = new StatusesPage(driver).openByUrl()
                .search(searchStatus.getName());

        // Search must FILTER to exactly the one matching status — not merely contain it.
        statuses.rowByName(searchStatus.getName()).shouldBe(visible);
        statuses.rows().shouldHave(size(1));
    }

    @Test(description = "Searching a non-matching query shows the no-results message")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26487")
    public void searchNoResults() {
        StatusesPage statuses = new StatusesPage(driver).openByUrl()
                .search("nomatch" + StatusFactory.uniqueName());

        statuses.noResults().shouldBe(visible);
    }
}
