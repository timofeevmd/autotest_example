package io.example.qa.ui.leadqueue;

import io.example.qa.BaseLeadQueuesUiTest;
import io.example.qa.data.UiText;
import io.example.qa.factory.model.TestBrand;
import io.example.qa.factory.model.TestLeadQueue;
import io.example.qa.modalwindow.DeleteLeadQueueModalWindow;
import io.example.qa.pages.AlertBanner;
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

import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Condition.visible;

/**
 * EXAMPLE-1088 "Delete Lead Queue" (AC_4). Each test seeds its own queue on a host brand via the API, then
 * deletes it through the UI; the API (GET → 404) is the absence oracle. One Chrome session per class.
 */
@Epic("Lead Queue")
@Feature("Lead Queue")
@Story("EXAMPLE-1088 Lead Queue create/edit/delete")
public class LeadQueueDeleteTest extends BaseLeadQueuesUiTest {

    private TestBrand brand;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        brand = brandFactory.create();
    }

    private TestLeadQueue seedQueue() {
        return leadQueueFactory.createForBrand(brand.getId(), brand.getName());
    }

    @Test(description = "Delete opens the confirmation with the correct title and text")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("27245")
    public void deleteConfirmationText() {
        TestLeadQueue q = seedQueue();
        DeleteLeadQueueModalWindow dialog = new LeadQueuesPage(driver)
                .openWithNameFilter(q.getName()).clickDeleteByName(q.getName());
        dialog.title().shouldBe(visible);
        dialog.body().shouldHave(text(UiText.CONFIRM_DELETE_LEAD_QUEUE));
        dialog.clickCancel();
    }

    @Test(description = "Confirming delete removes the lead queue (row gone, API 404) with a success toast")
    @Severity(SeverityLevel.BLOCKER)
    @AllureId("27246")
    public void confirmDeleteRemovesQueue() {
        TestLeadQueue q = seedQueue();
        LeadQueuesPage page = new LeadQueuesPage(driver).openWithNameFilter(q.getName());
        page.clickDeleteByName(q.getName()).confirmDelete();

        new AlertBanner(driver).shouldShowSuccess(UiText.LEAD_QUEUE_DELETED);
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(leadQueueFactory.status(q.getId()), 404, "GET /leads-queues/{id} after delete");
        page.openWithNameFilter(q.getName()).noResults().shouldBe(visible);
        softly.assertAll();
    }

    @Test(description = "Cancel on the delete confirmation keeps the lead queue")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("27247")
    public void cancelDeleteKeepsQueue() {
        TestLeadQueue q = seedQueue();
        LeadQueuesPage page = new LeadQueuesPage(driver).openWithNameFilter(q.getName());
        page.clickDeleteByName(q.getName()).clickCancel();

        SoftAssert softly = new SoftAssert();
        softly.assertEquals(leadQueueFactory.status(q.getId()), 200, "queue still present after cancel");
        page.openWithNameFilter(q.getName()).rowByName(q.getName()).shouldBe(visible);
        softly.assertAll();
    }
}
