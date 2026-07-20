package io.example.qa.ui.integrationsettings;

import io.example.qa.BaseIntegrationSettingsUiTest;
import io.example.qa.factory.model.TestBrand;
import io.example.qa.pages.BrandIntegrationSettingsPage;
import io.qameta.allure.AllureId;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import static com.codeborne.selenide.Condition.attribute;
import static com.codeborne.selenide.Condition.value;
import static com.codeborne.selenide.Condition.visible;

/**
 * EXAMPLE-127 US_1 "Get brand integration settings". One Chrome session per class; the base provisions the
 * unique session Admin, this class seeds a HOST brand and generates its API key so the Integration
 * Settings page shows a populated, read-only "API Key" field. The displayed key is cross-checked
 * against {@code GET /brands/{id}/integration.api_key} (the deterministic oracle). Central cleanup /
 * retain-on-bug.
 */
@Epic("Settings")
@Feature("Brands")
@Story("[Integration settings] EXAMPLE-127 US_1 Get brand integration settings")
public class IntegrationSettingsViewTest extends BaseIntegrationSettingsUiTest {

    private TestBrand hostBrand;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        // The brand is created with an API key already set by the backend (api CreateBrand),
        // so the Integration Settings page shows a populated, read-only field straight away.
        hostBrand = brandFactory.create();
    }

    @Test(description = "Admin opens Integration Settings — the API Key field and Generate button render")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("3711")
    public void opensIntegrationSettings() {
        String expectedKey = integrationFactory.fetchApiKey(hostBrand.getId());

        BrandIntegrationSettingsPage page =
                new BrandIntegrationSettingsPage(driver).openForBrand(hostBrand.getId());
        page.generateButton().shouldBe(visible);
        page.apiKeyInput().shouldBe(visible).shouldHave(value(expectedKey));

        SoftAssert softly = new SoftAssert();
        softly.assertEquals(page.apiKeyValue(), expectedKey,
                "API Key field value vs GET /brands/{id}/integration.api_key");
        softly.assertAll();
    }

    @Test(description = "The API Key field on Integration Settings is read-only")
    @Severity(SeverityLevel.MINOR)
    @AllureId("27162")
    public void apiKeyFieldIsReadOnly() {
        String expectedKey = integrationFactory.fetchApiKey(hostBrand.getId());

        BrandIntegrationSettingsPage page =
                new BrandIntegrationSettingsPage(driver).openForBrand(hostBrand.getId());
        page.apiKeyInput().shouldBe(visible).shouldHave(value(expectedKey)).shouldHave(attribute("readonly"));

        SoftAssert softly = new SoftAssert();
        softly.assertEquals(page.apiKeyValue(), expectedKey,
                "read-only API Key field still equals the API oracle");
        softly.assertAll();
    }
}
