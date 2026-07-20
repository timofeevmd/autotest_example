package io.example.qa.ui.webhooks;

import io.example.qa.BaseWebhooksUiTest;
import io.example.qa.factory.WebhookFactory;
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

import static com.codeborne.selenide.CollectionCondition.size;
import static com.codeborne.selenide.Condition.exist;
import static com.codeborne.selenide.Condition.visible;

/**
 * EXAMPLE-350 US_5 "Filters webhook" — the collapsible Filters form on the Webhooks table. One Chrome
 * session per class; the base provisions the unique session Admin, this class seeds a HOST brand with
 * exactly ONE webhook so filter assertions are unambiguous (each test re-navigates, clearing the URL
 * filter state). Central cleanup / retain-on-bug.
 */
@Epic("Settings")
@Feature("Brands")
@Story("[Webhooks] EXAMPLE-350 US_5 Filters webhook")
public class WebhookFilterTest extends BaseWebhooksUiTest {

    private TestBrand hostBrand;
    private TestWebhook filterWebhook;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        hostBrand = brandFactory.create();
        filterWebhook = webhookFactory.create(hostBrand.getId());
    }

    @Test(description = "Filtering by name shows the matching webhook row")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("26597")
    public void filterByNameShowsMatch() {
        BrandWebhooksPage webhooks = new BrandWebhooksPage(driver).openForBrand(hostBrand.getId())
                .openFilters()
                .filterByName(filterWebhook.getName())
                .applyFilters();

        webhooks.rowByName(filterWebhook.getName()).shouldBe(visible);
        webhooks.rows().shouldHave(size(1));
    }

    @Test(description = "Filtering by a non-matching value shows no rows")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26598")
    public void filterNoResults() {
        BrandWebhooksPage webhooks = new BrandWebhooksPage(driver).openForBrand(hostBrand.getId())
                .openFilters()
                .filterByName("nomatch" + WebhookFactory.uniqueName())
                .applyFilters();

        // The only seeded webhook must be filtered out (robust to the exact empty-state markup).
        webhooks.rowByName(filterWebhook.getName()).shouldNot(exist);
    }

    @Test(description = "Reset clears the filter and restores the list")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26599")
    public void resetRestoresList() {
        BrandWebhooksPage webhooks = new BrandWebhooksPage(driver).openForBrand(hostBrand.getId())
                .openFilters()
                .filterByName("nomatch" + WebhookFactory.uniqueName())
                .applyFilters();
        webhooks.rowByName(filterWebhook.getName()).shouldNot(exist);

        webhooks.resetFilters();

        webhooks.rowByName(filterWebhook.getName()).shouldBe(visible);
    }
}
