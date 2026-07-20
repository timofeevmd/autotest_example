package io.example.qa.modalwindow;

import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.SelenideElement;
import io.example.qa.core.BaseModal;
import io.example.qa.pages.UsersPage;
import io.qameta.allure.Step;
import org.openqa.selenium.Keys;
import org.openqa.selenium.support.FindBy;

import static com.codeborne.selenide.Condition.enabled;
import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Condition.visible;

/**
 * "Create user" modal window (EXAMPLE-96 US_2). Opened from the {@link UsersPage#addUserButton()}.
 * Locators are scoped to the Create-user dialog paper so they never collide with the page filter
 * or the confirmation dialog (which also has a "Create" button).
 * <p>
 * Modelled as a {@link BaseModal} component. Every method performs exactly ONE user action — the
 * form fill and the "create + confirm" flow are composed in the test, not bundled here.
 */
public class AddUserModalWindow extends BaseModal<AddUserModalWindow> {

    private static final String P = "//div[contains(@class,'MuiPaper-root')][.//*[normalize-space()='Create user']]";

    @FindBy(xpath = P + "//div[contains(@class,'MuiFormControl-root')][.//label[normalize-space()='First Name']]//input")
    private SelenideElement firstNameInput;

    @FindBy(xpath = P + "//div[contains(@class,'MuiFormControl-root')][.//label[normalize-space()='Last Name']]//input")
    private SelenideElement lastNameInput;

    @FindBy(xpath = P + "//div[contains(@class,'MuiFormControl-root')][.//label[normalize-space()='Email']]//input")
    private SelenideElement emailInput;

    @FindBy(xpath = P + "//div[contains(@class,'MuiFormControl-root')][.//label[normalize-space()='Password']]//input")
    private SelenideElement passwordInput;

    @FindBy(xpath = P + "//div[@role='combobox']")
    private SelenideElement roleSelect;

    @FindBy(xpath = P + "//button[normalize-space()='Create']")
    private SelenideElement createButton;

    @FindBy(xpath = P + "//button[normalize-space()='Cancel']")
    private SelenideElement cancelButton;

    @FindBy(xpath = "//li[@role='option']")
    private ElementsCollection roleOptions;

    @FindBy(xpath = "//*[contains(normalize-space(),'The user already exists')]")
    private SelenideElement emailExistsMessage;

    @FindBy(xpath = "//div[contains(@class,'MuiPaper-root')][.//*[normalize-space()='Confirm User Creation']]//button[normalize-space()='Create']")
    private SelenideElement confirmCreateButton;

    @FindBy(xpath = "//div[contains(@class,'MuiPaper-root')][.//*[normalize-space()='Confirm User Creation']]//button[normalize-space()='Cancel']")
    private SelenideElement confirmCreateCancelButton;

    @FindBy(xpath = "//*[contains(@class,'MuiDialogTitle-root')][normalize-space()='Create user']")
    private SelenideElement title;

    // --- per-field validation messages (MUI helperText under each field) ---
    @FindBy(xpath = P + "//div[contains(@class,'MuiFormControl-root')][.//label[normalize-space()='First Name']]//p[contains(@class,'MuiFormHelperText-root')]")
    private SelenideElement firstNameError;

    @FindBy(xpath = P + "//div[contains(@class,'MuiFormControl-root')][.//label[normalize-space()='Last Name']]//p[contains(@class,'MuiFormHelperText-root')]")
    private SelenideElement lastNameError;

    @FindBy(xpath = P + "//div[contains(@class,'MuiFormControl-root')][.//label[normalize-space()='Email']]//p[contains(@class,'MuiFormHelperText-root')]")
    private SelenideElement emailError;

    @FindBy(xpath = P + "//div[contains(@class,'MuiFormControl-root')][.//label[normalize-space()='Password']]//p[contains(@class,'MuiFormHelperText-root')]")
    private SelenideElement passwordError;

    public AddUserModalWindow(SelenideDriver driver) {
        super(driver);
    }

    // --- exposed elements (assertions live in the test) ---

    public SelenideElement createButton() {
        return createButton;
    }

    public SelenideElement emailExistsMessage() {
        return emailExistsMessage;
    }

    public SelenideElement title() {
        return title;
    }

    public SelenideElement firstNameError() {
        return firstNameError;
    }

    public SelenideElement lastNameError() {
        return lastNameError;
    }

    public SelenideElement emailError() {
        return emailError;
    }

    public SelenideElement passwordError() {
        return passwordError;
    }

    // --- atomic actions: one user action per method ---

    @Step("Enter the First Name {value}")
    public AddUserModalWindow setFirstName(String value) {
        firstNameInput.shouldBe(visible).setValue(value);
        return this;
    }

    @Step("Enter the Last Name {value}")
    public AddUserModalWindow setLastName(String value) {
        lastNameInput.shouldBe(visible).setValue(value);
        return this;
    }

    @Step("Enter the Email {value}")
    public AddUserModalWindow setEmail(String value) {
        emailInput.shouldBe(visible).setValue(value);
        return this;
    }

    @Step("Enter the Password")
    public AddUserModalWindow setPassword(String value) {
        passwordInput.shouldBe(visible).setValue(value);
        return this;
    }

    @Step("Press Backspace in the First Name field")
    public AddUserModalWindow backspaceFirstName() {
        // Single-char delete that reliably fires React's onChange (Selenide setValue("") does not
        // clear a controlled MUI input's React state).
        firstNameInput.shouldBe(visible).sendKeys(Keys.BACK_SPACE);
        return this;
    }

    @Step("Press Backspace in the Last Name field")
    public AddUserModalWindow backspaceLastName() {
        lastNameInput.shouldBe(visible).sendKeys(Keys.BACK_SPACE);
        return this;
    }

    @Step("Select role {role}")
    public AddUserModalWindow selectRole(String role) {
        roleSelect.shouldBe(visible).click();
        roleOptions.findBy(text(role)).shouldBe(visible).click();
        return this;
    }

    @Step("Click Create")
    public AddUserModalWindow clickCreate() {
        createButton.shouldBe(enabled).click();
        return this;
    }

    @Step("Confirm User Creation")
    public void confirmCreate() {
        confirmCreateButton.shouldBe(visible).click();
    }

    @Step("Click Cancel on the create-user form")
    public void clickCancel() {
        cancelButton.shouldBe(visible).click();
    }

    @Step("Cancel the User Creation confirmation")
    public AddUserModalWindow cancelConfirmation() {
        confirmCreateCancelButton.shouldBe(visible).click();
        return this;
    }
}
