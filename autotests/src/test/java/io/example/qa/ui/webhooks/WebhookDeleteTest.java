package io.example.qa.ui.webhooks;

import io.example.qa.BaseWebhooksUiTest;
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

import static com.codeborne.selenide.Condition.exist;
import static com.codeborne.selenide.Condition.visible;

/**
 * EXAMPLE-349 US_4 "Delete webhook". One Chrome session per class; the base provisions the unique session
 * Admin, this class seeds a HOST brand and two webhooks (one deleted, one kept). Deletion is verified
 * against the table (row gone) and the API oracle (keyed absence). Central cleanup / retain-on-bug.
 */
@Epic("Settings")
@Feature("Brands")
@Story("[Webhooks] EXAMPLE-349 US_4 Delete webhook")
public class WebhookDeleteTest extends BaseWebhooksUiTest {

    private TestBrand hostBrand;
    private TestWebhook deleteWebhook;
    private TestWebhook keepWebhook;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        hostBrand = brandFactory.create();
        deleteWebhook = webhookFactory.create(hostBrand.getId());
        keepWebhook = webhookFactory.create(hostBrand.getId());
    }

    @Test(description = "Admin deletes a webhook — confirmation, then removed from table and API")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("26595")
    public void adminDeletesWebhook() {
        BrandWebhooksPage webhooks = new BrandWebhooksPage(driver).openForBrand(hostBrand.getId());
        webhooks.clickDeleteByName(deleteWebhook.getName()).clickDelete();

        // === Assert: success banner; the row is gone and the API no longer returns it (keyed absence) ===
        new AlertBanner(driver).shouldShowSuccess(UiText.WEBHOOK_DELETED);
        webhooks.rowByName(deleteWebhook.getName()).shouldNot(exist);
        SoftAssert softly = new SoftAssert();
        softly.assertNull(webhookFactory.fetchByName(hostBrand.getId(), deleteWebhook.getName()),
                "deleted webhook absent from GET .../webhooks");
        softly.assertAll();
    }

    @Test(description = "Cancel in the delete confirmation keeps the webhook")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26596")
    public void cancelKeepsWebhook() {
        BrandWebhooksPage webhooks = new BrandWebhooksPage(driver).openForBrand(hostBrand.getId());
        webhooks.clickDeleteByName(keepWebhook.getName()).clickCancel();

        // === Assert: the webhook is kept — row visible and the API still returns it ===
        webhooks.rowByName(keepWebhook.getName()).shouldBe(visible);
        SoftAssert softly = new SoftAssert();
        softly.assertNotNull(webhookFactory.fetchByName(hostBrand.getId(), keepWebhook.getName()),
                "kept webhook still present");
        softly.assertAll();
    }
}
