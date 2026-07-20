package io.example.qa.modalwindow;

import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.SelenideElement;
import io.example.qa.core.BaseModal;
import io.qameta.allure.Step;
import org.openqa.selenium.support.FindBy;

import static com.codeborne.selenide.Condition.visible;

/**
 * The {@code ConfirmationDialog} app shows before rotating a brand's API key (EXAMPLE-128
 * {@code GenerateAPIKeyDialog}): title "Generate a new API key?", a warning {@code DialogContentText}
 * ("Warning! Generating a new API key invalidates the previous one. …") and two actions — Cancel and
 * the primary "Generate".
 * <p>
 * The page itself carries a "Generate" button too, so the locators scope to the confirmation paper
 * specifically — the only open dialog carrying a {@code MuiDialogContentText}. The two action buttons
 * are resolved by POSITION inside {@code MuiDialogActions} (Cancel first, the primary last) so no
 * button text leaks into a selector. One user action per method.
 */
public class GenerateApiKeyDialogModalWindow extends BaseModal<GenerateApiKeyDialogModalWindow> {

    // The confirmation paper = the open dialog that carries a DialogContentText.
    private static final String CP =
            "//div[contains(@class,'MuiPaper-root')][.//*[contains(@class,'MuiDialogContentText-root')]]";

    @FindBy(xpath = CP + "//*[contains(@class,'MuiDialogTitle-root')]")
    private SelenideElement title;

    @FindBy(xpath = CP + "//*[contains(@class,'MuiDialogContentText-root')]")
    private SelenideElement message;

    // Cancel = first, primary "Generate" = last (ConfirmationDialog renders Cancel then Confirm).
    @FindBy(xpath = CP + "//div[contains(@class,'MuiDialogActions-root')]//button")
    private ElementsCollection actionButtons;

    public GenerateApiKeyDialogModalWindow(SelenideDriver driver) {
        super(driver);
    }

    // --- exposed elements (assertions live in the test; text is extracted there, never matched in a locator) ---

    public SelenideElement title() {
        return title;
    }

    public SelenideElement message() {
        return message;
    }

    public SelenideElement cancelButton() {
        return actionButtons.first();
    }

    public SelenideElement confirmButton() {
        return actionButtons.last();
    }

    // --- atomic actions ---

    @Step("Confirm API key generation (Generate)")
    public void confirmGenerate() {
        actionButtons.last().shouldBe(visible).click();
    }

    @Step("Cancel the API key generation")
    public void clickCancel() {
        actionButtons.first().shouldBe(visible).click();
    }
}
