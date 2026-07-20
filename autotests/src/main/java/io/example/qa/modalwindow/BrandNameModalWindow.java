package io.example.qa.modalwindow;

import com.codeborne.selenide.Condition;
import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.SelenideElement;
import io.example.qa.core.BaseModal;
import io.qameta.allure.Step;
import org.openqa.selenium.support.FindBy;

import static com.codeborne.selenide.CollectionCondition.sizeGreaterThan;
import static com.codeborne.selenide.Condition.visible;
import static com.codeborne.selenide.Selectors.byXpath;

/**
 * The "Brand name" picker modal (EXAMPLE-959 AC_5), opened from the Create/Edit Lead Queue form's "Add"
 * button. Renders an MUI {@code <Table>} of the Admin's brands — each row a clickable {@code <tr>} with
 * a checkbox cell and the brand-name cell — plus a search input, a header select-all checkbox, and
 * Save / Cancel. The search is CLIENT-SIDE over the currently-loaded (infinite-scroll) brands; a
 * non-matching query shows "No brands found".
 * <p>
 * A brand row is ticked by clicking the row (its {@code onClick} toggles selection). Locators are scoped
 * to the modal's paper by its "Brand name" dialog title so they never collide with the form behind it,
 * or with the page's "Brand name" filter field.
 */
public class BrandNameModalWindow extends BaseModal<BrandNameModalWindow> {

    private static final String MODAL_P =
            "//div[contains(@class,'MuiPaper-root')]"
                    + "[.//*[contains(@class,'MuiDialogTitle-root')][normalize-space()='Brand name']]";

    // Sanctioned row-relative selectors (declared once), descended from a @FindBy-located brand row.
    private static final String CHECKBOX_IN_ROW = ".//input[@type='checkbox']";
    private static final String NAME_CELL_IN_ROW = ".//td[2]";

    @FindBy(xpath = MODAL_P + "//input[@type='text' or @type='search' or not(@type)]")
    private SelenideElement searchInput;

    // Only real brand rows carry a checkbox (the loading/empty rows do not).
    @FindBy(xpath = MODAL_P + "//table//tbody/tr[.//input[@type='checkbox']]")
    private ElementsCollection brandRows;

    @FindBy(xpath = MODAL_P + "//table//thead//input[@type='checkbox']")
    private SelenideElement selectAllCheckbox;

    @FindBy(xpath = MODAL_P + "//button[normalize-space()='Save']")
    private SelenideElement saveButton;

    @FindBy(xpath = MODAL_P + "//button[normalize-space()='Cancel']")
    private SelenideElement cancelButton;

    @FindBy(xpath = MODAL_P + "//*[contains(normalize-space(),'No brands found')]")
    private SelenideElement noResultsMessage;

    public BrandNameModalWindow(SelenideDriver driver) {
        super(driver);
    }

    public SelenideElement noResults() {
        return noResultsMessage;
    }

    public ElementsCollection brandRows() {
        return brandRows;
    }

    public SelenideElement selectAllCheckbox() {
        return selectAllCheckbox;
    }

    /** The brand name shown in the first loaded brand row (the row's second cell). */
    public String firstBrandName() {
        return brandRows.shouldHave(sizeGreaterThan(0)).first().$(byXpath(NAME_CELL_IN_ROW)).getText().trim();
    }

    private SelenideElement rowByBrand(String brandName) {
        return brandRows.findBy(Condition.text(brandName));
    }

    @Step("Search brands by {query}")
    public BrandNameModalWindow search(String query) {
        // AC_5: the user enters a query and confirms with Enter (client-side filter over loaded brands).
        searchInput.shouldBe(visible).setValue(query).pressEnter();
        return this;
    }

    @Step("Tick the brand {brandName}")
    public BrandNameModalWindow tickBrand(String brandName) {
        rowByBrand(brandName).shouldBe(visible).click();   // the row onClick toggles selection
        return this;
    }

    /**
     * Ensure the first loaded brand is selected (used when any brand will do — e.g. the create happy
     * path). Idempotent: only clicks when the row is not already checked, so a brand a persisted draft
     * may have pre-selected is never accidentally toggled off.
     */
    @Step("Select the first available brand")
    public BrandNameModalWindow tickFirstBrand() {
        SelenideElement first = brandRows.shouldHave(sizeGreaterThan(0)).first();
        if (!first.$(byXpath(CHECKBOX_IN_ROW)).isSelected()) {
            first.click();
        }
        return this;
    }

    /**
     * Tick the first {@code n} loaded brands (used when the scenario only needs a multi-brand queue and
     * any brands will do). Idempotent per row: a row already checked (e.g. by a persisted draft) is left
     * alone. Picking the i-th element of the in-memory row collection is selection-in-code, not a
     * positional locator.
     */
    @Step("Select the first {n} available brands")
    public BrandNameModalWindow tickFirstBrands(int n) {
        brandRows.shouldHave(sizeGreaterThan(n - 1));
        for (int i = 0; i < n; i++) {
            SelenideElement row = brandRows.get(i);
            if (!row.$(byXpath(CHECKBOX_IN_ROW)).isSelected()) {
                row.click();
            }
        }
        return this;
    }

    @Step("Click the header select-all checkbox")
    public BrandNameModalWindow tickAll() {
        selectAllCheckbox.shouldBe(visible).click();
        return this;
    }

    @Step("Save the brand selection")
    public void clickSave() {
        saveButton.shouldBe(visible).click();
    }

    @Step("Cancel the brand selection")
    public void clickCancel() {
        cancelButton.shouldBe(visible).click();
    }
}
