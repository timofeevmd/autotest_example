package io.example.qa.ui.statuses;

import io.example.qa.BaseStatusesUiTest;
import io.example.qa.api.dto.response.StatusResponse;
import io.example.qa.data.UiText;
import io.example.qa.factory.StatusFactory;
import io.example.qa.factory.model.TestStatus;
import io.example.qa.modalwindow.StatusFormModalWindow;
import io.example.qa.pages.AlertBanner;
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

import static com.codeborne.selenide.Condition.disabled;
import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Condition.visible;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * EXAMPLE-390 AC_2 "Create Status". The happy-path status is created through the UI (form → confirmation)
 * and removed on a green run via {@link #cleanupFeatureData()}. One Chrome session per class.
 */
@Epic("Settings")
@Feature("Statuses page — EXAMPLE-390 Status management")
@Story("AC_2 Create status")
public class StatusCreateTest extends BaseStatusesUiTest {

    private String createdName;
    private TestStatus existingStatus;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        // A pre-existing status whose name the duplicate-rejection test collides with.
        existingStatus = statusFactory.create();
    }

    @Test(description = "Admin creates a new status (happy path) — status matches GET /statuses")
    @Severity(SeverityLevel.BLOCKER)
    @AllureId("26472")
    public void adminCreatesStatus() {
        createdName = StatusFactory.uniqueName();

        StatusesPage statuses = new StatusesPage(driver).openByUrl();
        statuses.clickAddStatus()
                .setName(createdName)   // colour keeps its default valid preset
                .clickCreate()
                .confirmCreate();

        // === Assert: the success banner is shown (the AC's success message), the dialog closed, and
        // the API returns a status with exactly the entered name (+ id, colour). ===
        new AlertBanner(driver).shouldShowSuccess(UiText.STATUS_CREATED);
        statuses.title().shouldBe(visible);
        StatusResponse api = statusFactory.fetchByName(createdName);
        SoftAssert softly = new SoftAssert();
        softly.assertNotNull(api, "created status from GET /statuses?search");
        softly.assertEquals(api.getName(), createdName, "created status name");
        softly.assertNotNull(api.getId(), "created status id");
        assertThat(api.getColor()).as("created status colour (FE default red)")
                .isEqualToIgnoringCase(StatusFactory.FE_DEFAULT_NEW_STATUS_COLOR);
        // Search to bring the new row onto the page (default id-asc puts it on the last page).
        statuses.search(createdName).rowByName(createdName).shouldBe(visible);
        softly.assertAll();
    }

    @Test(description = "Create button is disabled until the status name is valid (empty form)")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26473")
    public void createButtonDisabledOnEmptyForm() {
        StatusesPage statuses = new StatusesPage(driver).openByUrl();

        statuses.clickAddStatus().createButton().shouldBe(disabled);
    }

    @Test(description = "Duplicate status name is rejected inline — error shown, Create disabled")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("26474")
    public void duplicateNameRejected() {
        StatusesPage statuses = new StatusesPage(driver).openByUrl();
        StatusFormModalWindow form = statuses.clickAddStatus().setName(existingStatus.getName());

        // The async name validation (GET /statuses/validate) flags the duplicate before submit.
        form.nameError().shouldBe(visible).shouldHave(text(UiText.NAME_ALREADY_EXISTS));
        form.createButton().shouldBe(disabled);
    }

    /** The UI-created status is not held by statusFactory — remove it on green runs only. */
    @Override
    protected void cleanupFeatureData() {
        if (createdName != null) {
            statusFactory.deleteByName(createdName);
        }
        super.cleanupFeatureData();
    }
}
