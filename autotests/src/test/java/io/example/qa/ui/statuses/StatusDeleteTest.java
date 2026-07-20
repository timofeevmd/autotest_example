package io.example.qa.ui.statuses;

import io.example.qa.BaseStatusesUiTest;
import io.example.qa.api.dto.response.StatusResponse;
import io.example.qa.factory.model.TestStatus;
import io.example.qa.modalwindow.DeleteStatusModalWindow;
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

import static com.codeborne.selenide.Condition.exist;
import static com.codeborne.selenide.Condition.visible;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * EXAMPLE-390 AC_4 "Delete status". Each test seeds its own status (not assigned to any client, so the
 * deletion is allowed) and asserts against the API oracle (GET /statuses?search). One Chrome session
 * per class.
 */
@Epic("Settings")
@Feature("Statuses page — EXAMPLE-390 Status management")
@Story("AC_4 Delete status")
public class StatusDeleteTest extends BaseStatusesUiTest {

    private TestStatus deleteStatus;
    private TestStatus keepStatus;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        deleteStatus = statusFactory.create();
        keepStatus = statusFactory.create();
    }

    @Test(description = "Admin deletes a status — confirmation, then removed from table and API")
    @Severity(SeverityLevel.BLOCKER)
    @AllureId("26484")
    public void adminDeletesStatus() {
        StatusesPage statuses = new StatusesPage(driver).openByUrl().search(deleteStatus.getName());
        statuses.rowByName(deleteStatus.getName()).shouldBe(visible);
        DeleteStatusModalWindow confirm = statuses.clickDeleteByName(deleteStatus.getName());
        confirm.title().shouldBe(visible);   // "Delete the status?"
        confirm.clickDelete();

        statuses.rowByName(deleteStatus.getName()).shouldNot(exist);
        SoftAssert softly = new SoftAssert();
        softly.assertNull(statusFactory.fetchByName(deleteStatus.getName()),
                "status should be absent after deletion");
        softly.assertAll();
    }

    @Test(description = "Cancel in the delete confirmation keeps the status")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26485")
    public void cancelKeepsStatus() {
        StatusesPage statuses = new StatusesPage(driver).openByUrl().search(keepStatus.getName());
        statuses.rowByName(keepStatus.getName()).shouldBe(visible);
        DeleteStatusModalWindow confirm = statuses.clickDeleteByName(keepStatus.getName());
        confirm.clickCancel();

        statuses.rowByName(keepStatus.getName()).shouldBe(visible);
        StatusResponse api = statusFactory.fetchByName(keepStatus.getName());
        SoftAssert softly = new SoftAssert();
        softly.assertNotNull(api, "kept status from GET /statuses?search");
        softly.assertEquals(api.getId(), keepStatus.getId(), "kept status id");
        softly.assertEquals(api.getName(), keepStatus.getName(), "kept status name");
        assertThat(api.getColor()).as("kept status color").isEqualToIgnoringCase(keepStatus.getColor());
        softly.assertAll();
    }
}
