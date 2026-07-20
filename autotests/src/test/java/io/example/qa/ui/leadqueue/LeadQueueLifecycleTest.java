package io.example.qa.ui.leadqueue;

import io.example.qa.BaseLeadQueuesUiTest;
import io.example.qa.api.dto.response.LeadQueueResponse;
import io.example.qa.data.UiText;
import io.example.qa.factory.LeadQueueFactory;
import io.example.qa.modalwindow.LeadQueueFormModalWindow;
import io.example.qa.pages.AlertBanner;
import io.example.qa.pages.LeadQueuesPage;
import io.qameta.allure.AllureId;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import static com.codeborne.selenide.Condition.value;
import static com.codeborne.selenide.Condition.visible;

/**
 * EXAMPLE-959 end-to-end lifecycle: an Admin creates a lead queue through the UI, edits (renames) it, then
 * deletes it — with the API as the oracle at every step. One Chrome session per class. The queue is
 * created on the first available brand (any brand will do for the lifecycle).
 */
@Epic("Lead Queue")
@Feature("Lead Queue")
@Story("EXAMPLE-959 Lead Queues Management")
public class LeadQueueLifecycleTest extends BaseLeadQueuesUiTest {

    /** Tracks the queue's current name so a mid-flow failure still cleans up (delete removes it on success). */
    private String liveName;

    @Test(description = "E2E: Admin creates, renames, then deletes a lead queue (API oracle each step)")
    @Severity(SeverityLevel.BLOCKER)
    @AllureId("27260")
    public void createEditDeleteLifecycle() {
        // === CREATE ===
        String name = LeadQueueFactory.uniqueName();
        liveName = name;
        LeadQueuesPage page = new LeadQueuesPage(driver).openByUrl();
        LeadQueueFormModalWindow createForm = page.clickCreate();
        createForm.setName(name);
        createForm.clickAdd().tickFirstBrand().clickSave();
        createForm.clickCreate().confirmCreate();
        new AlertBanner(driver).shouldShowSuccess(UiText.LEAD_QUEUE_CREATED);
        LeadQueueResponse created = leadQueueFactory.fetchByName(name);
        SoftAssert softly = new SoftAssert();
        softly.assertNotNull(created, "created queue (API)");
        long id = created.getId();

        // === EDIT (rename) ===
        String newName = LeadQueueFactory.uniqueName();
        LeadQueueFormModalWindow editForm = page.openWithNameFilter(name).clickEditByName(name);
        editForm.nameInput().shouldHave(value(name));   // wait for the async pre-fill before editing
        editForm.setName(newName);
        editForm.clickUpdate().confirmUpdate();
        new AlertBanner(driver).shouldShowSuccess(UiText.LEAD_QUEUE_UPDATED);
        liveName = newName;
        softly.assertEquals(leadQueueFactory.fetch(id).getLeadName(), newName, "renamed (API)");

        // === DELETE ===
        page.openWithNameFilter(newName).clickDeleteByName(newName).confirmDelete();
        new AlertBanner(driver).shouldShowSuccess(UiText.LEAD_QUEUE_DELETED);
        softly.assertEquals(leadQueueFactory.status(id), 404, "gone (API 404)");
        page.openWithNameFilter(newName).noResults().shouldBe(visible);
        liveName = null;   // deleted — nothing to clean up
        softly.assertAll();
    }

    /** If the lifecycle failed before delete, remove the queue created through the UI on a green class. */
    @Override
    protected void cleanupFeatureData() {
        if (liveName != null) {
            leadQueueFactory.deleteByName(liveName);
        }
        super.cleanupFeatureData();
    }
}
