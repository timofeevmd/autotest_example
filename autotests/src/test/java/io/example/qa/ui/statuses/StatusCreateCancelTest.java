package io.example.qa.ui.statuses;

import io.example.qa.BaseStatusesUiTest;
import io.example.qa.factory.StatusFactory;
import io.example.qa.modalwindow.StatusFormModalWindow;
import io.example.qa.pages.StatusesPage;
import io.qameta.allure.AllureId;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import static com.codeborne.selenide.Condition.exist;

/**
 * EXAMPLE-390 AC_2 — the Cancel branch of the Create-status form: cancelling closes the dialog and
 * creates nothing. One Chrome session per class.
 */
@Epic("Settings")
@Feature("Statuses page — EXAMPLE-390 Status management")
@Story("AC_2 Create status — cancel")
public class StatusCreateCancelTest extends BaseStatusesUiTest {

    @Test(description = "Cancel on the Create-status form closes it and creates no status")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26475")
    public void cancelClosesFormNoStatusCreated() {
        String typedName = StatusFactory.uniqueName();

        StatusesPage statuses = new StatusesPage(driver).openByUrl();
        StatusFormModalWindow form = statuses.clickAddStatus().setName(typedName);
        form.clickCancel();

        form.title().shouldNot(exist);
        SoftAssert softly = new SoftAssert();
        softly.assertNull(statusFactory.fetchByName(typedName),
                "no status should exist after Cancel");
        softly.assertAll();
    }
}
