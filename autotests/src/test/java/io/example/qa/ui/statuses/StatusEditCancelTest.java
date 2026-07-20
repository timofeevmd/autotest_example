package io.example.qa.ui.statuses;

import io.example.qa.BaseStatusesUiTest;
import io.example.qa.factory.StatusFactory;
import io.example.qa.factory.model.TestStatus;
import io.example.qa.modalwindow.StatusFormModalWindow;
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

/**
 * EXAMPLE-390 AC_3 — the Cancel branch of the Edit-status form: cancelling closes the dialog and the
 * status name is left unchanged (API oracle). Each test seeds its own status.
 */
@Epic("Settings")
@Feature("Statuses page — EXAMPLE-390 Status management")
@Story("AC_3 Update status — cancel")
public class StatusEditCancelTest extends BaseStatusesUiTest {

    private TestStatus status;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        status = statusFactory.create();
    }

    @Test(description = "Cancel in the Edit-status form discards the change (name unchanged)")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26483")
    public void cancelEditKeepsOriginalName() {
        StatusesPage statuses = new StatusesPage(driver).openByUrl().search(status.getName());
        statuses.rowByName(status.getName()).shouldBe(visible);
        StatusFormModalWindow form = statuses.clickEditByName(status.getName());
        form.setName(StatusFactory.uniqueName());   // type a new name but do NOT save
        form.clickCancel();

        form.title().shouldNot(exist);
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(statusFactory.fetch(status.getId()).getName(), status.getName(),
                "persisted status name after Cancel");
        softly.assertAll();
    }
}
