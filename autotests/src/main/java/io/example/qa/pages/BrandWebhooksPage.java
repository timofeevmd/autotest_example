package io.example.qa.pages;

import com.codeborne.selenide.Condition;
import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.SelenideElement;
import io.example.qa.core.BasePage;
import io.example.qa.modalwindow.DeleteWebhookModalWindow;
import io.example.qa.modalwindow.WebhookConfirmModalWindow;
import io.example.qa.modalwindow.WebhookFormModalWindow;
import io.qameta.allure.Step;
import org.openqa.selenium.support.FindBy;

import static com.codeborne.selenide.Condition.visible;
import static com.codeborne.selenide.Selectors.byXpath;

/**
 * The Webhooks tab of a Brand's Integrations settings in app (EXAMPLE-346 … EXAMPLE-582). It lives at
 * {@code /example/{brandId}?tab=integrations&integrationsTab=Webhooks} and renders the "Add Webhook"
 * button, a paginated {@code AccountsTable} (columns On/Off, Webhook Name, URL, Retries, Event Type,
 * Integration Status, Action) and a collapsible Filters form. Each table cell carries the front-end
 * column id as {@code td[@data-column='...']}; per-row actions live in the {@code actions} cell — a
 * Test button and a kebab menu (Edit / Delete), plus the On/Off switch in the {@code enabled} cell.
 * <p>
 * Owns only locators (@FindBy) + atomic actions. A webhook is targeted by ANCHORING to the {@code <tr>}
 * whose name cell equals the name, then selecting that row's OWN switch / Test button / actions menu —
 * so a row that renders without a control can never shift another row's controls. The per-row
 * selectors are the sanctioned relative locators, declared once as named constants below.
 */
public class BrandWebhooksPage extends BasePage<BrandWebhooksPage> {

    // Relative to a webhook <tr>: its On/Off switch, its Test button, and its actions (kebab) menu.
    // The MUI Switch's <input> is opacity-0 (not "visible") — click the switch root span; read the
    // checked state from the input.
    private static final String TOGGLE_SWITCH_IN_ROW = ".//td[@data-column='enabled']//span[contains(@class,'MuiSwitch-root')]";
    private static final String TOGGLE_IN_ROW = ".//td[@data-column='enabled']//input";
    private static final String TEST_BTN_IN_ROW = ".//td[@data-column='actions']//button[normalize-space()='Test']";
    private static final String ACTIONS_MENU_IN_ROW =
            ".//td[@data-column='actions']//button[contains(@aria-label,'Actions for webhook')]";

    // --- sub-header / controls ---
    @FindBy(xpath = "//button[normalize-space()='Add Webhook']")
    private SelenideElement addWebhookButton;

    @FindBy(xpath = "//*[contains(normalize-space(),'No webhooks have been created yet')]")
    private SelenideElement emptyStateMessage;

    // --- webhooks table ---
    @FindBy(xpath = "//table")
    private SelenideElement table;

    @FindBy(xpath = "//table//thead//th")
    private ElementsCollection columnHeaders;

    @FindBy(xpath = "//table//tbody/tr")
    private ElementsCollection rows;

    @FindBy(xpath = "//table//tbody/tr//td[@data-column='name']")
    private ElementsCollection nameCells;

    // --- row actions menu items (rendered in a portal MuiMenu list) ---
    @FindBy(xpath = "//ul[contains(@class,'MuiMenu-list')]//li[normalize-space()='Edit']")
    private SelenideElement editMenuItem;

    @FindBy(xpath = "//ul[contains(@class,'MuiMenu-list')]//li[normalize-space()='Delete']")
    private SelenideElement deleteMenuItem;

    // --- filters ---
    @FindBy(xpath = "//button[.//*[normalize-space()='Filters']]")
    private SelenideElement filtersToggle;

    @FindBy(xpath = "//input[@placeholder='Search by name']")
    private SelenideElement filterNameInput;

    @FindBy(xpath = "//input[@placeholder='Search by URL']")
    private SelenideElement filterUrlInput;

    @FindBy(xpath = "//button[normalize-space()='Apply']")
    private SelenideElement applyButton;

    @FindBy(xpath = "//button[normalize-space()='Reset']")
    private SelenideElement resetButton;

    public BrandWebhooksPage(SelenideDriver driver) {
        super(driver);
    }

    // --- exposed elements (assertions live in the test) ---

    public SelenideElement addWebhookButton() {
        return addWebhookButton;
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

    /** The webhook-name cell whose text equals {@code name} — for presence/absence assertions. */
    public SelenideElement rowByName(String name) {
        return nameCells.findBy(Condition.exactText(name));
    }

    /** The On/Off switch input of the webhook {@code name} — assert its checked state (UI oracle). */
    public SelenideElement toggleInputByName(String name) {
        return rowTrByName(name).$(byXpath(TOGGLE_IN_ROW));
    }

    private SelenideElement rowTrByName(String name) {
        return rowByName(name).closest("tr");
    }

    // --- atomic navigation ---

    @Step("Open the Webhooks tab of brand {brandId}")
    public BrandWebhooksPage openForBrand(long brandId) {
        driver.open("/example/" + brandId + "?tab=integrations&integrationsTab=Webhooks");
        return this;
    }

    // --- atomic actions ---

    @Step("Click Add Webhook")
    public WebhookFormModalWindow clickAddWebhook() {
        addWebhookButton.shouldBe(visible).click();
        return new WebhookFormModalWindow(driver);
    }

    @Step("Open the actions menu of webhook {name}")
    public BrandWebhooksPage openActionsMenu(String name) {
        rowTrByName(name).$(byXpath(ACTIONS_MENU_IN_ROW)).shouldBe(visible).click();
        return this;
    }

    @Step("Click Edit on the webhook {name}")
    public WebhookFormModalWindow clickEditByName(String name) {
        openActionsMenu(name);
        editMenuItem.shouldBe(visible).click();
        return new WebhookFormModalWindow(driver);
    }

    @Step("Click Delete on the webhook {name}")
    public DeleteWebhookModalWindow clickDeleteByName(String name) {
        openActionsMenu(name);
        deleteMenuItem.shouldBe(visible).click();
        return new DeleteWebhookModalWindow(driver);
    }

    @Step("Click Test on the webhook {name}")
    public BrandWebhooksPage clickTestByName(String name) {
        rowTrByName(name).$(byXpath(TEST_BTN_IN_ROW)).shouldBe(visible).click();
        return this;
    }

    /** Click the On/Off switch of webhook {@code name}; opens the Turn-on/off confirmation dialog. */
    @Step("Toggle the On/Off switch of webhook {name}")
    public WebhookConfirmModalWindow clickToggleByName(String name) {
        rowTrByName(name).$(byXpath(TOGGLE_SWITCH_IN_ROW)).shouldBe(visible).click();
        return new WebhookConfirmModalWindow(driver);
    }

    @Step("Open the Filters form")
    public BrandWebhooksPage openFilters() {
        filtersToggle.shouldBe(visible).click();
        return this;
    }

    @Step("Type the webhook-name filter {value}")
    public BrandWebhooksPage filterByName(String value) {
        filterNameInput.shouldBe(visible).setValue(value);
        return this;
    }

    @Step("Type the webhook-URL filter {value}")
    public BrandWebhooksPage filterByUrl(String value) {
        filterUrlInput.shouldBe(visible).setValue(value);
        return this;
    }

    @Step("Apply the filters")
    public BrandWebhooksPage applyFilters() {
        applyButton.shouldBe(visible).click();
        return this;
    }

    @Step("Reset the filters")
    public BrandWebhooksPage resetFilters() {
        resetButton.shouldBe(visible).click();
        return this;
    }
}
