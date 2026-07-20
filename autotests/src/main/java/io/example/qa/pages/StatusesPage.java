package io.example.qa.pages;

import com.codeborne.selenide.Condition;
import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.SelenideElement;
import io.example.qa.core.BasePage;
import io.example.qa.modalwindow.DeleteStatusModalWindow;
import io.example.qa.modalwindow.StatusFormModalWindow;
import io.qameta.allure.Step;
import org.openqa.selenium.support.FindBy;

import static com.codeborne.selenide.Condition.visible;
import static com.codeborne.selenide.Selectors.byXpath;

/**
 * Settings → Statuses page of app (EXAMPLE-390). Renders the "Statuses" sub-header, a Search box,
 * an "Add Status" button and a table of dialer statuses (columns Color / Status / Actions). Each row
 * carries the front-end column id as {@code td[@data-column='...']}; the actions cell holds an Edit
 * (button[1]) and a Delete (button[2]) icon button.
 * <p>
 * Owns only locators (@FindBy) + atomic actions. A status is targeted by ANCHORING to the {@code <tr>}
 * whose name cell equals the name (via {@link SelenideElement#closest}), then selecting that row's OWN
 * Edit / Delete button — so a row that renders without an action button can never shift another row's
 * buttons (the failure mode of two lockstep-indexed collections). The per-row button selectors are the
 * sanctioned relative locators, declared once as named constants below.
 */
public class StatusesPage extends BasePage<StatusesPage> {

    // Relative to a status <tr>: the Edit / Delete icon buttons inside its actions cell.
    private static final String EDIT_BTN_IN_ROW = ".//td[@data-column='actions']//button[1]";
    private static final String DELETE_BTN_IN_ROW = ".//td[@data-column='actions']//button[2]";

    // --- sidebar navigation: Settings (expandable) → Statuses link ---
    @FindBy(xpath = "//div[contains(@class,'MuiListItemButton-root')][.//span[normalize-space()='Settings']]")
    private SelenideElement settingsNavToggle;

    @FindBy(xpath = "//a[@href='/example']")
    private SelenideElement statusesNavLink;

    // --- page sub-header / controls ---
    @FindBy(xpath = "//h4[normalize-space()='Statuses']")
    private SelenideElement pageTitle;

    @FindBy(xpath = "//button[normalize-space()='Add Status']")
    private SelenideElement addStatusButton;

    @FindBy(xpath = "//input[@placeholder='Search']")
    private SelenideElement searchInput;

    @FindBy(xpath = "//*[contains(normalize-space(),'No statuses')]")
    private SelenideElement noResultsMessage;

    // --- statuses table ---
    @FindBy(xpath = "//table")
    private SelenideElement table;

    @FindBy(xpath = "//table//tbody/tr")
    private ElementsCollection rows;

    @FindBy(xpath = "//table//tbody/tr//td[@data-column='name']")
    private ElementsCollection nameCells;

    // Sortable name-column header — the MUI TableSortLabel (the element carrying the sort onClick).
    @FindBy(xpath = "//table//thead//*[contains(@class,'MuiTableSortLabel-root')][contains(normalize-space(),'Status')]")
    private SelenideElement nameSortHeader;

    public StatusesPage(SelenideDriver driver) {
        super(driver);
    }

    // --- exposed elements (assertions live in the test) ---

    public SelenideElement title() {
        return pageTitle;
    }

    public SelenideElement addStatusButton() {
        return addStatusButton;
    }

    public SelenideElement searchInput() {
        return searchInput;
    }

    public SelenideElement noResults() {
        return noResultsMessage;
    }

    public SelenideElement table() {
        return table;
    }

    public ElementsCollection rows() {
        return rows;
    }

    public ElementsCollection nameCells() {
        return nameCells;
    }

    /** The status-name cell whose text equals {@code name} — for presence/absence assertions. */
    public SelenideElement rowByName(String name) {
        return nameCells.findBy(Condition.exactText(name));
    }

    /** The whole {@code <tr>} carrying the name cell equal to {@code name} — anchor for its row actions. */
    private SelenideElement rowTrByName(String name) {
        return rowByName(name).closest("tr");
    }

    // --- atomic navigation actions ---

    @Step("Open the Statuses page directly by URL")
    public StatusesPage openByUrl() {
        // Max page size so every status loads on one page (no row pushed off a smaller default page).
        driver.open("/example?perPage=100");
        return this;
    }

    @Step("Open the Settings menu in the sidebar")
    public StatusesPage clickSettingsMenu() {
        settingsNavToggle.shouldBe(visible).click();
        return this;
    }

    @Step("Open the Statuses link in the sidebar")
    public StatusesPage clickStatusesNavLink() {
        statusesNavLink.shouldBe(visible).click();
        return this;
    }

    // --- atomic actions ---

    @Step("Click Add Status")
    public StatusFormModalWindow clickAddStatus() {
        addStatusButton.shouldBe(visible).click();
        return new StatusFormModalWindow(driver);
    }

    @Step("Click Edit on the status {name}")
    public StatusFormModalWindow clickEditByName(String name) {
        rowTrByName(name).$(byXpath(EDIT_BTN_IN_ROW)).shouldBe(visible).click();
        return new StatusFormModalWindow(driver);
    }

    @Step("Click Delete on the status {name}")
    public DeleteStatusModalWindow clickDeleteByName(String name) {
        rowTrByName(name).$(byXpath(DELETE_BTN_IN_ROW)).shouldBe(visible).click();
        return new DeleteStatusModalWindow(driver);
    }

    @Step("Search statuses by {query}")
    public StatusesPage search(String query) {
        searchInput.shouldBe(visible).setValue(query);
        return this;
    }

    @Step("Toggle the table sorting by the Status (name) column")
    public StatusesPage clickSortByName() {
        nameSortHeader.shouldBe(visible).click();
        return this;
    }
}
