package io.example.qa.pages;

import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.SelenideElement;
import io.example.qa.core.BasePage;
import io.example.qa.modalwindow.GenerateApiKeyDialogModalWindow;
import io.qameta.allure.Step;
import org.openqa.selenium.support.FindBy;

import static com.codeborne.selenide.Condition.visible;

/**
 * The Integration Settings tab of a Brand's Integrations area in app (EXAMPLE-127 / EXAMPLE-128). It
 * lives at {@code /example/{brandId}?tab=integrations&integrationsTab=Integration settings} and renders
 * a read-only "API Key" text field (showing the brand's current key) and a secondary-coloured
 * "Generate" button that opens the {@link GenerateApiKeyDialogModalWindow} confirmation. Generating a
 * key shows NO success banner by design (the FE hook sets {@code meta.successMessage:false}), so a UI
 * assertion is grounded in the API oracle ({@code GET /example/{id}/integration.api_key}) + the field's
 * own value, never a toast.
 * <p>
 * Owns only locators (@FindBy) + atomic actions. The API Key input is anchored on its {@code readonly}
 * attribute (the page's only read-only text input); the page's Generate button on its MUI
 * {@code containedSecondary} colour class (the import-section buttons are outlined / contained-primary).
 */
public class BrandIntegrationSettingsPage extends BasePage<BrandIntegrationSettingsPage> {

    // The read-only API Key text input (the page's only readonly input; import file inputs are type=file).
    @FindBy(xpath = "//input[@readonly]")
    private SelenideElement apiKeyInput;

    // The page-level Generate button — color="secondary" → MuiButton-containedSecondary
    // (import buttons are contained-primary / outlined), so this never collides with them.
    @FindBy(xpath = "//button[contains(concat(' ',normalize-space(@class),' '),' MuiButton-containedSecondary ')]")
    private SelenideElement generateButton;

    public BrandIntegrationSettingsPage(SelenideDriver driver) {
        super(driver);
    }

    // --- exposed elements (assertions live in the test) ---

    public SelenideElement apiKeyInput() {
        return apiKeyInput;
    }

    public SelenideElement generateButton() {
        return generateButton;
    }

    /** The value currently shown in the API Key field — extracted for the UI↔API oracle. */
    public String apiKeyValue() {
        return apiKeyInput.shouldBe(visible).getValue();
    }

    // --- atomic navigation ---

    @Step("Open the Integration Settings tab of brand {brandId}")
    public BrandIntegrationSettingsPage openForBrand(long brandId) {
        driver.open("/example/" + brandId + "?tab=integrations&integrationsTab=Integration%20settings");
        return this;
    }

    // --- atomic actions ---

    @Step("Click the page Generate button (opens the confirmation dialog)")
    public GenerateApiKeyDialogModalWindow clickGenerate() {
        generateButton.shouldBe(visible).click();
        return new GenerateApiKeyDialogModalWindow(driver);
    }
}
