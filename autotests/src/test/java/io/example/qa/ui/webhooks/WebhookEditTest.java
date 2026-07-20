package io.example.qa.ui.webhooks;

import io.example.qa.BaseWebhooksUiTest;
import io.example.qa.api.dto.response.WebhookResponse;
import io.example.qa.data.UiText;
import io.example.qa.factory.WebhookFactory;
import io.example.qa.factory.model.TestBrand;
import io.example.qa.factory.model.TestWebhook;
import io.example.qa.modalwindow.WebhookFormModalWindow;
import io.example.qa.pages.AlertBanner;
import io.example.qa.pages.BrandWebhooksPage;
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

/**
 * EXAMPLE-348 US_3 "Edit a webhook". One Chrome session per class; the base provisions the unique session
 * Admin, this class seeds a HOST brand and two webhooks (one edited, one whose URL the duplicate test
 * collides with). The persisted edit is verified against {@code GET .../webhooks/{id}} (UI ↔ API
 * oracle) plus the success banner. Central cleanup / retain-on-bug.
 */
@Epic("Settings")
@Feature("Brands")
@Story("[Webhooks] EXAMPLE-348 US_3 Edit a webhook")
public class WebhookEditTest extends BaseWebhooksUiTest {

    private TestBrand hostBrand;
    private TestWebhook editWebhook;
    private TestWebhook otherWebhook;
    private TestWebhook commentWebhook;
    private TestWebhook escapeWebhook;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        hostBrand = brandFactory.create();
        editWebhook = webhookFactory.create(hostBrand.getId());                 // eventType=message
        otherWebhook = webhookFactory.create(hostBrand.getId());                // eventType=message
        // A comment webhook whose URL will be edited onto the message webhook's URL (different event type).
        commentWebhook = webhookFactory.create(hostBrand.getId(),
                WebhookFactory.uniqueName(), WebhookFactory.uniqueUrl(), "comment", true);
        escapeWebhook = webhookFactory.create(hostBrand.getId());               // for the Escape-close test
    }

    @Test(description = "Admin edits a webhook URL and saves — GET .../{id} reflects the new URL")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("26591")
    public void editUrlSaves() {
        String newUrl = WebhookFactory.uniqueUrl();

        BrandWebhooksPage webhooks = new BrandWebhooksPage(driver).openForBrand(hostBrand.getId());
        webhooks.clickEditByName(editWebhook.getName())
                .setUrl(newUrl)
                .clickUpdate()
                .confirmSave();

        // === Assert: success banner + the persisted entity reflects the new url (explicit id anchor) ===
        new AlertBanner(driver).shouldShowSuccess(UiText.WEBHOOK_UPDATED);
        WebhookResponse api = webhookFactory.fetch(hostBrand.getId(), editWebhook.getId());
        SoftAssert softly = new SoftAssert();
        softly.assertNotNull(api, "edited webhook from GET .../webhooks/{id}");
        softly.assertEquals(api.getUrl(), newUrl, "edited webhook url");
        softly.assertEquals(api.getName(), editWebhook.getName(), "name unchanged on url edit");
        softly.assertAll();
    }

    @Test(description = "Update is disabled until a field changes (not dirty)")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26592")
    public void updateDisabledUntilDirty() {
        BrandWebhooksPage webhooks = new BrandWebhooksPage(driver).openForBrand(hostBrand.getId());

        webhooks.clickEditByName(otherWebhook.getName()).updateButton().shouldBe(disabled);
    }

    @Test(description = "Editing to an existing URL is rejected inline — 'Webhook url already exists'")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("26593")
    public void editToExistingUrlRejected() {
        BrandWebhooksPage webhooks = new BrandWebhooksPage(driver).openForBrand(hostBrand.getId());
        webhooks.clickEditByName(editWebhook.getName())
                .setUrl(otherWebhook.getUrl())              // collide with the other webhook's url …
                .clickUpdate()                              // … (same event type message) → conflict
                .confirmSave();

        WebhookFormModalWindow open = new WebhookFormModalWindow(driver);
        open.urlError().shouldBe(visible).shouldHave(text(UiText.WEBHOOK_URL_EXISTS));
        open.title().shouldBe(visible);
    }

    @Test(description = "Cancel on the Edit-webhook form discards the change")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26594")
    public void cancelDiscardsChange() {
        BrandWebhooksPage webhooks = new BrandWebhooksPage(driver).openForBrand(hostBrand.getId());
        webhooks.clickEditByName(otherWebhook.getName())
                .setUrl(WebhookFactory.uniqueUrl())
                .clickCancel();

        // === Assert: the change was not persisted — the URL is still the seeded value ===
        WebhookResponse api = webhookFactory.fetch(hostBrand.getId(), otherWebhook.getId());
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(api.getUrl(), otherWebhook.getUrl(), "url unchanged after Cancel");
        softly.assertAll();
    }

    @Test(description = "Editing a webhook to a URL used by a different event type is accepted")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26692")
    public void editToUrlOfDifferentEventTypeAccepted() {
        // commentWebhook (comment) takes otherWebhook's URL (message) — uniqueness is per (url, eventType),
        // so a different event type is NOT a conflict and the edit persists.
        BrandWebhooksPage webhooks = new BrandWebhooksPage(driver).openForBrand(hostBrand.getId());
        webhooks.clickEditByName(commentWebhook.getName())
                .setUrl(otherWebhook.getUrl())
                .clickUpdate()
                .confirmSave();

        new AlertBanner(driver).shouldShowSuccess(UiText.WEBHOOK_UPDATED);
        WebhookResponse api = webhookFactory.fetch(hostBrand.getId(), commentWebhook.getId());
        SoftAssert softly = new SoftAssert();
        softly.assertNotNull(api, "edited comment webhook from GET .../webhooks/{id}");
        softly.assertEquals(api.getUrl(), otherWebhook.getUrl(), "url now equals the message webhook's url");
        softly.assertEquals(api.getEventType(), "comment", "event type still comment");
        softly.assertAll();
    }

    @Test(description = "Pressing Escape on the Edit-webhook form closes it without saving")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26693")
    public void escapeClosesEditFormWithoutSaving() {
        // The WebhookFormDialog has no close (X) icon; Escape closes the MUI dialog without saving.
        BrandWebhooksPage webhooks = new BrandWebhooksPage(driver).openForBrand(hostBrand.getId());
        WebhookFormModalWindow form = webhooks.clickEditByName(escapeWebhook.getName());
        form.setUrl(WebhookFactory.uniqueUrl());
        form.dismissByEscape();

        // === Assert: the form closed and the edit was discarded — URL is still the seeded value ===
        form.title().shouldNot(visible);
        WebhookResponse api = webhookFactory.fetch(hostBrand.getId(), escapeWebhook.getId());
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(api.getUrl(), escapeWebhook.getUrl(), "url unchanged after Escape");
        softly.assertAll();
    }
}
