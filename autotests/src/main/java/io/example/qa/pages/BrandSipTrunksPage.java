package io.example.qa.pages;

import com.codeborne.selenide.Condition;
import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.SelenideElement;
import io.example.qa.core.BasePage;
import io.example.qa.modalwindow.TrunkActionDialog;
import io.qameta.allure.Step;
import org.openqa.selenium.support.FindBy;

import static com.codeborne.selenide.Condition.visible;
import static com.codeborne.selenide.Selectors.byXpath;

/**
 * The SIP Trunks tab of a Brand's VoIP Settings in app (EXAMPLE-930 / EXAMPLE-285). It lives at
 * {@code /example/{brandId}?tab=sip-trunks} and renders the "Add Trunk" button, a paginated
 * {@code AccountsTable} (columns On/Off, Trunk name, IP/URI, Port, Username, Countries, Minute cost,
 * Channel limit, Phone number, Global, Integration Status, Action) and a collapsible Filters form.
 * Each cell carries the front-end column id as {@code td[@data-column='...']}; the trunk name cell is
 * itself clickable and opens the edit form, while the {@code actions} cell holds a Test button and the
 * Edit / Delete icon buttons, and the {@code enabled} cell holds the On/Off switch.
 * <p>
 * Owns only locators (@FindBy) + atomic actions. A trunk is targeted by ANCHORING to its name cell and
 * descending to that SAME row's controls via the sanctioned relative constants below.
 */
public class BrandSipTrunksPage extends BasePage<BrandSipTrunksPage> {

    // Relative to a trunk <tr>: its On/Off switch, its Test button, and its Delete icon (the second
    // non-Test button in the actions cell: order is Test, Edit, Delete).
    // Click the switchBase (the actionable ButtonBase that wraps the hidden input) — clicking the
    // MuiSwitch-root span can land on the track and not toggle.
    private static final String TOGGLE_SWITCH_IN_ROW = ".//td[@data-column='enabled']//span[contains(@class,'MuiSwitch-switchBase')]";
    private static final String TEST_BTN_IN_ROW = ".//td[@data-column='actions']//button[normalize-space()='Test']";
    private static final String DELETE_ICON_IN_ROW = ".//td[@data-column='actions']//button[not(normalize-space()='Test')][2]";

    // --- sub-header / controls ---
    @FindBy(xpath = "//button[normalize-space()='Add Trunk']")
    private SelenideElement addTrunkButton;

    // Empty-state copy rendered by AccountsTable when the brand has no trunks (TableName=sipTrunks).
    @FindBy(xpath = "//*[contains(normalize-space(),'No SIP Trunks have been created yet')]")
    private SelenideElement emptyStateMessage;

    // --- trunks table ---
    @FindBy(xpath = "//table")
    private SelenideElement table;

    @FindBy(xpath = "//table//thead//th")
    private ElementsCollection columnHeaders;

    @FindBy(xpath = "//table//tbody/tr")
    private ElementsCollection rows;

    @FindBy(xpath = "//table//tbody/tr//td[@data-column='name']")
    private ElementsCollection nameCells;

    // --- filters ---
    @FindBy(xpath = "//button[.//*[normalize-space()='Filters']]")
    private SelenideElement filtersToggle;

    @FindBy(xpath = "//input[@placeholder='Search by trunk name']")
    private SelenideElement filterNameInput;

    @FindBy(xpath = "//button[normalize-space()='Apply']")
    private SelenideElement applyButton;

    @FindBy(xpath = "//button[normalize-space()='Reset']")
    private SelenideElement resetButton;

    public BrandSipTrunksPage(SelenideDriver driver) {
        super(driver);
    }

    // --- exposed elements (assertions live in the test) ---

    public SelenideElement addTrunkButton() {
        return addTrunkButton;
    }

    public SelenideElement emptyState() {
        return emptyStateMessage;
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

    public ElementsCollection nameCells() {
        return nameCells;
    }

    /** The trunk-name cell whose text equals {@code name} — for presence/absence assertions. */
    public SelenideElement rowByName(String name) {
        return nameCells.findBy(Condition.exactText(name));
    }

    private SelenideElement rowTrByName(String name) {
        return rowByName(name).closest("tr");
    }

    // --- atomic navigation ---

    @Step("Open the SIP Trunks tab of brand {brandId}")
    public BrandSipTrunksPage openForBrand(long brandId) {
        driver.open("/example/" + brandId + "?tab=sip-trunks");
        return this;
    }

    @Step("Open the Add Trunk form for brand {brandId}")
    public SipTrunkFormPage openCreateForm(long brandId) {
        driver.open("/example/" + brandId + "?tab=sip-trunks&trunkId=new");
        return new SipTrunkFormPage(driver);
    }

    // --- atomic actions ---

    @Step("Click Add Trunk")
    public SipTrunkFormPage clickAddTrunk() {
        addTrunkButton.shouldBe(visible).click();
        return new SipTrunkFormPage(driver);
    }

    @Step("Open the edit form of trunk {name} (click its name)")
    public SipTrunkFormPage clickEditByName(String name) {
        rowByName(name).shouldBe(visible).click();
        return new SipTrunkFormPage(driver);
    }

    @Step("Click Delete on the trunk {name}")
    public TrunkActionDialog clickDeleteByName(String name) {
        rowTrByName(name).$(byXpath(DELETE_ICON_IN_ROW)).shouldBe(visible).click();
        return new TrunkActionDialog(driver);
    }

    @Step("Click Test on the trunk {name}")
    public BrandSipTrunksPage clickTestByName(String name) {
        rowTrByName(name).$(byXpath(TEST_BTN_IN_ROW)).shouldBe(visible).click();
        return this;
    }

    @Step("Toggle the On/Off switch of trunk {name}")
    public TrunkActionDialog clickToggleByName(String name) {
        rowTrByName(name).$(byXpath(TOGGLE_SWITCH_IN_ROW)).shouldBe(visible).click();
        return new TrunkActionDialog(driver);
    }

    @Step("Open the Filters form")
    public BrandSipTrunksPage openFilters() {
        filtersToggle.shouldBe(visible).click();
        return this;
    }

    @Step("Type the trunk-name filter {value}")
    public BrandSipTrunksPage filterByName(String value) {
        filterNameInput.shouldBe(visible).setValue(value);
        return this;
    }

    @Step("Apply the filters")
    public BrandSipTrunksPage applyFilters() {
        applyButton.shouldBe(visible).click();
        return this;
    }

    @Step("Reset the filters")
    public BrandSipTrunksPage resetFilters() {
        resetButton.shouldBe(visible).click();
        return this;
    }
}
