package io.example.qa.modalwindow;

import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.SelenideElement;
import io.example.qa.core.BaseModal;
import io.example.qa.pages.StatusesPage;
import io.qameta.allure.Step;
import org.openqa.selenium.Keys;
import org.openqa.selenium.support.FindBy;

import static com.codeborne.selenide.Condition.enabled;
import static com.codeborne.selenide.Condition.visible;

/**
 * The "Create Status" / "Edit Status" form modal (EXAMPLE-390 AC_2/AC_3), opened from
 * {@link StatusesPage#clickAddStatus()} / {@link StatusesPage#clickEditByName(String)}. The form has
 * a Status-Name field (a colour picker defaulting to a valid preset) and Cancel + Create/Save
 * buttons. Submitting opens a SECOND dialog — the confirmation ("Create status?" / "Update status?")
 * — whose confirm button (Create/Save) actually persists. Both flows are composed in the test.
 * <p>
 * Locators are scoped to each dialog's paper by its title, so the form's "Create" button and the
 * confirmation's "Create" button never collide. The name validation message is the absolutely
 * positioned caption the front-end renders (not an MUI helperText). One user action per method.
 */
public class StatusFormModalWindow extends BaseModal<StatusFormModalWindow> {

    private static final String FORM_P =
            "//div[contains(@class,'MuiPaper-root')]"
                    + "[.//*[normalize-space()='Create Status' or normalize-space()='Edit Status']]";

    private static final String CONFIRM_P =
            "//div[contains(@class,'MuiPaper-root')]"
                    + "[.//*[normalize-space()='Create status?' or normalize-space()='Update status?']]";

    @FindBy(xpath = FORM_P + "//input")
    private SelenideElement nameInput;

    @FindBy(xpath = FORM_P + "//span[contains(@class,'MuiTypography-caption')]")
    private SelenideElement nameError;

    @FindBy(xpath = FORM_P + "//button[normalize-space()='Create']")
    private SelenideElement createButton;

    @FindBy(xpath = FORM_P + "//button[normalize-space()='Save']")
    private SelenideElement saveButton;

    @FindBy(xpath = FORM_P + "//button[normalize-space()='Cancel']")
    private SelenideElement cancelButton;

    @FindBy(xpath = "//*[contains(@class,'MuiDialogTitle-root')]"
            + "[normalize-space()='Create Status' or normalize-space()='Edit Status']")
    private SelenideElement title;

    // --- confirmation dialog (second step) ---
    @FindBy(xpath = CONFIRM_P + "//button[normalize-space()='Create']")
    private SelenideElement confirmCreateButton;

    @FindBy(xpath = CONFIRM_P + "//button[normalize-space()='Save']")
    private SelenideElement confirmSaveButton;

    @FindBy(xpath = CONFIRM_P + "//button[normalize-space()='Cancel']")
    private SelenideElement confirmCancelButton;

    @FindBy(xpath = "//*[contains(@class,'MuiDialogTitle-root')]"
            + "[normalize-space()='Create status?' or normalize-space()='Update status?']")
    private SelenideElement confirmTitle;

    public StatusFormModalWindow(SelenideDriver driver) {
        super(driver);
    }

    // --- exposed elements (assertions live in the test) ---

    public SelenideElement title() {
        return title;
    }

    public SelenideElement confirmTitle() {
        return confirmTitle;
    }

    public SelenideElement nameError() {
        return nameError;
    }

    public SelenideElement createButton() {
        return createButton;
    }

    public SelenideElement saveButton() {
        return saveButton;
    }

    // --- atomic actions: one user action per method ---

    /**
     * Replace the Status-Name field content with {@code value}. Existing text is cleared with
     * Backspace-by-length, then {@code value} is typed so onChange validation fires per keystroke.
     */
    @Step("Enter the Status Name {value}")
    public StatusFormModalWindow setName(String value) {
        nameInput.shouldBe(visible).click();
        String current = nameInput.getValue();
        int len = current == null ? 0 : current.length();
        for (int i = 0; i < len; i++) {
            nameInput.sendKeys(Keys.BACK_SPACE);
        }
        nameInput.sendKeys(value);
        return this;
    }

    @Step("Clear the Status Name field")
    public StatusFormModalWindow clearName() {
        nameInput.shouldBe(visible).click();
        String current = nameInput.getValue();
        int len = current == null ? 0 : current.length();
        for (int i = 0; i < len; i++) {
            nameInput.sendKeys(Keys.BACK_SPACE);
        }
        return this;
    }

    @Step("Click Create (open the confirmation)")
    public StatusFormModalWindow clickCreate() {
        createButton.shouldBe(enabled).click();
        return this;
    }

    @Step("Confirm the status creation")
    public void confirmCreate() {
        confirmCreateButton.shouldBe(visible).click();
    }

    @Step("Click Save (open the confirmation)")
    public StatusFormModalWindow clickSave() {
        saveButton.shouldBe(enabled).click();
        return this;
    }

    @Step("Confirm the status update")
    public void confirmSave() {
        confirmSaveButton.shouldBe(visible).click();
    }

    @Step("Click Cancel on the status form")
    public void clickCancel() {
        cancelButton.shouldBe(visible).click();
    }

    @Step("Cancel the confirmation")
    public StatusFormModalWindow cancelConfirmation() {
        confirmCancelButton.shouldBe(visible).click();
        return this;
    }
}
