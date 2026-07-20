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
 * EXAMPLE-347 US_2 "Create a webhook". One Chrome session per class; the base provisions the unique
 * session Admin, this class seeds a HOST brand and one EXISTING webhook (its name / url collide with
 * the duplicate-rejection tests). Webhooks created through the UI are removed when the host brand is
 * deleted on a green run (cascade); data is retained on failure for investigation.
 */
@Epic("Settings")
@Feature("Brands")
@Story("[Webhooks] EXAMPLE-347 US_2 Create a webhook")
public class WebhookCreateTest extends BaseWebhooksUiTest {

    private TestBrand hostBrand;
    private TestWebhook existing;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        hostBrand = brandFactory.create();
        existing = webhookFactory.create(hostBrand.getId());   // name + url + eventType=message
    }

    @Test(description = "Admin creates a webhook (happy path) — webhook matches GET .../webhooks")
    @Severity(SeverityLevel.BLOCKER)
    @AllureId("26581")
    public void adminCreatesWebhook() {
        String name = WebhookFactory.uniqueName();
        String url = WebhookFactory.uniqueUrl();

        BrandWebhooksPage webhooks = new BrandWebhooksPage(driver).openForBrand(hostBrand.getId());
        webhooks.clickAddWebhook()
                .setName(name)
                .setUrl(url)
                .selectEventType("Message")
                .clickCreate()
                .confirmCreate();

        // === Assert: success banner (the AC's success message); API returns the webhook with exactly
        //     the entered name + url (explicit anchors); the row is rendered ===
        new AlertBanner(driver).shouldShowSuccess(UiText.WEBHOOK_CREATED);
        WebhookResponse api = webhookFactory.fetchByName(hostBrand.getId(), name);
        SoftAssert softly = new SoftAssert();
        softly.assertNotNull(api, "created webhook from GET .../webhooks?name");
        softly.assertEquals(api.getName(), name, "created webhook name");
        softly.assertEquals(api.getUrl(), url, "created webhook url");
        softly.assertNotNull(api.getId(), "created webhook id");
        webhooks.rowByName(name).shouldBe(visible);
        softly.assertAll();
    }

    @Test(description = "Create is disabled until the webhook form is valid (empty form)")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26582")
    public void createDisabledOnEmptyForm() {
        BrandWebhooksPage webhooks = new BrandWebhooksPage(driver).openForBrand(hostBrand.getId());

        webhooks.clickAddWebhook().createButton().shouldBe(disabled);
    }

    @Test(description = "Cancel on the Create-webhook form closes it and creates no webhook")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26583")
    public void cancelCreatesNothing() {
        String name = WebhookFactory.uniqueName();

        BrandWebhooksPage webhooks = new BrandWebhooksPage(driver).openForBrand(hostBrand.getId());
        WebhookFormModalWindow form = webhooks.clickAddWebhook()
                .setName(name)
                .setUrl(WebhookFactory.uniqueUrl())
                .selectEventType("Message");
        form.clickCancel();

        // === Assert: nothing persisted — keyed absence on the API oracle ===
        SoftAssert softly = new SoftAssert();
        softly.assertNull(webhookFactory.fetchByName(hostBrand.getId(), name),
                "no webhook created after Cancel");
        softly.assertAll();
    }

    @Test(description = "Duplicate webhook name is rejected inline — 'Webhook name already exists'")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("26584")
    public void duplicateNameRejected() {
        BrandWebhooksPage webhooks = new BrandWebhooksPage(driver).openForBrand(hostBrand.getId());
        webhooks.clickAddWebhook()
                .setName(existing.getName())               // collide on name
                .setUrl(WebhookFactory.uniqueUrl())        // unique url so only the name conflicts
                .selectEventType("Message")
                .clickCreate()
                .confirmCreate();                           // FE pre-validates → inline conflict, form stays open

        // The confirmation closes and the still-open form shows the inline conflict — re-acquire its PO.
        WebhookFormModalWindow open = new WebhookFormModalWindow(driver);
        open.nameError().shouldBe(visible).shouldHave(text(UiText.WEBHOOK_NAME_EXISTS));
        open.title().shouldBe(visible);
    }

    @Test(description = "Duplicate webhook URL (same event type) is rejected inline — 'Webhook url already exists'")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("26585")
    public void duplicateUrlRejected() {
        BrandWebhooksPage webhooks = new BrandWebhooksPage(driver).openForBrand(hostBrand.getId());
        webhooks.clickAddWebhook()
                .setName(WebhookFactory.uniqueName())       // unique name so only the url conflicts
                .setUrl(existing.getUrl())                  // collide on url …
                .selectEventType("Message")                 // … with the SAME event type
                .clickCreate()
                .confirmCreate();

        WebhookFormModalWindow open = new WebhookFormModalWindow(driver);
        open.urlError().shouldBe(visible).shouldHave(text(UiText.WEBHOOK_URL_EXISTS));
        open.title().shouldBe(visible);
    }

    @Test(description = "Same URL with a different event type is accepted (creates a second webhook)")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26586")
    public void sameUrlDifferentEventTypeAccepted() {
        String name = WebhookFactory.uniqueName();

        BrandWebhooksPage webhooks = new BrandWebhooksPage(driver).openForBrand(hostBrand.getId());
        webhooks.clickAddWebhook()
                .setName(name)
                .setUrl(existing.getUrl())                  // same url as the seeded (message) webhook …
                .selectEventType("Comment")                 // … but a DIFFERENT event type → allowed
                .clickCreate()
                .confirmCreate();

        new AlertBanner(driver).shouldShowSuccess(UiText.WEBHOOK_CREATED);
        WebhookResponse api = webhookFactory.fetchByName(hostBrand.getId(), name);
        SoftAssert softly = new SoftAssert();
        softly.assertNotNull(api, "second webhook (same url, different event type)");
        softly.assertEquals(api.getUrl(), existing.getUrl(), "second webhook url");
        softly.assertEquals(api.getEventType(), "comment", "second webhook event type");
        softly.assertAll();
    }
}
