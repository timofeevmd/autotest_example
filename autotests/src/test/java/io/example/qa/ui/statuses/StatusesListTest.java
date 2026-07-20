package io.example.qa.ui.statuses;

import io.example.qa.BaseStatusesUiTest;
import io.example.qa.api.dto.response.StatusResponse;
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
import org.testng.asserts.SoftAssert;

import static com.codeborne.selenide.Condition.visible;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * EXAMPLE-390 AC_1 "View dialer statuses". One Chrome session per class; base provisions the unique
 * session Admin, this class seeds its own status via {@link #statusFactory}. Verifies the sub-header
 * controls, sidebar navigation and that the seeded status is rendered in the table matching the API.
 */
@Epic("Settings")
@Feature("Statuses page — EXAMPLE-390 Status management")
@Story("AC_1 View dialer statuses")
public class StatusesListTest extends BaseStatusesUiTest {

    private TestStatus listedStatus;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        listedStatus = statusFactory.create();
    }

    @Test(description = "Sub-header shows the Statuses title, Search and Add Status controls")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26467")
    public void subHeaderShowsControls() {
        StatusesPage statuses = new StatusesPage(driver).openByUrl();

        statuses.title().shouldBe(visible);
        statuses.addStatusButton().shouldBe(visible);
        statuses.searchInput().shouldBe(visible);
    }

    @Test(description = "Open the Statuses page via the Settings sidebar menu")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26468")
    public void navigateToStatusesViaSidebar() {
        StatusesPage statuses = new StatusesPage(driver)
                .clickSettingsMenu()
                .clickStatusesNavLink();

        statuses.title().shouldBe(visible);
        statuses.addStatusButton().shouldBe(visible);
    }

    @Test(description = "A seeded status is rendered in the table and matches GET /statuses")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("26469")
    public void seededStatusAppearsInTableMatchingApi() {
        // The table defaults to id-ascending and is paginated, so search to bring the seeded row in.
        StatusesPage statuses = new StatusesPage(driver).openByUrl().search(listedStatus.getName());

        // === UI ↔ API oracle: API returns exactly the seeded status, and its row is shown ===
        StatusResponse api = statusFactory.fetchByName(listedStatus.getName());
        SoftAssert softly = new SoftAssert();
        softly.assertNotNull(api, "status from GET /statuses?search");
        softly.assertEquals(api.getId(), listedStatus.getId(), "status id");
        softly.assertEquals(api.getName(), listedStatus.getName(), "status name");
        assertThat(api.getColor()).as("status color").isEqualToIgnoringCase(listedStatus.getColor());
        statuses.rowByName(listedStatus.getName()).shouldBe(visible);
        softly.assertAll();
    }
}
