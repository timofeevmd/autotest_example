package io.example.qa.modalwindow;

import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.SelenideElement;
import io.example.qa.core.BaseModal;
import io.example.qa.pages.BrandsPage;
import io.qameta.allure.Step;
import org.openqa.selenium.Keys;
import org.openqa.selenium.support.FindBy;

import static com.codeborne.selenide.Condition.enabled;
import static com.codeborne.selenide.Condition.visible;

/**
 * The "Create brand" / "Edit brand" modal (EXAMPLE-112 / EXAMPLE-125), opened from
 * {@link BrandsPage#clickAddBrand()} or {@link BrandsPage#clickEditByName(String)}. Both render the
 * same {@code BrandFormDialog} (a single "Brand Name" field with a tooltip, a Cancel button and a
 * Create/Save button); the only difference is the title and the primary button label, so one Page
 * Object covers both. Locators are scoped to the dialog paper so they never collide with the page.
 * <p>
 * Every method performs exactly ONE user action — fill the name, then click Create/Save/Cancel are
 * composed in the test, not bundled here.
 */
public class BrandFormModalWindow extends BaseModal<BrandFormModalWindow> {

    private static final String P =
            "//div[contains(@class,'MuiPaper-root')]"
                    + "[.//*[normalize-space()='Create brand' or normalize-space()='Edit brand']]";

    @FindBy(xpath = P + "//input")
    private SelenideElement nameInput;

    @FindBy(xpath = P + "//p[contains(@class,'MuiFormHelperText-root')]")
    private SelenideElement nameError;

    @FindBy(xpath = P + "//button[normalize-space()='Create']")
    private SelenideElement createButton;

    @FindBy(xpath = P + "//button[normalize-space()='Save']")
    private SelenideElement saveButton;

    @FindBy(xpath = P + "//button[normalize-space()='Cancel']")
    private SelenideElement cancelButton;

    @FindBy(xpath = "//*[contains(@class,'MuiDialogTitle-root')]"
            + "[normalize-space()='Create brand' or normalize-space()='Edit brand']")
    private SelenideElement title;

    public BrandFormModalWindow(SelenideDriver driver) {
        super(driver);
    }

    // --- exposed elements (assertions live in the test) ---

    public SelenideElement title() {
        return title;
    }

    public SelenideElement nameInput() {
        return nameInput;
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
     * Replace the Brand Name field's content with {@code value}. The existing text is cleared with
     * Backspace-by-length (Selenide {@code setValue("")} does not clear a controlled MUI/React input's
     * state), then {@code value} is typed so react-hook-form's onChange validation fires per keystroke.
     */
    @Step("Enter the Brand Name {value}")
    public BrandFormModalWindow setName(String value) {
        nameInput.shouldBe(visible).click();
        String current = nameInput.getValue();
        int len = current == null ? 0 : current.length();
        for (int i = 0; i < len; i++) {
            nameInput.sendKeys(Keys.BACK_SPACE);
        }
        nameInput.sendKeys(value);
        return this;
    }

    @Step("Clear the Brand Name field")
    public BrandFormModalWindow clearName() {
        nameInput.shouldBe(visible).click();
        String current = nameInput.getValue();
        int len = current == null ? 0 : current.length();
        for (int i = 0; i < len; i++) {
            nameInput.sendKeys(Keys.BACK_SPACE);
        }
        return this;
    }

    @Step("Click Create")
    public BrandFormModalWindow clickCreate() {
        createButton.shouldBe(enabled).click();
        return this;
    }

    @Step("Click Save")
    public BrandFormModalWindow clickSave() {
        saveButton.shouldBe(enabled).click();
        return this;
    }

    @Step("Click Cancel on the brand form")
    public void clickCancel() {
        cancelButton.shouldBe(visible).click();
    }
}
