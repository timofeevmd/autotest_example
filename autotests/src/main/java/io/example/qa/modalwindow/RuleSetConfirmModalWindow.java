package io.example.qa.modalwindow;

import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.SelenideElement;
import io.example.qa.core.BaseModal;
import io.qameta.allure.Step;
import org.openqa.selenium.support.FindBy;

import static com.codeborne.selenide.Condition.visible;

/**
 * The shared {@code ConfirmationDialog} app shows before committing a rule-set create/update
 * (EXAMPLE-1562 AC_2 / AC_3): "Create rule set" → confirm "Create", "Update rule set" → "Save". It is a
 * {@code FreeDialog} rendered ON TOP of the inline {@code RuleSetForm} (which stays mounted behind it),
 * so its primary button ("Create"/"Save") can collide with the form's own submit button. The locators
 * therefore scope to the confirmation paper specifically — the only open dialog carrying a
 * {@code MuiDialogContentText} (the form has form fields, not content text). One action per method.
 */
public class RuleSetConfirmModalWindow extends BaseModal<RuleSetConfirmModalWindow> {

    // The confirmation paper = the open dialog that has a DialogContentText (the inline form has none).
    private static final String CP =
            "//div[contains(@class,'MuiPaper-root')][.//*[contains(@class,'MuiDialogContentText-root')]]";

    @FindBy(xpath = CP + "//*[contains(@class,'MuiDialogTitle-root')]")
    private SelenideElement title;

    @FindBy(xpath = CP + "//*[contains(@class,'MuiDialogContentText-root')]")
    private SelenideElement message;

    @FindBy(xpath = CP + "//button[normalize-space()='Cancel']")
    private SelenideElement cancelButton;

    @FindBy(xpath = CP + "//button[normalize-space()='Create']")
    private SelenideElement createButton;

    @FindBy(xpath = CP + "//button[normalize-space()='Save']")
    private SelenideElement saveButton;

    public RuleSetConfirmModalWindow(SelenideDriver driver) {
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

    @Step("Confirm rule set creation")
    public void confirmCreate() {
        createButton.shouldBe(visible).click();
    }

    @Step("Confirm rule set update (Save)")
    public void confirmSave() {
        saveButton.shouldBe(visible).click();
    }

    @Step("Cancel the confirmation")
    public void clickCancel() {
        cancelButton.shouldBe(visible).click();
    }
}
