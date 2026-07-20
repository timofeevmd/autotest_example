package io.example.qa.pages;

import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.SelenideElement;
import io.example.qa.core.BasePage;
import io.example.qa.modalwindow.UserProfileModalWindow;
import io.qameta.allure.Step;
import org.openqa.selenium.support.FindBy;

import static com.codeborne.selenide.Condition.exactText;
import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Condition.visible;

/**
 * Settings → Users page of app (EXAMPLE-95 ... EXAMPLE-113). Lists all system users in a table with
 * columns User ID / First Name / Last Name / Email / Role / Brand, plus the "Filters" and
 * "Add User" sub-header controls.
 * <p>
 * Owns only locators (@FindBy) and exposes elements + atomic actions: every method performs exactly
 * ONE user action (one click / one keystroke set). Navigation, filtering and "filter → open row"
 * sequences are composed in the test, not bundled into a single Page Object method. Table cells are
 * anchored on the front-end's {@code data-column} attribute (column id), the stable column anchor.
 */
public class UsersPage extends BasePage<UsersPage> {

    // --- sidebar navigation: Settings (expandable) → Users link ---
    @FindBy(xpath = "//div[contains(@class,'MuiListItemButton-root')][.//span[normalize-space()='Settings']]")
    private SelenideElement settingsNavToggle;

    @FindBy(xpath = "//a[@href='/example']")
    private SelenideElement usersNavLink;

    // --- page sub-header ---
    @FindBy(xpath = "//h4[normalize-space()='Users']")
    private SelenideElement pageTitle;

    @FindBy(xpath = "//button[.//*[normalize-space()='Add User']]")
    private SelenideElement addUserButton;

    @FindBy(xpath = "//button[.//*[normalize-space()='Filters']]")
    private SelenideElement filtersButton;

    // --- users table ---
    @FindBy(xpath = "//table")
    private SelenideElement table;

    @FindBy(xpath = "//table//thead//th")
    private ElementsCollection columnHeaders;

    @FindBy(xpath = "//table//tbody/tr")
    private ElementsCollection rows;

    @FindBy(xpath = "//table//tbody/tr[1]//a")
    private SelenideElement firstRowLink;

    // --- first-row cells, anchored on the front-end column id (data-column) ---
    @FindBy(xpath = "//table//tbody/tr[1]//td[@data-column='userId']")
    private SelenideElement firstRowUserId;

    @FindBy(xpath = "//table//tbody/tr[1]//td[@data-column='firstName']")
    private SelenideElement firstRowFirstName;

    @FindBy(xpath = "//table//tbody/tr[1]//td[@data-column='lastName']")
    private SelenideElement firstRowLastName;

    @FindBy(xpath = "//table//tbody/tr[1]//td[@data-column='email']")
    private SelenideElement firstRowEmail;

    @FindBy(xpath = "//table//tbody/tr[1]//td[@data-column='role']")
    private SelenideElement firstRowRole;

    // --- role cell of EVERY visible row (the role-column anchor across the whole list) ---
    @FindBy(xpath = "//table//tbody/tr//td[@data-column='role']")
    private ElementsCollection roleCells;

    // --- email cell of EVERY visible row (the email-column anchor for a keyed row lookup) ---
    @FindBy(xpath = "//table//tbody/tr//td[@data-column='email']")
    private ElementsCollection emailCells;

    // --- filter panel ---
    @FindBy(xpath = "//div[contains(@class,'MuiFormControl-root')][.//label[normalize-space()='Email']]//input")
    private SelenideElement emailFilterInput;

    @FindBy(xpath = "//div[contains(@class,'MuiFormControl-root')][.//label[normalize-space()='Role']]//input")
    private SelenideElement roleFilterInput;

    @FindBy(xpath = "//li[@role='option']")
    private ElementsCollection roleFilterOptions;

    @FindBy(xpath = "//button[normalize-space()='Apply']")
    private SelenideElement applyFilterButton;

    @FindBy(xpath = "//button[normalize-space()='Reset']")
    private SelenideElement resetFilterButton;

    @FindBy(xpath = "//*[contains(normalize-space(),'No results')]")
    private SelenideElement noResultsMessage;

    public UsersPage(SelenideDriver driver) {
        super(driver);
    }

    // --- exposed elements (assertions live in the test) ---

    public SelenideElement title() {
        return pageTitle;
    }

    public SelenideElement table() {
        return table;
    }

    public ElementsCollection columnHeaders() {
        return columnHeaders;
    }

    public ElementsCollection rows() {
        return rows;
    }

    public SelenideElement addUserButton() {
        return addUserButton;
    }

    public SelenideElement filtersButton() {
        return filtersButton;
    }

    public SelenideElement noResults() {
        return noResultsMessage;
    }

    public String firstRowUserId() {
        return firstRowUserId.shouldBe(visible).text();
    }

    public String firstRowFirstName() {
        return firstRowFirstName.shouldBe(visible).text();
    }

    public String firstRowLastName() {
        return firstRowLastName.shouldBe(visible).text();
    }

    public String firstRowEmail() {
        return firstRowEmail.shouldBe(visible).text();
    }

    public String firstRowRole() {
        return firstRowRole.shouldBe(visible).text();
    }

    /** Role cell of every visible row — the role-column anchor used to prove a Role filter is exact. */
    public ElementsCollection roleCells() {
        return roleCells;
    }

    /**
     * The Email cell whose text equals {@code email} — a keyed row anchor (email-column {@code
     * data-column}), so a test can confirm a SPECIFIC user is present without relying on row count.
     */
    public SelenideElement rowByEmail(String email) {
        return emailCells.findBy(exactText(email));
    }

    // --- atomic navigation actions ---

    @Step("Open the Settings menu in the sidebar")
    public UsersPage clickSettingsMenu() {
        settingsNavToggle.shouldBe(visible).click();
        return this;
    }

    @Step("Open the Users link in the sidebar")
    public UsersPage clickUsersNavLink() {
        usersNavLink.shouldBe(visible).click();
        return this;
    }

    @Step("Open the Users page directly by URL")
    public UsersPage openByUrl() {
        // Max page size so every user loads on one page (no row pushed off a smaller default page).
        driver.open("/example?perPage=100");
        return this;
    }

    // --- atomic filter actions ---

    @Step("Open the Filters panel")
    public UsersPage clickFilters() {
        filtersButton.shouldBe(visible).click();
        return this;
    }

    @Step("Enter the Email filter {email}")
    public UsersPage setEmailFilter(String email) {
        emailFilterInput.shouldBe(visible).setValue(email);
        return this;
    }

    @Step("Select the Role filter {role}")
    public UsersPage selectRoleFilter(String role) {
        roleFilterInput.shouldBe(visible).click();
        roleFilterOptions.findBy(text(role)).shouldBe(visible).click();
        roleFilterInput.pressEscape();
        return this;
    }

    @Step("Apply the filters")
    public UsersPage clickApply() {
        applyFilterButton.shouldBe(visible).click();
        return this;
    }

    @Step("Reset the filters")
    public UsersPage clickReset() {
        resetFilterButton.shouldBe(visible).click();
        return this;
    }

    // --- atomic row action ---

    @Step("Open the first user in the list")
    public UserProfileModalWindow openFirstRow() {
        firstRowLink.shouldBe(visible).click();
        UserProfileModalWindow dialog = new UserProfileModalWindow(driver);
        dialog.title().shouldBe(visible);
        return dialog;
    }

    /**
     * Composite navigation reused across the profile/edit/password suites: filter the list down to a
     * single {@code email}, wait for the row, then open that user's profile. Kept on the page (one
     * named action) so every test that "opens a user by email" shares the same waits and ordering.
     */
    @Step("Filter to {email} and open that user's profile")
    public UserProfileModalWindow openProfileByEmail(String email) {
        clickFilters().setEmailFilter(email).clickApply();
        rows().shouldHave(com.codeborne.selenide.CollectionCondition.sizeGreaterThan(0));
        return openFirstRow();
    }
}
