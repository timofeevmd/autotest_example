package io.example.qa.modalwindow;

import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.SelenideElement;
import io.example.qa.core.BaseModal;
import io.example.qa.pages.RuleSetFormPage;
import io.qameta.allure.Step;
import org.openqa.selenium.support.FindBy;

import static com.codeborne.selenide.Condition.visible;

/**
 * The "Countries" list modal (app {@code CountriesPicker} → {@code FreeDialog}), opened from a
 * Country rule's Add/Edit button (EXAMPLE-1426 / EXAMPLE-1563, AC_6). It carries a Search field, a list of
 * country rows ({@code ListItemButton} with a Radio for "is" / Checkbox for "is not" + the country
 * name), and Save / Cancel. Search filters server-side as you type. When the query matches nothing the
 * dialog shows "No countries available." (NB: the KB spec promised "No results match the search query."
 * — a copy mismatch, recorded as a shift-left finding; this PO asserts the ACTUAL message).
 * <p>
 * Locators scope to the Countries dialog paper. One user action per method.
 */
public class CountryListModal extends BaseModal<CountryListModal> {

    private static final String CP =
            "//div[contains(@class,'MuiPaper-root')]"
                    + "[.//*[contains(@class,'MuiDialogTitle-root')][normalize-space()='Countries']]";

    @FindBy(xpath = CP + "//*[contains(@class,'MuiDialogTitle-root')]")
    private SelenideElement title;

    @FindBy(xpath = CP + "//input[@placeholder='Search']")
    private SelenideElement searchInput;

    @FindBy(xpath = CP + "//div[contains(@class,'MuiListItemButton-root')]")
    private ElementsCollection countryRows;

    @FindBy(xpath = CP + "//*[contains(normalize-space(),'No countries available')]")
    private SelenideElement noResults;

    @FindBy(xpath = CP + "//button[normalize-space()='Save']")
    private SelenideElement saveButton;

    @FindBy(xpath = CP + "//button[normalize-space()='Cancel']")
    private SelenideElement cancelButton;

    public CountryListModal(SelenideDriver driver) {
        super(driver);
    }

    // --- exposed elements (assertions live in the test) ---

    public SelenideElement title() {
        return title;
    }

    public ElementsCollection countryRows() {
        return countryRows;
    }

    public SelenideElement noResults() {
        return noResults;
    }

    /** The country row whose visible name equals {@code name}. */
    public SelenideElement countryByName(String name) {
        return countryRows.findBy(com.codeborne.selenide.Condition.exactText(name));
    }

    // --- atomic actions ---

    @Step("Search countries for {query}")
    public CountryListModal search(String query) {
        searchInput.shouldBe(visible).setValue(query);
        return this;
    }

    /** Click the first country row and return its name. */
    @Step("Select the first country in the list")
    public String selectFirstCountry() {
        SelenideElement first = countryRows.first().shouldBe(visible);
        String name = first.getText().trim();
        first.click();
        return name;
    }

    @Step("Select the country {name}")
    public CountryListModal selectByName(String name) {
        countryByName(name).shouldBe(visible).click();
        return this;
    }

    @Step("Save the country selection")
    public RuleSetFormPage save() {
        saveButton.shouldBe(visible).click();
        return new RuleSetFormPage(driver);
    }

    @Step("Cancel the country modal")
    public RuleSetFormPage cancel() {
        cancelButton.shouldBe(visible).click();
        return new RuleSetFormPage(driver);
    }
}
