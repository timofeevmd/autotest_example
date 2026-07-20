package io.example.qa.modalwindow;

import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.SelenideElement;
import io.example.qa.core.BaseModal;
import io.qameta.allure.Step;
import org.openqa.selenium.support.FindBy;

import static com.codeborne.selenide.Condition.visible;

/**
 * The shared {@code ConfirmationDialog} that app shows before committing a webhook action
 * (EXAMPLE-347 / EXAMPLE-348 / EXAMPLE-582): "Create a webhook?" → confirm "Create", "Update the webhook?" →
 * "Save", and the on/off toggle "Turn the webhook on/off?" → "Turn on" / "Turn off".
 * <p>
 * It is rendered ON TOP of the webhook form (which stays mounted behind it), so its primary button
 * ("Create"/"Save"/"Turn …") can collide with the form's own button. The locators therefore scope to
 * the confirmation paper specifically — the only open dialog carrying a {@code MuiDialogContentText}
 * (the form has form fields, not content text). One user action per method.
 */
public class WebhookConfirmModalWindow extends BaseModal<WebhookConfirmModalWindow> {

    // The confirmation paper = the open dialog that has a DialogContentText (the form dialog has none).
    private static final String CP =
            "//div[contains(@class,'MuiPaper-root')][.//*[contains(@class,'MuiDialogContentText-root')]]";

    @FindBy(xpath = CP + "//*[contains(@class,'MuiDialogTitle-root')]")
    private SelenideElement title;

    @FindBy(xpath = CP + "//*[contains(@class,'MuiDialogContentText-root')]")
    private SelenideElement message;

    @FindBy(xpath = CP + "//button[normalize-space()='Cancel']")
    private SelenideElement cancelButton;

    // The confirmation's primary button — one of these labels depending on the action being confirmed.
    @FindBy(xpath = CP + "//button[normalize-space()='Create']")
    private SelenideElement createButton;

    @FindBy(xpath = CP + "//button[normalize-space()='Save']")
    private SelenideElement saveButton;

    @FindBy(xpath = CP + "//button[normalize-space()='Turn off']")
    private SelenideElement turnOffButton;

    @FindBy(xpath = CP + "//button[normalize-space()='Turn on']")
    private SelenideElement turnOnButton;

    public WebhookConfirmModalWindow(SelenideDriver driver) {
        super(driver);
    }

    // --- exposed elements (assertions live in the test) ---

    public SelenideElement title() {
        return title;
    }

    public SelenideElement message() {
        return message;
    }

    // --- atomic actions ---

    @Step("Confirm webhook creation")
    public void confirmCreate() {
        createButton.shouldBe(visible).click();
    }

    @Step("Confirm webhook changes (Save)")
    public void confirmSave() {
        saveButton.shouldBe(visible).click();
    }

    @Step("Confirm turning the webhook off")
    public void confirmTurnOff() {
        turnOffButton.shouldBe(visible).click();
    }

    @Step("Confirm turning the webhook on")
    public void confirmTurnOn() {
        turnOnButton.shouldBe(visible).click();
    }

    @Step("Cancel the confirmation")
    public void clickCancel() {
        cancelButton.shouldBe(visible).click();
    }
}
