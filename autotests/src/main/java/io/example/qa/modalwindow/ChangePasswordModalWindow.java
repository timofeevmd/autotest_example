package io.example.qa.modalwindow;

import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.SelenideElement;
import io.example.qa.core.BaseModal;
import io.qameta.allure.Step;
import org.openqa.selenium.support.FindBy;

import static com.codeborne.selenide.Condition.visible;

/**
 * "Change password" modal window (EXAMPLE-113), opened from
 * {@link UserProfileModalWindow#clickChangePassword()}. Mirrors the app
 * {@code ChangePasswordDialog} component, which is a modal separate from the user-profile dialog.
 * Confirming the new password pops a nested "Confirm the new password" dialog.
 * <p>
 * Scoped by the unique "New password" label (the bare "Change password" text also matches the
 * profile's Change-password BUTTON). One user action per method.
 */
public class ChangePasswordModalWindow extends BaseModal<ChangePasswordModalWindow> {

    @FindBy(xpath = "//div[contains(@class,'MuiFormControl-root')][.//label[normalize-space()='New password']]//input")
    private SelenideElement newPasswordInput;

    @FindBy(xpath = "//div[contains(@class,'MuiFormControl-root')][.//label[normalize-space()='Confirm password']]//input")
    private SelenideElement confirmPasswordInput;

    @FindBy(xpath = "//div[contains(@class,'MuiPaper-root')][.//label[normalize-space()='New password']]//button[normalize-space()='Save']")
    private SelenideElement saveButton;

    @FindBy(xpath = "//div[contains(@class,'MuiPaper-root')][.//*[normalize-space()='Confirm the new password']]//button[normalize-space()='Confirm']")
    private SelenideElement confirmButton;

    // Cancel of the change-password modal (scoped by its New password label) and of the nested confirmation.
    @FindBy(xpath = "//div[contains(@class,'MuiPaper-root')][.//label[normalize-space()='New password']]//button[normalize-space()='Cancel']")
    private SelenideElement cancelButton;

    @FindBy(xpath = "//div[contains(@class,'MuiPaper-root')][.//*[normalize-space()='Confirm the new password']]//button[normalize-space()='Cancel']")
    private SelenideElement confirmCancelButton;

    @FindBy(xpath = "//*[contains(normalize-space(),\"don't match\")]")
    private SelenideElement mismatchMessage;

    // password-policy validation message (MUI helperText under the New password field)
    @FindBy(xpath = "//div[contains(@class,'MuiFormControl-root')][.//label[normalize-space()='New password']]//p[contains(@class,'MuiFormHelperText-root')]")
    private SelenideElement newPasswordError;

    public ChangePasswordModalWindow(SelenideDriver driver) {
        super(driver);
    }

    // --- exposed elements (assertions live in the test) ---

    public SelenideElement saveButton() {
        return saveButton;
    }

    public SelenideElement mismatchMessage() {
        return mismatchMessage;
    }

    public SelenideElement newPasswordError() {
        return newPasswordError;
    }

    /** New password input — used to assert the modal is open / closed. */
    public SelenideElement newPasswordInput() {
        return newPasswordInput;
    }

    // --- atomic actions: one user action per method ---

    @Step("Enter the new password")
    public ChangePasswordModalWindow setNewPassword(String value) {
        newPasswordInput.shouldBe(visible).setValue(value);
        return this;
    }

    @Step("Enter the confirmation password")
    public ChangePasswordModalWindow setConfirmPassword(String value) {
        confirmPasswordInput.shouldBe(visible).setValue(value);
        return this;
    }

    @Step("Click Save")
    public ChangePasswordModalWindow clickSave() {
        saveButton.shouldBe(visible).click();
        return this;
    }

    @Step("Confirm the new password")
    public void confirm() {
        confirmButton.shouldBe(visible).click();
    }

    @Step("Click Cancel on the change-password modal")
    public void clickCancel() {
        cancelButton.shouldBe(visible).click();
    }

    @Step("Cancel the change-password confirmation")
    public ChangePasswordModalWindow cancelConfirmation() {
        confirmCancelButton.shouldBe(visible).click();
        return this;
    }
}
