package io.example.qa.modalwindow;

import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.SelenideElement;
import io.example.qa.core.BaseModal;
import io.qameta.allure.Step;
import org.openqa.selenium.Keys;
import org.openqa.selenium.support.FindBy;

import static com.codeborne.selenide.Condition.enabled;
import static com.codeborne.selenide.Condition.visible;

/**
 * "View user" modal window at /example/{userId} (EXAMPLE-97 read, EXAMPLE-98 edit, EXAMPLE-99 delete). The
 * change-password flow opens a separate modal — see {@link ChangePasswordModalWindow} (the
 * app component split).
 * <p>
 * Modelled as a {@link BaseModal} component, not a page: it is an MUI Paper rendered over the Users
 * page. Profile-action buttons and field inputs are scoped to the "View user" paper; confirmation
 * buttons are scoped to their own confirmation dialogs by title.
 * <p>
 * Every method performs exactly ONE user action. Multi-step flows (act + confirm) are composed in
 * the test, never bundled into a single Page Object method.
 */
public class UserProfileModalWindow extends BaseModal<UserProfileModalWindow> {

    private static final String P = "//div[contains(@class,'MuiPaper-root')][.//*[contains(normalize-space(),'View user')]]";

    @FindBy(xpath = "//*[contains(normalize-space(),'View user')]")
    private SelenideElement title;

    @FindBy(xpath = P + "//div[contains(@class,'MuiFormControl-root')][.//label[normalize-space()='First Name']]//input")
    private SelenideElement firstNameInput;

    @FindBy(xpath = P + "//div[contains(@class,'MuiFormControl-root')][.//label[normalize-space()='Last Name']]//input")
    private SelenideElement lastNameInput;

    @FindBy(xpath = P + "//div[contains(@class,'MuiFormControl-root')][.//label[normalize-space()='Email']]//input")
    private SelenideElement emailInput;

    @FindBy(xpath = P + "//button[normalize-space()='Edit']")
    private SelenideElement editButton;

    @FindBy(xpath = P + "//button[normalize-space()='Delete']")
    private SelenideElement deleteButton;

    @FindBy(xpath = P + "//button[normalize-space()='Change password']")
    private SelenideElement changePasswordButton;

    @FindBy(xpath = P + "//button[normalize-space()='Save']")
    private SelenideElement saveButton;

    @FindBy(xpath = "//*[contains(normalize-space(),'The field is mandatory')]")
    private SelenideElement mandatoryMessage;

    // confirmation dialogs (scoped by their own titles)
    @FindBy(xpath = "//div[contains(@class,'MuiPaper-root')][.//*[normalize-space()='Save Changes']]//button[normalize-space()='Save']")
    private SelenideElement confirmSaveButton;

    @FindBy(xpath = "//div[contains(@class,'MuiPaper-root')][.//*[normalize-space()='Save Changes']]//button[normalize-space()='Cancel']")
    private SelenideElement confirmSaveCancelButton;

    // Close (X) icon-button — the only button in the "View user" dialog title (app ships no
    // data-testid, so anchor on the MuiDialogTitle container instead).
    @FindBy(xpath = P + "//*[contains(@class,'MuiDialogTitle-root')]//button")
    private SelenideElement closeButton;

    @FindBy(xpath = P + "//button[normalize-space()='Cancel']")
    private SelenideElement editCancelButton;

    @FindBy(xpath = "//div[contains(@class,'MuiPaper-root')][.//*[normalize-space()='Delete User']]//button[normalize-space()='Delete']")
    private SelenideElement confirmDeleteButton;

    @FindBy(xpath = "//div[contains(@class,'MuiPaper-root')][.//*[normalize-space()='Delete User']]//button[normalize-space()='Cancel']")
    private SelenideElement cancelDeleteButton;

    public UserProfileModalWindow(SelenideDriver driver) {
        super(driver);
    }

    // --- exposed elements (assertions live in the test) ---

    public SelenideElement title() {
        return title;
    }

    public SelenideElement firstNameInput() {
        return firstNameInput;
    }

    public SelenideElement mandatoryMessage() {
        return mandatoryMessage;
    }

    public String firstNameValue() {
        return firstNameInput.shouldBe(visible).getValue();
    }

    public String lastNameValue() {
        return lastNameInput.shouldBe(visible).getValue();
    }

    public String emailValue() {
        return emailInput.shouldBe(visible).getValue();
    }

    // --- atomic actions: one user action per method ---

    @Step("Click Edit")
    public UserProfileModalWindow clickEdit() {
        editButton.shouldBe(visible).click();
        return this;
    }

    @Step("Set First Name to {value}")
    public UserProfileModalWindow setFirstName(String value) {
        // The edit field is pre-filled; Selenide setValue() does NOT clear a React-controlled input
        // (it would append), so clear deterministically with Backspace, then type.
        clearReactInput(firstNameInput);
        firstNameInput.sendKeys(value);
        return this;
    }

    @Step("Clear the First Name")
    public UserProfileModalWindow clearFirstName() {
        clearReactInput(firstNameInput);
        return this;
    }

    private static void clearReactInput(SelenideElement field) {
        field.shouldBe(enabled).click();
        String current = field.getValue();
        int length = current == null ? 0 : current.length();
        field.sendKeys(Keys.END);
        for (int i = 0; i < length; i++) {
            field.sendKeys(Keys.BACK_SPACE);
        }
    }

    @Step("Click Save")
    public UserProfileModalWindow clickSave() {
        saveButton.shouldBe(visible).click();
        return this;
    }

    @Step("Confirm Save Changes")
    public void confirmSave() {
        confirmSaveButton.shouldBe(visible).click();
    }

    @Step("Click Delete")
    public UserProfileModalWindow clickDelete() {
        deleteButton.shouldBe(visible).click();
        return this;
    }

    @Step("Confirm Delete User")
    public void confirmDelete() {
        confirmDeleteButton.shouldBe(visible).click();
    }

    @Step("Cancel the delete confirmation")
    public UserProfileModalWindow cancelDelete() {
        cancelDeleteButton.shouldBe(visible).click();
        return this;
    }

    @Step("Open the Change password dialog")
    public ChangePasswordModalWindow clickChangePassword() {
        changePasswordButton.shouldBe(visible).click();
        return new ChangePasswordModalWindow(driver);
    }

    @Step("Close the profile (X)")
    public void clickClose() {
        closeButton.shouldBe(visible).click();
    }

    @Step("Click Cancel in edit mode")
    public UserProfileModalWindow cancelEdit() {
        editCancelButton.shouldBe(visible).click();
        return this;
    }

    @Step("Cancel the Save Changes confirmation")
    public UserProfileModalWindow cancelSaveConfirmation() {
        confirmSaveCancelButton.shouldBe(visible).click();
        return this;
    }
}
