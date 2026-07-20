package io.example.qa.ui.webhooks;

import io.example.qa.BaseWebhooksUiTest;
import io.example.qa.api.dto.response.WebhookResponse;
import io.example.qa.factory.model.TestBrand;
import io.example.qa.factory.model.TestWebhook;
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

import static com.codeborne.selenide.CollectionCondition.itemWithText;
import static com.codeborne.selenide.Condition.visible;

/**
 * EXAMPLE-346 US_1 "Get a list of webhooks". One Chrome session per class; the base provisions the unique
 * session Admin, this class seeds a HOST brand and a webhook on it. Verifies the Webhooks sub-header /
 * table columns and that the seeded webhook is rendered in a row matching {@code GET .../webhooks}
 * (UI ↔ API oracle). Central cleanup / retain-on-bug.
 */
@Epic("Settings")
@Feature("Brands")
@Story("[Webhooks] EXAMPLE-346 US_1 Get a list of webhooks")
public class WebhooksListTest extends BaseWebhooksUiTest {

    private TestBrand hostBrand;
    private TestWebhook listedWebhook;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        hostBrand = brandFactory.create();
        listedWebhook = webhookFactory.create(hostBrand.getId());
    }

    @Test(description = "Webhooks sub-header shows the Add Webhook button and the table columns")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26579")
    public void subHeaderShowsControls() {
        BrandWebhooksPage webhooks = new BrandWebhooksPage(driver).openForBrand(hostBrand.getId());

        webhooks.addWebhookButton().shouldBe(visible);
        webhooks.table().shouldBe(visible);
        webhooks.columnHeaders()
                .shouldHave(itemWithText("Webhook Name"))
                .shouldHave(itemWithText("URL"))
                .shouldHave(itemWithText("Event Type"))
                .shouldHave(itemWithText("Action"));
    }

    @Test(description = "A seeded webhook is rendered in the table and matches GET .../webhooks")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("26580")
    public void seededWebhookAppearsMatchingApi() {
        BrandWebhooksPage webhooks = new BrandWebhooksPage(driver).openForBrand(hostBrand.getId());
        webhooks.rowByName(listedWebhook.getName()).shouldBe(visible);

        // === UI ↔ API oracle: the API returns exactly the seeded webhook (explicit id + name + url) ===
        WebhookResponse api = webhookFactory.fetchByName(hostBrand.getId(), listedWebhook.getName());
        SoftAssert softly = new SoftAssert();
        softly.assertNotNull(api, "webhook from GET .../webhooks?name");
        softly.assertEquals(api.getId(), listedWebhook.getId(), "webhook id (API vs seeded)");
        softly.assertEquals(api.getName(), listedWebhook.getName(), "webhook name");
        softly.assertEquals(api.getUrl(), listedWebhook.getUrl(), "webhook url");
        softly.assertAll();
    }
}
