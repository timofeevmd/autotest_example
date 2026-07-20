package io.example.qa.ui.integrationsettings;

import io.example.qa.BaseIntegrationSettingsUiTest;
import io.example.qa.data.UiText;
import io.example.qa.factory.model.TestBrand;
import io.example.qa.modalwindow.GenerateApiKeyDialogModalWindow;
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

import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Condition.value;
import static com.codeborne.selenide.Condition.visible;

/**
 * EXAMPLE-128 US_2 "Generate a new API Key". One Chrome session per class; the base provisions the unique
 * session Admin, this class seeds three independent HOST brands so each test owns its own brand and
 * never depends on another test's mutation. Every brand is born with an API key (api
 * {@code CreateBrand} always generates one), so there is no keyless state to test. Generating a key
 * shows NO success banner by design ({@code meta.successMessage:false}), so every assertion is grounded
 * in the API oracle ({@code GET /brands/{id}/integration.api_key}) + the field's value. Central cleanup
 * / retain-on-bug.
 */
@Epic("Settings")
@Feature("Brands")
@Story("[Integration settings] EXAMPLE-128 US_2 Generate a new API Key")
public class GenerateApiKeyTest extends BaseIntegrationSettingsUiTest {

    private TestBrand brandRotate;
    private TestBrand brandDialog;
    private TestBrand brandCancel;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        // Each brand is created with an API key already set by the backend — no generate needed here.
        brandRotate = brandFactory.create();
        brandDialog = brandFactory.create();
        brandCancel = brandFactory.create();
    }

    @Test(description = "Confirm Generate rotates the API key — new key shown, old one invalidated")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("7737")
    public void confirmGeneratesNewKey() {
        long brandId = brandRotate.getId();
        String oldKey = integrationFactory.fetchApiKey(brandId);

        BrandIntegrationSettingsPage page =
                new BrandIntegrationSettingsPage(driver).openForBrand(brandId);
        page.apiKeyInput().shouldBe(visible).shouldHave(value(oldKey));

        page.clickGenerate().confirmGenerate();
        // Wait for the key to be rotated and re-rendered (no toast is shown for this action).
        page.apiKeyInput().shouldNotHave(value(oldKey));

        String newKeyOnPage = page.apiKeyValue();
        String newKeyInApi = integrationFactory.fetchApiKey(brandId);
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(newKeyOnPage, newKeyInApi, "rotated key: field value vs API oracle");
        softly.assertNotEquals(newKeyOnPage, oldKey, "rotated key differs from the old one (old invalidated)");
        softly.assertAll();
    }

    @Test(description = "Generate opens the confirmation window with the warning text and Generate/Cancel")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("27163")
    public void generateOpensConfirmationDialog() {
        BrandIntegrationSettingsPage page =
                new BrandIntegrationSettingsPage(driver).openForBrand(brandDialog.getId());

        GenerateApiKeyDialogModalWindow dialog = page.clickGenerate();
        dialog.title().shouldBe(visible).shouldHave(text(UiText.API_KEY_DIALOG_TITLE));
        dialog.message().shouldHave(text(UiText.API_KEY_DIALOG_WARNING));
        dialog.confirmButton().shouldBe(visible);
        dialog.cancelButton().shouldBe(visible);

        // Leave the brand untouched.
        dialog.clickCancel();
    }

    @Test(description = "Cancel on the confirmation window leaves the API key unchanged")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("27164")
    public void cancelLeavesKeyUnchanged() {
        long brandId = brandCancel.getId();
        String oldKey = integrationFactory.fetchApiKey(brandId);

        BrandIntegrationSettingsPage page =
                new BrandIntegrationSettingsPage(driver).openForBrand(brandId);
        page.apiKeyInput().shouldBe(visible).shouldHave(value(oldKey));

        page.clickGenerate().clickCancel();

        page.apiKeyInput().shouldHave(value(oldKey));
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(integrationFactory.fetchApiKey(brandId), oldKey,
                "Cancel must not generate a new key — API key unchanged");
        softly.assertAll();
    }
}
