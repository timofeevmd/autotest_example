package io.example.qa.ui.leadqueue;

import io.example.qa.BaseLeadQueuesUiTest;
import io.example.qa.api.dto.response.LeadQueueResponse;
import io.example.qa.data.UiText;
import io.example.qa.factory.LeadQueueFactory;
import io.example.qa.modalwindow.BrandNameModalWindow;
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

import java.util.ArrayList;
import java.util.List;

import static com.codeborne.selenide.Condition.disabled;
import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Condition.visible;

/**
 * EXAMPLE-1088 "Create Lead Queue" (AC_2, AC_5, validation). The happy-path queue is created through the UI
 * (form → Brand-name modal → confirmation) and removed on a green run via {@link #cleanupFeatureData()}.
 * The Brand-name modal's search is client-side over the first page of brands, so these tests select the
 * FIRST available brand (any brand will do) rather than a freshly-seeded one that may be past page 1.
 * One Chrome session per class.
 */
@Epic("Lead Queue")
@Feature("Lead Queue")
@Story("EXAMPLE-1088 Lead Queue create/edit/delete")
public class LeadQueueCreateTest extends BaseLeadQueuesUiTest {

    /** Names of queues actually created through the UI in this class — removed on a green run. */
    private final List<String> createdNames = new ArrayList<>();

    @Test(description = "Create on the page opens the Create Lead Queue modal")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("27220")
    public void createOpensModal() {
        LeadQueueFormModalWindow form = new LeadQueuesPage(driver).openByUrl().clickCreate();
        form.title().shouldBe(visible);
    }

    @Test(description = "Create button stays disabled while the required name is empty")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("27221")
    public void createDisabledUntilValid() {
        LeadQueueFormModalWindow form = new LeadQueuesPage(driver).openByUrl().clickCreate();
        // Clear any value the FR_7 draft may have pre-filled, so the empty-form state is deterministic.
        form.clearName();
        form.createButton().shouldBe(disabled);
    }

    @Test(description = "Before a brand is selected, the users/SIP tables show the choose-a-brand hint")
    @Severity(SeverityLevel.MINOR)
    @AllureId("27229")
    public void chooseBrandHintShown() {
        LeadQueueFormModalWindow form = new LeadQueuesPage(driver).openByUrl().clickCreate();
        form.chooseBrandHint().shouldBe(visible).shouldHave(text(UiText.CHOOSE_A_BRAND));
    }

    @Test(description = "Add opens the Brand name modal listing selectable brands")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("27222")
    public void addOpensBrandModal() {
        LeadQueueFormModalWindow form = new LeadQueuesPage(driver).openByUrl().clickCreate();
        BrandNameModalWindow brandModal = form.clickAdd();
        brandModal.brandRows().first().shouldBe(visible);
    }

    @Test(description = "Brand name modal search narrows the loaded list to the matching brand")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("27230")
    public void brandModalSearchFilters() {
        LeadQueueFormModalWindow form = new LeadQueuesPage(driver).openByUrl().clickCreate();
        BrandNameModalWindow brandModal = form.clickAdd();
        String firstBrand = brandModal.firstBrandName();
        brandModal.search(firstBrand);
        brandModal.brandRows().findBy(text(firstBrand)).shouldBe(visible);
    }

    @Test(description = "Brand name modal search with no match shows the empty-state message")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("27231")
    public void brandModalSearchNoResults() {
        LeadQueueFormModalWindow form = new LeadQueuesPage(driver).openByUrl().clickCreate();
        BrandNameModalWindow brandModal = form.clickAdd().search("ZZQNoSuchBrand000");
        brandModal.noResults().shouldBe(visible).shouldHave(text(UiText.NO_BRANDS_FOUND));
    }

    @Test(description = "A name longer than 64 characters shows Too long and keeps Create disabled")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("27236")
    public void nameTooLongRejected() {
        LeadQueueFormModalWindow form = new LeadQueuesPage(driver).openByUrl().clickCreate();
        form.clickAdd().tickFirstBrand().clickSave();
        form.setName("a".repeat(65));
        form.tooLongError().shouldBe(visible);
        form.createButton().shouldBe(disabled);
    }

    @Test(description = "The create confirmation shows the correct title and text")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("27226")
    public void createConfirmationText() {
        LeadQueueFormModalWindow form = new LeadQueuesPage(driver).openByUrl().clickCreate();
        form.setName(LeadQueueFactory.uniqueName());
        form.clickAdd().tickFirstBrand().clickSave();
        form.clickCreate();
        form.confirmTitle().shouldBe(visible);
        form.confirmBody().shouldHave(text(UiText.CONFIRM_CREATE_LEAD_QUEUE));
        form.cancelConfirmation();   // do not actually create in this check
    }

    @Test(description = "Cancel on the Create modal closes it without creating a queue")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("27228")
    public void cancelCreateModal() {
        String name = LeadQueueFactory.uniqueName();
        LeadQueueFormModalWindow form = new LeadQueuesPage(driver).openByUrl().clickCreate();
        form.setName(name);
        form.clickAdd().tickFirstBrand().clickSave();
        form.clickCancel();
        SoftAssert softly = new SoftAssert();
        softly.assertNull(leadQueueFactory.fetchByName(name), "no queue created after cancel");
        softly.assertAll();
    }

    @Test(description = "Admin creates a lead queue (happy path) — appears in the table, matches the API")
    @Severity(SeverityLevel.BLOCKER)
    @AllureId("27225")
    public void adminCreatesLeadQueue() {
        String name = LeadQueueFactory.uniqueName();
        createdNames.add(name);

        LeadQueuesPage page = new LeadQueuesPage(driver).openByUrl();
        LeadQueueFormModalWindow form = page.clickCreate();
        form.setName(name);
        form.clickAdd().tickFirstBrand().clickSave();
        form.clickCreate().confirmCreate();

        // === success banner (the AC's success message) + UI↔API oracle ===
        new AlertBanner(driver).shouldShowSuccess(UiText.LEAD_QUEUE_CREATED);
        LeadQueueResponse api = leadQueueFactory.fetchByName(name);
        SoftAssert softly = new SoftAssert();
        softly.assertNotNull(api, "created queue from GET /leads-queues");
        softly.assertEquals(api.getLeadName(), name, "created queue name");
        softly.assertNotNull(api.getId(), "created queue id");
        page.openWithNameFilter(name).rowByName(name).shouldBe(visible);
        softly.assertAll();
    }

    @Test(description = "Admin creates a lead queue spanning two brands (multi-brand selection)")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("27340")
    public void adminCreatesMultiBrandLeadQueue() {
        String name = LeadQueueFactory.uniqueName();
        createdNames.add(name);

        LeadQueuesPage page = new LeadQueuesPage(driver).openByUrl();
        LeadQueueFormModalWindow form = page.clickCreate();
        form.setName(name);
        // tick the first two loaded brands — any two brands compose a valid multi-brand queue
        form.clickAdd().tickFirstBrands(2).clickSave();
        form.clickCreate().confirmCreate();

        // === success banner + UI↔API oracle: the queue spans exactly two brands ===
        new AlertBanner(driver).shouldShowSuccess(UiText.LEAD_QUEUE_CREATED);
        LeadQueueResponse api = leadQueueFactory.fetchByName(name);
        SoftAssert softly = new SoftAssert();
        softly.assertNotNull(api, "created multi-brand queue from GET /leads-queues");
        softly.assertNotNull(api.getId(), "created queue id");
        softly.assertEquals(api.getBrands().size(), 2, "queue spans exactly two brands");
        page.openWithNameFilter(name).rowByName(name).shouldBe(visible);
        softly.assertAll();
    }

    /** UI-created queues are not held by leadQueueFactory — remove each on green runs only. */
    @Override
    protected void cleanupFeatureData() {
        for (String name : createdNames) {
            leadQueueFactory.deleteByName(name);
        }
        super.cleanupFeatureData();
    }
}
