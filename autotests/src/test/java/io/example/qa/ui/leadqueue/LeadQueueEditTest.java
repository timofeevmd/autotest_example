package io.example.qa.ui.leadqueue;

import io.example.qa.BaseLeadQueuesUiTest;
import io.example.qa.data.UiText;
import io.example.qa.factory.LeadQueueFactory;
import io.example.qa.factory.model.TestBrand;
import io.example.qa.factory.model.TestLeadQueue;
import io.example.qa.modalwindow.LeadQueueFormModalWindow;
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
import static com.codeborne.selenide.Condition.value;
import static com.codeborne.selenide.Condition.visible;

/**
 * EXAMPLE-1088 "Edit Lead Queue" (AC_3). Each test seeds its own queue on a host brand via the API, then
 * edits it through the UI; the API is the oracle for what persisted. One Chrome session per class.
 */
@Epic("Lead Queue")
@Feature("Lead Queue")
@Story("EXAMPLE-1088 Lead Queue create/edit/delete")
public class LeadQueueEditTest extends BaseLeadQueuesUiTest {

    private TestBrand brand;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        brand = brandFactory.create();
    }

    private TestLeadQueue seedQueue() {
        return leadQueueFactory.createForBrand(brand.getId(), brand.getName());
    }

    @Test(description = "Edit opens the modal pre-filled with the existing lead queue name")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("27240")
    public void editPreFilledWithName() {
        TestLeadQueue q = seedQueue();
        LeadQueueFormModalWindow form = new LeadQueuesPage(driver)
                .openWithNameFilter(q.getName()).clickEditByName(q.getName());
        form.title().shouldBe(visible);
        form.nameInput().shouldHave(value(q.getName()));
    }

    @Test(description = "Admin renames a lead queue — the table and API reflect the new name")
    @Severity(SeverityLevel.BLOCKER)
    @AllureId("27241")
    public void adminRenamesLeadQueue() {
        TestLeadQueue q = seedQueue();
        String newName = LeadQueueFactory.uniqueName();

        LeadQueuesPage page = new LeadQueuesPage(driver).openWithNameFilter(q.getName());
        LeadQueueFormModalWindow form = page.clickEditByName(q.getName());
        form.nameInput().shouldHave(value(q.getName()));   // wait for the async pre-fill before editing
        form.setName(newName);
        form.clickUpdate().confirmUpdate();

        new AlertBanner(driver).shouldShowSuccess(UiText.LEAD_QUEUE_UPDATED);
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(leadQueueFactory.fetch(q.getId()).getLeadName(), newName,
                "persisted new name (GET /leads-queues/{id})");
        page.openWithNameFilter(newName).rowByName(newName).shouldBe(visible);
        softly.assertAll();
    }

    @Test(description = "The update confirmation shows the correct title and text")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("27242")
    public void updateConfirmationText() {
        TestLeadQueue q = seedQueue();
        LeadQueueFormModalWindow form = new LeadQueuesPage(driver)
                .openWithNameFilter(q.getName()).clickEditByName(q.getName());
        form.nameInput().shouldHave(value(q.getName()));
        form.setName(LeadQueueFactory.uniqueName());
        form.clickUpdate();
        form.confirmTitle().shouldBe(visible);
        form.confirmBody().shouldHave(text(UiText.CONFIRM_UPDATE_LEAD_QUEUE));
        form.cancelConfirmation();
    }

    @Test(description = "Cancel on the edit form discards the change (API unchanged)")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("27243")
    public void cancelEditDiscardsChange() {
        TestLeadQueue q = seedQueue();
        LeadQueueFormModalWindow form = new LeadQueuesPage(driver)
                .openWithNameFilter(q.getName()).clickEditByName(q.getName());
        form.nameInput().shouldHave(value(q.getName()));
        form.setName(LeadQueueFactory.uniqueName());
        form.clickCancel();
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(leadQueueFactory.fetch(q.getId()).getLeadName(), q.getName(),
                "name unchanged after cancel");
        softly.assertAll();
    }
}
