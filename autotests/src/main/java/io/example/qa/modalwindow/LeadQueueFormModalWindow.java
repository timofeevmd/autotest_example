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
 * The "Create Lead Queue" / "Edit Lead Queue" form modal (EXAMPLE-1088, AC_2/AC_3), opened from
 * {@link io.example.qa.pages.LeadQueuesPage#clickCreate()} /
 * {@link io.example.qa.pages.LeadQueuesPage#clickEditByName(String)}. The form has a Lead-queue-name
 * field, a Brand-name dropdown fed by the {@link BrandNameModalWindow} (opened with "Add"), the brand
 * Users / SIP-trunks tables, and Cancel + Create/Update buttons. Submitting opens a SECOND dialog — the
 * confirmation ("Create lead queue" / "Update lead queue") — whose confirm button actually persists.
 * <p>
 * Locators are scoped to each dialog's paper by its title (title-case "Create Lead Queue" for the form
 * vs sentence-case "Create lead queue" for the confirmation) so the two never collide. One user action
 * per method; assertions live in the test.
 */
public class LeadQueueFormModalWindow extends BaseModal<LeadQueueFormModalWindow> {

    private static final String FORM_P =
            "//div[contains(@class,'MuiPaper-root')]"
                    + "[.//*[contains(@class,'MuiDialogTitle-root')]"
                    + "[normalize-space()='Create Lead Queue' or normalize-space()='Edit Lead Queue']]";

    private static final String CONFIRM_P =
            "//div[contains(@class,'MuiPaper-root')]"
                    + "[.//*[contains(@class,'MuiDialogTitle-root')]"
                    + "[normalize-space()='Create lead queue' or normalize-space()='Update lead queue']]";

    // --- form ---
    @FindBy(xpath = FORM_P + "//div[contains(@class,'MuiFormControl-root')]"
            + "[.//label[contains(normalize-space(),'Lead queue name')]]//input")
    private SelenideElement nameInput;

    @FindBy(xpath = FORM_P + "//*[normalize-space()='At least 1 symbol']")
    private SelenideElement minSymbolError;

    @FindBy(xpath = FORM_P + "//*[normalize-space()='Too long']")
    private SelenideElement tooLongError;

    @FindBy(xpath = FORM_P + "//*[contains(normalize-space(),'Already exists')]")
    private SelenideElement alreadyExistsError;

    @FindBy(xpath = FORM_P + "//*[contains(normalize-space(),'At least 1 Brand must be selected')]")
    private SelenideElement brandRequiredError;

    @FindBy(xpath = FORM_P + "//*[contains(normalize-space(),'Choose a brand to select users and SIP Trunks')]")
    private SelenideElement chooseBrandHint;

    @FindBy(xpath = FORM_P + "//button[normalize-space()='Add']")
    private SelenideElement addBrandButton;

    @FindBy(xpath = FORM_P + "//button[normalize-space()='Create']")
    private SelenideElement createButton;

    @FindBy(xpath = FORM_P + "//button[normalize-space()='Update']")
    private SelenideElement updateButton;

    @FindBy(xpath = FORM_P + "//button[normalize-space()='Cancel']")
    private SelenideElement cancelButton;

    @FindBy(xpath = "//*[contains(@class,'MuiDialogTitle-root')]"
            + "[normalize-space()='Create Lead Queue' or normalize-space()='Edit Lead Queue']")
    private SelenideElement title;

    // --- confirmation (second step) ---
    @FindBy(xpath = CONFIRM_P + "//button[normalize-space()='Create']")
    private SelenideElement confirmCreateButton;

    @FindBy(xpath = CONFIRM_P + "//button[normalize-space()='Update']")
    private SelenideElement confirmUpdateButton;

    @FindBy(xpath = CONFIRM_P + "//button[normalize-space()='Cancel']")
    private SelenideElement confirmCancelButton;

    @FindBy(xpath = "//*[contains(@class,'MuiDialogTitle-root')]"
            + "[normalize-space()='Create lead queue' or normalize-space()='Update lead queue']")
    private SelenideElement confirmTitle;

    @FindBy(xpath = CONFIRM_P + "//*[contains(@class,'MuiDialogContent') or self::p]")
    private SelenideElement confirmBody;

    public LeadQueueFormModalWindow(SelenideDriver driver) {
        super(driver);
    }

    // --- exposed elements (assertions live in the test) ---
    public SelenideElement title() { return title; }
    public SelenideElement confirmTitle() { return confirmTitle; }
    public SelenideElement confirmBody() { return confirmBody; }
    public SelenideElement nameInput() { return nameInput; }
    public SelenideElement minSymbolError() { return minSymbolError; }
    public SelenideElement tooLongError() { return tooLongError; }
    public SelenideElement alreadyExistsError() { return alreadyExistsError; }
    public SelenideElement brandRequiredError() { return brandRequiredError; }
    public SelenideElement chooseBrandHint() { return chooseBrandHint; }
    public SelenideElement createButton() { return createButton; }
    public SelenideElement updateButton() { return updateButton; }

    // --- atomic actions: one user action per method ---

    @Step("Enter the Lead queue name {value}")
    public LeadQueueFormModalWindow setName(String value) {
        nameInput.shouldBe(visible).click();
        clearName();
        nameInput.sendKeys(value);
        return this;
    }

    @Step("Clear the Lead queue name field")
    public LeadQueueFormModalWindow clearName() {
        nameInput.shouldBe(visible).click();
        String current = nameInput.getValue();
        int len = current == null ? 0 : current.length();
        for (int i = 0; i < len; i++) {
            nameInput.sendKeys(Keys.BACK_SPACE);
        }
        return this;
    }

    @Step("Click Add (open the Brand name modal)")
    public BrandNameModalWindow clickAdd() {
        addBrandButton.shouldBe(visible).click();
        return new BrandNameModalWindow(driver);
    }

    @Step("Click Create (open the confirmation)")
    public LeadQueueFormModalWindow clickCreate() {
        createButton.shouldBe(enabled).click();
        return this;
    }

    @Step("Confirm the lead queue creation")
    public void confirmCreate() {
        confirmCreateButton.shouldBe(visible).click();
    }

    @Step("Click Update (open the confirmation)")
    public LeadQueueFormModalWindow clickUpdate() {
        updateButton.shouldBe(enabled).click();
        return this;
    }

    @Step("Confirm the lead queue update")
    public void confirmUpdate() {
        confirmUpdateButton.shouldBe(visible).click();
    }

    @Step("Cancel the confirmation")
    public LeadQueueFormModalWindow cancelConfirmation() {
        confirmCancelButton.shouldBe(visible).click();
        return this;
    }

    @Step("Click Cancel on the lead queue form")
    public void clickCancel() {
        cancelButton.shouldBe(visible).click();
    }
}
