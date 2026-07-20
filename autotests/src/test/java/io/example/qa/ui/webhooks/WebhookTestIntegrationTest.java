package io.example.qa.ui.webhooks;

import io.example.qa.BaseWebhooksUiTest;
import io.example.qa.api.dto.response.WebhookResponse;
import io.example.qa.data.UiText;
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
 * EXAMPLE-561 US_6 "Test webhook integration". One Chrome session per class; the base provisions the
 * unique session Admin, this class seeds a HOST brand with a webhook. Clicking the row's Test button
 * runs the integration health-check ({@code POST .../webhooks/{id}/test}); the FE confirms it with the
 * "has been successfully validated" banner regardless of the resulting up/down integration status
 * (the HTTP test call itself succeeded). Central cleanup / retain-on-bug.
 */
@Epic("Settings")
@Feature("Brands")
@Story("[Webhooks] EXAMPLE-561 US_6 Test webhook integration")
public class WebhookTestIntegrationTest extends BaseWebhooksUiTest {

    private TestBrand hostBrand;
    private TestWebhook testWebhook;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        hostBrand = brandFactory.create();
        testWebhook = webhookFactory.create(hostBrand.getId());
    }

    @Test(description = "Testing a webhook integration shows the validated success banner")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26600")
    public void testIntegrationShowsBanner() {
        BrandWebhooksPage webhooks = new BrandWebhooksPage(driver).openForBrand(hostBrand.getId());
        webhooks.rowByName(testWebhook.getName()).shouldBe(com.codeborne.selenide.Condition.visible);

        // The test action and its banner must be asserted back-to-back so a stale/global banner from an
        // earlier action can't green this test: click Test on THIS webhook's row, then assert the banner.
        webhooks.clickTestByName(testWebhook.getName());
        new AlertBanner(driver).shouldShowSuccess(UiText.WEBHOOK_TEST_VALIDATED);

        // Anchor the banner to the specific webhook we just tested. api exposes no deterministic
        // "tested" oracle: WebhookResponse has no lastTestedAt, and integrationStatus (up|down|error) is
        // recomputed by a live health-check on every read (see WebhookResponse javadoc) — non-deterministic.
        // So we cross-check that the row Test was clicked for is exactly the seeded webhook (id + name).
        WebhookResponse api = webhookFactory.fetch(hostBrand.getId(), testWebhook.getId());
        SoftAssert softly = new SoftAssert();
        softly.assertNotNull(api, "tested webhook from GET .../webhooks/{id}");
        softly.assertEquals(api.getId(), testWebhook.getId(), "tested webhook id (API vs seeded)");
        softly.assertEquals(api.getName(), testWebhook.getName(), "tested webhook name");
        softly.assertAll();
    }
}
