package io.example.qa.pages;

import com.codeborne.selenide.Condition;
import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.SelenideElement;
import io.example.qa.core.BasePage;
import io.example.qa.modalwindow.DeleteLeadQueueModalWindow;
import io.example.qa.modalwindow.LeadQueueFormModalWindow;
import io.qameta.allure.Step;
import org.openqa.selenium.support.FindBy;

import static com.codeborne.selenide.CollectionCondition.sizeGreaterThan;
import static com.codeborne.selenide.Condition.visible;
import static com.codeborne.selenide.Selectors.byXpath;

/**
 * The Lead Queues page of app (EXAMPLE-959 / EXAMPLE-1086 / EXAMPLE-1087 / EXAMPLE-1088 / EXAMPLE-1406, route
 * {@code /lead-queues}). Renders the "Lead queues" sub-header with a Filter button + Create button, and
 * a table whose cells carry the front-end column id as {@code td[@data-column='...']} (verified in
 * app {@code TableLayout}/{@code AccountsTable}): {@code leadQueueName}, {@code brandName},
 * {@code brandUsers}, {@code countries}, {@code sipTrunks}, {@code totalLeads}, {@code actions}. The
 * actions cell holds an Edit (button[1]) and a Delete (button[2]) icon button.
 * <p>
 * Owns only locators (@FindBy) + atomic actions. A queue is targeted by ANCHORING to the {@code <tr>}
 * whose Lead-queue-name cell equals the name (via {@link SelenideElement#closest}), then selecting that
 * row's OWN Edit / Delete button — so a row that renders without an action button can never shift
 * another row's buttons. The per-row button selectors are the sanctioned relative locators, declared
 * once as named constants below.
 */
public class LeadQueuesPage extends BasePage<LeadQueuesPage> {

    // Relative to a queue <tr>: the Edit / Delete icon buttons inside its actions cell.
    private static final String EDIT_BTN_IN_ROW = ".//td[@data-column='actions']//button[1]";
    private static final String DELETE_BTN_IN_ROW = ".//td[@data-column='actions']//button[2]";

    // --- page sub-header / controls ---
    @FindBy(xpath = "//*[self::h4 or self::h5 or self::h6][normalize-space()='Lead queues']")
    private SelenideElement pageTitle;

    @FindBy(xpath = "//button[normalize-space()='Create']")
    private SelenideElement createButton;

    @FindBy(xpath = "//button[normalize-space()='Filter']")
    private SelenideElement filterButton;

    // Empty-state copy: "No lead queues have been created yet" (truly empty) OR
    // "There are no results for the selected filters" (a filter matched nothing).
    @FindBy(xpath = "//*[contains(normalize-space(),'No lead queues have been created yet')"
            + " or contains(normalize-space(),'no results for the selected filters')]")
    private SelenideElement noResultsMessage;

    // --- table ---
    @FindBy(xpath = "//table")
    private SelenideElement table;

    @FindBy(xpath = "//table//tbody/tr")
    private ElementsCollection rows;

    @FindBy(xpath = "//table//tbody/tr//td[@data-column='leadQueueName']")
    private ElementsCollection nameCells;

    @FindBy(xpath = "//table//tbody/tr//td[@data-column='totalLeads']")
    private ElementsCollection totalLeadsCells;

    // Sortable column header carries an MUI TableSortLabel (the click target), like StatusesPage.
    // NOTE: the Lead-queue-name sort is intentionally NOT modelled here — it is non-functional in the
    // current build (defect G8: the FE sends sortBy=leadQueueName but the API only honours sortBy=name).
    @FindBy(xpath = "//table//thead//*[contains(@class,'MuiTableSortLabel-root')][contains(normalize-space(),'Total number of leads')]")
    private SelenideElement totalLeadsSortHeader;

    // --- column headers (presence assertions), located by their stable label text ---
    @FindBy(xpath = "//table//thead//th[contains(normalize-space(),'Lead queue name')]")
    private SelenideElement headerLeadQueueName;

    @FindBy(xpath = "//table//thead//th[contains(normalize-space(),'Brand name')]")
    private SelenideElement headerBrandName;

    @FindBy(xpath = "//table//thead//th[contains(normalize-space(),'Brand users')]")
    private SelenideElement headerBrandUsers;

    @FindBy(xpath = "//table//thead//th[contains(normalize-space(),'Countries')]")
    private SelenideElement headerCountries;

    @FindBy(xpath = "//table//thead//th[contains(normalize-space(),'SIP Trunks')]")
    private SelenideElement headerSipTrunks;

    @FindBy(xpath = "//table//thead//th[contains(normalize-space(),'Total number of leads')]")
    private SelenideElement headerTotalLeads;

    @FindBy(xpath = "//table//thead//th[contains(normalize-space(),'Action')]")
    private SelenideElement headerActions;

    // --- pagination ---
    @FindBy(xpath = "//*[contains(normalize-space(),'Rows per page')]/following::*[contains(@class,'MuiSelect-select')][1]")
    private SelenideElement rowsPerPageSelect;

    // The pagination footer holds two MUI icon-buttons after the "Rows per page" label: prev, then next.
    @FindBy(xpath = "(//*[contains(normalize-space(),'Rows per page')]/following::button[contains(@class,'MuiIconButton-root')])[1]")
    private SelenideElement prevPageButton;

    @FindBy(xpath = "(//*[contains(normalize-space(),'Rows per page')]/following::button[contains(@class,'MuiIconButton-root')])[2]")
    private SelenideElement nextPageButton;

    public LeadQueuesPage(SelenideDriver driver) {
        super(driver);
    }

    // --- exposed elements (assertions live in the test) ---

    public SelenideElement title() {
        return pageTitle;
    }

    public SelenideElement createButtonEl() {
        return createButton;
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

    public ElementsCollection totalLeadsCells() {
        return totalLeadsCells;
    }

    public SelenideElement headerLeadQueueName() { return headerLeadQueueName; }
    public SelenideElement headerBrandName() { return headerBrandName; }
    public SelenideElement headerBrandUsers() { return headerBrandUsers; }
    public SelenideElement headerCountries() { return headerCountries; }
    public SelenideElement headerSipTrunks() { return headerSipTrunks; }
    public SelenideElement headerTotalLeads() { return headerTotalLeads; }
    public SelenideElement headerActions() { return headerActions; }
    public SelenideElement prevPageButton() { return prevPageButton; }
    public SelenideElement nextPageButton() { return nextPageButton; }
    public SelenideElement rowsPerPageSelect() { return rowsPerPageSelect; }

    /** The Lead-queue-name cell whose text equals {@code name} — for presence/absence assertions. */
    public SelenideElement rowByName(String name) {
        return nameCells.findBy(Condition.exactText(name));
    }

    /** The Brand-name cell of the row whose Lead-queue-name equals {@code name} (UI↔API oracle anchor). */
    public SelenideElement brandCellOf(String name) {
        return rowTrByName(name).$(byXpath(".//td[@data-column='brandName']"));
    }

    /** The whole {@code <tr>} carrying the name cell equal to {@code name} — anchor for its row actions. */
    private SelenideElement rowTrByName(String name) {
        return rowByName(name).closest("tr");
    }

    // --- atomic navigation ---

    /**
     * The Create/Edit modal state is persisted in {@code sessionStorage} (FR_9: Back/Forward + reload
     * restore the open modal), so a modal left open by a prior step would auto-reopen over the page and
     * its backdrop intercepts clicks. Clearing {@code sessionStorage} and reloading guarantees a clean
     * modal state. Auth lives in {@code localStorage}/cookies, so this never logs the session out.
     */
    private void openClean(String url) {
        driver.open(url);
        try {
            driver.executeJavaScript("window.sessionStorage && window.sessionStorage.clear();");
        } catch (RuntimeException ignored) {
            // no-op: if JS is unavailable the second open still re-reads whatever state exists
        }
        driver.open(url);
        pageTitle.shouldBe(visible);
    }

    @Step("Open the Lead Queues page directly by URL")
    public LeadQueuesPage openByUrl() {
        // Max page size so every seeded queue loads on one page (no row pushed off a smaller default page).
        openClean("/lead-queues?perPage=100");
        return this;
    }

    /** Open the page pre-filtered by Lead-queue-name via the URL (the FE drives the filter from the query). */
    @Step("Open the Lead Queues page filtered by name {name}")
    public LeadQueuesPage openWithNameFilter(String name) {
        openClean("/lead-queues?perPage=100&leadQueueName=" + name);
        return this;
    }

    /** Open the page with a specific page size (used to force multiple pages for pagination navigation). */
    @Step("Open the Lead Queues page with {perPage} rows per page")
    public LeadQueuesPage openWithPageSize(int perPage) {
        openClean("/lead-queues?perPage=" + perPage);
        return this;
    }


    // --- atomic actions ---

    @Step("Click Create")
    public LeadQueueFormModalWindow clickCreate() {
        createButton.shouldBe(visible).click();
        return new LeadQueueFormModalWindow(driver);
    }

    @Step("Click Filter")
    public LeadQueuesPage clickFilter() {
        filterButton.shouldBe(visible).click();
        return this;
    }

    @Step("Click Edit on the lead queue {name}")
    public LeadQueueFormModalWindow clickEditByName(String name) {
        rowTrByName(name).$(byXpath(EDIT_BTN_IN_ROW)).shouldBe(visible).click();
        return new LeadQueueFormModalWindow(driver);
    }

    @Step("Click Delete on the lead queue {name}")
    public DeleteLeadQueueModalWindow clickDeleteByName(String name) {
        rowTrByName(name).$(byXpath(DELETE_BTN_IN_ROW)).shouldBe(visible).click();
        return new DeleteLeadQueueModalWindow(driver);
    }

    @Step("Toggle the table sorting by the Total number of leads column")
    public LeadQueuesPage clickSortByTotalLeads() {
        totalLeadsSortHeader.shouldBe(visible).click();
        return this;
    }

    @Step("Click the next-page control")
    public LeadQueuesPage clickNextPage() {
        nextPageButton.shouldBe(visible).click();
        return this;
    }

    /** The Lead-queue-name text in the first table row — extracted to compare across page navigation. */
    public String firstRowName() {
        return nameCells.shouldHave(sizeGreaterThan(0)).first().shouldBe(visible).getText().trim();
    }
}
