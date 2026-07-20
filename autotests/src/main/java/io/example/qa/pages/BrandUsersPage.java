package io.example.qa.pages;

import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.SelenideElement;
import io.example.qa.core.BasePage;
import io.example.qa.modalwindow.MapUserModalWindow;
import io.example.qa.modalwindow.RemapConfirmModalWindow;
import io.example.qa.modalwindow.UnmapConfirmModalWindow;
import io.qameta.allure.Step;
import org.openqa.selenium.support.FindBy;

import java.time.Duration;
import java.util.NoSuchElementException;

import static com.codeborne.selenide.CollectionCondition.sizeGreaterThan;
import static com.codeborne.selenide.Condition.visible;
import static com.codeborne.selenide.Selectors.byXpath;

/**
 * The Brand Users tab of a Brand in app (EXAMPLE-198 … EXAMPLE-242), at
 * {@code /example/{brandId}?tab=brand-users}. Modelled as a table COMPONENT (mirroring a
 * table-component pattern): rows and cells are located purely by STRUCTURE
 * (relative XPath on attributes/classes — never text, never DOM-tree indices), and a specific row is
 * resolved in CODE by EXTRACTING its {@code sourceUserId} cell text and comparing — the value never
 * enters a selector. See references/xpath-locators-cheatsheet.md.
 */
public class BrandUsersPage extends BasePage<BrandUsersPage> {

    // Relative, attribute-anchored descenders from a located row (the sanctioned row-anchored exception).
    private static final String KEBAB_IN_ROW = ".//button[@aria-label='user actions']";
    private static final String CELL_IN_ROW = ".//td[@data-column='%s']";

    // --- sub-header tabs (selected tab carries @aria-selected='true') ---
    @FindBy(xpath = "//button[@role='tab']")
    private ElementsCollection tabs;

    @FindBy(xpath = "//button[@role='tab' and @aria-selected='true']")
    private SelenideElement selectedTab;

    // --- table (structural) ---
    @FindBy(xpath = "//table")
    private SelenideElement table;

    @FindBy(xpath = "//table//th")
    private ElementsCollection columnHeaders;

    @FindBy(xpath = "//tr[contains(concat(' ',normalize-space(@class),' '),' MuiTableRow-root ')"
            + " and not(contains(concat(' ',normalize-space(@class),' '),' MuiTableRow-head '))]")
    private ElementsCollection rows;

    // --- portal kebab menu items (resolve by collection position, not index/text) ---
    @FindBy(xpath = "//ul[contains(concat(' ',normalize-space(@class),' '),' MuiMenu-list ')]"
            + "//li[contains(concat(' ',normalize-space(@class),' '),' MuiMenuItem-root ')]")
    private ElementsCollection menuItems;

    // --- empty / no-results: NoResultsFound = <div>{icon svg}</div> + <p body2>{message}</p>. The
    // message is the body2 Typography whose immediately-preceding sibling div holds an icon svg
    // (structural; no text, no index). ---
    @FindBy(xpath = "//*[contains(concat(' ',normalize-space(@class),' '),' MuiTypography-body2 ')]"
            + "[preceding-sibling::div[descendant::*[local-name()='svg']]]")
    private SelenideElement noResultsMessage;

    // --- filters: header IconButton toggle + its sibling Reset button ---
    @FindBy(xpath = "//button[contains(concat(' ',normalize-space(@class),' '),' MuiIconButton-root ')]"
            + "[following-sibling::button[contains(concat(' ',normalize-space(@class),' '),' MuiButton-root ')]]")
    private SelenideElement filtersToggle;

    @FindBy(xpath = "//button[contains(concat(' ',normalize-space(@class),' '),' MuiIconButton-root ')]"
            + "/following-sibling::button[contains(concat(' ',normalize-space(@class),' '),' MuiButton-root ')]")
    private SelenideElement resetButton;

    @FindBy(xpath = "//input[@name='sourceFullName']")
    private SelenideElement sourceFullNameFilterInput;

    @FindBy(xpath = "//input[@name='email']")
    private SelenideElement emailFilterInput;

    @FindBy(xpath = "//button[@type='submit']")
    private SelenideElement applyButton;

    @FindBy(xpath = "//*[contains(concat(' ',normalize-space(@class),' '),' MuiChip-deleteIcon ')]")
    private ElementsCollection filterChipDeleteIcons;

    public BrandUsersPage(SelenideDriver driver) {
        super(driver);
    }

    // --- exposed elements (assertions live in the test; text only EXTRACTED there for verification) ---

    public ElementsCollection tabs() {
        return tabs;
    }

    public SelenideElement selectedTab() {
        return selectedTab;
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

    public SelenideElement noResultsMessage() {
        return noResultsMessage;
    }

    public SelenideElement resetButton() {
        return resetButton;
    }

    public SelenideElement sourceFullNameFilterInput() {
        return sourceFullNameFilterInput;
    }

    public ElementsCollection filterChipDeleteIcons() {
        return filterChipDeleteIcons;
    }

    /** The Unmap-User menu item (last item) — assert its {@code @aria-disabled} attribute. */
    public SelenideElement unmapUserMenuItem() {
        return menuItems.last();
    }

    /**
     * Resolve a body row by its Source User ID — structural collection + EXTRACTED cell text compared in
     * code (the table-component pattern). The id never enters a locator.
     */
    public SelenideElement rowBySourceUserId(long sourceUserId) {
        rows.shouldHave(sizeGreaterThan(0));
        String want = String.valueOf(sourceUserId);
        for (SelenideElement row : rows) {
            String got = row.$(byXpath(String.format(CELL_IN_ROW, "sourceUserId"))).text().trim();
            if (want.equals(got)) {
                return row;
            }
        }
        throw new NoSuchElementException("Brand-users row with sourceUserId=" + sourceUserId);
    }

    /** A cell of the row identified by source user id, read by its {@code data-column} attribute. */
    public SelenideElement cell(long sourceUserId, String column) {
        return rowBySourceUserId(sourceUserId).$(byXpath(String.format(CELL_IN_ROW, column)));
    }

    // --- atomic navigation ---

    @Step("Open the Brand Users tab of brand {brandId}")
    public BrandUsersPage openForBrand(long brandId) {
        // Max page size so every source-system user loads on one page (a specific row is then resolved
        // structurally without paging — perPage caps at 100 per the FE pagination schema).
        // A hard load of this DEEP authenticated URL re-boots the SPA, whose auth guard can evaluate
        // before the persisted token is rehydrated and bounce to /example (the token stays valid — 7-day
        // TTL — it is purely a boot race, lost under parallel CPU contention; proven via retained
        // login-screen page sources). Re-open until the brand-detail tabs actually render off /example.
        // Pure navigation robustness — no assertion/oracle is relaxed.
        String url = "/example/" + brandId + "?tab=brand-users&perPage=100";
        for (int attempt = 1; attempt <= 3; attempt++) {
            driver.open(url);
            if (brandDetailLoaded()) {
                return this;
            }
        }
        throw new IllegalStateException("Brand Users tab for brand " + brandId
                + " did not render after 3 attempts (last URL: " + driver.url()
                + ") — the page kept bouncing to login/boot under load");
    }

    /** True once the brand-detail tabs render (data-independent) and we are not on the login screen. */
    private boolean brandDetailLoaded() {
        try {
            tabs.shouldHave(sizeGreaterThan(0), Duration.ofSeconds(10));
        } catch (Throwable notLoaded) {
            return false;
        }
        return !driver.url().contains("/example");
    }

    // --- atomic actions ---

    @Step("Open the actions menu of source user {sourceUserId}")
    public BrandUsersPage openActionsMenu(long sourceUserId) {
        rowBySourceUserId(sourceUserId).$(byXpath(KEBAB_IN_ROW)).shouldBe(visible).click();
        return this;
    }

    @Step("Click Map User for source user {sourceUserId}")
    public MapUserModalWindow clickMapUser(long sourceUserId) {
        openActionsMenu(sourceUserId);
        menuItems.first().shouldBe(visible).click();
        return new MapUserModalWindow(driver);
    }

    /** For an ALREADY-mapped source user, Map User opens the Remap confirmation instead of the form. */
    @Step("Click Map User for already-mapped source user {sourceUserId} (expects Remap confirm)")
    public RemapConfirmModalWindow clickMapUserExpectingRemap(long sourceUserId) {
        openActionsMenu(sourceUserId);
        menuItems.first().shouldBe(visible).click();
        return new RemapConfirmModalWindow(driver);
    }

    @Step("Click Unmap User for source user {sourceUserId}")
    public UnmapConfirmModalWindow clickUnmapUser(long sourceUserId) {
        openActionsMenu(sourceUserId);
        menuItems.last().shouldBe(visible).click();
        return new UnmapConfirmModalWindow(driver);
    }

    @Step("Open the Filters form")
    public BrandUsersPage openFilters() {
        filtersToggle.shouldBe(visible).click();
        return this;
    }

    @Step("Type the Source Full Name filter {value}")
    public BrandUsersPage filterBySourceFullName(String value) {
        sourceFullNameFilterInput.shouldBe(visible).setValue(value);
        return this;
    }

    @Step("Type the Email filter {value}")
    public BrandUsersPage filterByEmail(String value) {
        emailFilterInput.shouldBe(visible).setValue(value);
        return this;
    }

    @Step("Apply the filters")
    public BrandUsersPage applyFilters() {
        applyButton.shouldBe(visible).click();
        return this;
    }

    @Step("Reset the filters")
    public BrandUsersPage resetFilters() {
        resetButton.shouldBe(visible).click();
        return this;
    }

    @Step("Remove the first filter chip via its cross")
    public BrandUsersPage removeFirstFilterChip() {
        filterChipDeleteIcons.first().shouldBe(visible).click();
        return this;
    }
}
