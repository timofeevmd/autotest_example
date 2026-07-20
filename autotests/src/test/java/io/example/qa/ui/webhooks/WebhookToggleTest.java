package io.example.qa.ui.webhooks;

import io.example.qa.BaseWebhooksUiTest;
import io.example.qa.api.dto.response.WebhookResponse;
import io.example.qa.data.UiText;
import io.example.qa.factory.WebhookFactory;
import io.example.qa.factory.model.TestBrand;
import io.example.qa.factory.model.TestWebhook;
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

/**
 * EXAMPLE-582 US_7 "Turn the webhook on/off". One Chrome session per class; the base provisions the unique
 * session Admin, this class seeds a HOST brand with an enabled and a disabled webhook. The On/Off
 * switch opens a confirmation ("Turn the webhook on/off?"); after confirming, the new state is
 * verified against {@code GET .../webhooks/{id}} ({@code enabled}, the deterministic oracle — note the
 * read also recomputes {@code integrationStatus}, so the assertion keys on {@code enabled}) plus the
 * success banner. Central cleanup / retain-on-bug.
 */
@Epic("Settings")
@Feature("Brands")
@Story("[Webhooks] EXAMPLE-582 US_7 Turn the webhook on/off")
public class WebhookToggleTest extends BaseWebhooksUiTest {

    private TestBrand hostBrand;
    private TestWebhook enabledWebhook;
    private TestWebhook disabledWebhook;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        hostBrand = brandFactory.create();
        enabledWebhook = webhookFactory.create(hostBrand.getId(),
                WebhookFactory.uniqueName(), WebhookFactory.uniqueUrl(),
                WebhookFactory.DEFAULT_EVENT_TYPE, true);
        disabledWebhook = webhookFactory.create(hostBrand.getId(),
                WebhookFactory.uniqueName(), WebhookFactory.uniqueUrl(),
                WebhookFactory.DEFAULT_EVENT_TYPE, false);
    }

    @Test(description = "Turning a webhook off — confirmation, then enabled=false in the API")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("26601")
    public void turnWebhookOff() {
        BrandWebhooksPage webhooks = new BrandWebhooksPage(driver).openForBrand(hostBrand.getId());
        webhooks.clickToggleByName(enabledWebhook.getName()).confirmTurnOff();

        new AlertBanner(driver).shouldShowSuccess(UiText.WEBHOOK_UPDATED);
        WebhookResponse api = webhookFactory.fetch(hostBrand.getId(), enabledWebhook.getId());
        SoftAssert softly = new SoftAssert();
        softly.assertFalse(api.isEnabled(), "webhook enabled after Turn off");
        softly.assertAll();
    }

    @Test(description = "Turning a webhook on — confirmation, then enabled=true in the API")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("26602")
    public void turnWebhookOn() {
        BrandWebhooksPage webhooks = new BrandWebhooksPage(driver).openForBrand(hostBrand.getId());
        webhooks.clickToggleByName(disabledWebhook.getName()).confirmTurnOn();

        new AlertBanner(driver).shouldShowSuccess(UiText.WEBHOOK_UPDATED);
        WebhookResponse api = webhookFactory.fetch(hostBrand.getId(), disabledWebhook.getId());
        SoftAssert softly = new SoftAssert();
        softly.assertTrue(api.isEnabled(), "webhook enabled after Turn on");
        softly.assertAll();
    }
}
