package io.example.qa.pages;

import com.codeborne.selenide.Condition;
import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.SelenideElement;
import io.example.qa.core.BasePage;
import io.example.qa.modalwindow.DeleteRuleSetModalWindow;
import io.qameta.allure.Step;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.FindBy;

import java.util.List;

import static com.codeborne.selenide.Condition.visible;
import static com.codeborne.selenide.Selectors.byXpath;

/**
 * The Rule Engine tab of a Brand in app (EXAMPLE-1426 / EXAMPLE-1562 / EXAMPLE-1563). It lives at
 * {@code /example/{id}?tab=rule-engine&ruleEngineTab=<tab>} and renders a three-way
 * {@code ToggleButtonGroup} (Status rules / Ranking rules / Lead queue rules — each a
 * {@code ToggleButton[aria-label]}, the active one carrying {@code aria-pressed='true'}), an
 * "Add set of rules" button, and a {@code @dnd-kit} sortable {@code MuiList} of rule-set rows. Each
 * row ({@code MuiListItem}) shows priority, name, an Active/Inactive {@code Chip}, the formatted
 * result and a {@code Stack} of three icon buttons ({@code aria-label='View rule'|'Edit rule'|
 * 'Delete rule'}).
 * <p>
 * Owns only locators (@FindBy) + atomic actions. A rule set is targeted by ANCHORING to the
 * {@code <li>} whose NAME cell equals the name (the name cell is the {@code <p>} whose immediate next
 * sibling is the status {@code Chip} — structural, not positional), then selecting that row's OWN
 * View / Edit / Delete button. The per-row selectors are the sanctioned relative locators, declared
 * once as named constants below.
 */
public class RuleEnginePage extends BasePage<RuleEnginePage> {

    /** Tab {@code aria-label}s — the {@code RuleEngineTab} enum string values from app. */
    public static final String TAB_STATUS = "Status rules";
    public static final String TAB_RANKING = "Ranking rules";
    public static final String TAB_LEAD_QUEUE = "Lead queue rules";

    // The name cell of a row: the <p> whose IMMEDIATE next sibling is the status Chip (the priority
    // <p> precedes the name <p>, not the Chip) — uniquely the rule-set name, no text, no index.
    private static final String NAME_CELL =
            "//li[contains(@class,'MuiListItem-root')]"
                    + "//p[following-sibling::*[1][contains(@class,'MuiChip-root')]]";

    // Relative to a rule-set <li>: its three action buttons, its status Chip, its dnd-kit drag handle.
    private static final String VIEW_BTN_IN_ROW = ".//button[@aria-label='View rule']";
    private static final String EDIT_BTN_IN_ROW = ".//button[@aria-label='Edit rule']";
    private static final String DELETE_BTN_IN_ROW = ".//button[@aria-label='Delete rule']";
    private static final String STATUS_CHIP_IN_ROW = ".//div[contains(@class,'MuiChip-root')]";
    private static final String DRAG_HANDLE_IN_ROW = ".//*[@aria-roledescription='sortable']";

    // --- tabs ---
    @FindBy(xpath = "//button[@aria-label='Status rules']")
    private SelenideElement statusTab;

    @FindBy(xpath = "//button[@aria-label='Ranking rules']")
    private SelenideElement rankingTab;

    @FindBy(xpath = "//button[@aria-label='Lead queue rules']")
    private SelenideElement leadQueueTab;

    // --- sub-header / controls ---
    @FindBy(xpath = "//button[normalize-space()='Add set of rules']")
    private SelenideElement addSetButton;

    @FindBy(xpath = "//*[contains(normalize-space(),'No rule sets have been created yet')]")
    private SelenideElement emptyStateMessage;

    // --- rule-set rows + name cells ---
    @FindBy(xpath = "//li[contains(@class,'MuiListItem-root')]")
    private ElementsCollection rows;

    @FindBy(xpath = NAME_CELL)
    private ElementsCollection nameCells;

    public RuleEnginePage(SelenideDriver driver) {
        super(driver);
    }

    // --- exposed elements (assertions live in the test) ---

    public SelenideElement addSetButton() {
        return addSetButton;
    }

    public SelenideElement emptyState() {
        return emptyStateMessage;
    }

    public ElementsCollection rows() {
        return rows;
    }

    public ElementsCollection nameCells() {
        return nameCells;
    }

    public SelenideElement statusTab() {
        return statusTab;
    }

    public SelenideElement rankingTab() {
        return rankingTab;
    }

    public SelenideElement leadQueueTab() {
        return leadQueueTab;
    }

    /** The rule-set-name cell whose text equals {@code name} — for presence/absence assertions. */
    public SelenideElement rowByName(String name) {
        return nameCells.findBy(Condition.exactText(name));
    }

    /** The Active/Inactive status Chip of rule set {@code name} — assert its text (UI oracle). */
    public SelenideElement statusChipByName(String name) {
        return rowLiByName(name).$(byXpath(STATUS_CHIP_IN_ROW));
    }

    private SelenideElement rowLiByName(String name) {
        return rowByName(name).closest("li");
    }

    // --- atomic navigation ---

    @Step("Open the Rule Engine tab ({tab}) of brand {brandId}")
    public RuleEnginePage openForBrand(long brandId, String tab) {
        driver.open("/example/" + brandId + "?tab=rule-engine&ruleEngineTab=" + tab.replace(" ", "%20"));
        return this;
    }

    @Step("Switch to the {tab} tab")
    public RuleEnginePage openTab(String tab) {
        tabButton(tab).shouldBe(visible).click();
        return this;
    }

    private SelenideElement tabButton(String tab) {
        switch (tab) {
            case TAB_STATUS:
                return statusTab;
            case TAB_RANKING:
                return rankingTab;
            case TAB_LEAD_QUEUE:
                return leadQueueTab;
            default:
                throw new IllegalArgumentException("Unknown Rule Engine tab: " + tab);
        }
    }

    // --- atomic actions ---

    @Step("Click Add set of rules")
    public RuleSetFormPage clickAddSetOfRules() {
        addSetButton.shouldBe(visible).click();
        return new RuleSetFormPage(driver);
    }

    @Step("Click View on the rule set {name}")
    public RuleSetFormPage clickViewByName(String name) {
        rowLiByName(name).$(byXpath(VIEW_BTN_IN_ROW)).shouldBe(visible).click();
        return new RuleSetFormPage(driver);
    }

    @Step("Click Edit on the rule set {name}")
    public RuleSetFormPage clickEditByName(String name) {
        rowLiByName(name).$(byXpath(EDIT_BTN_IN_ROW)).shouldBe(visible).click();
        return new RuleSetFormPage(driver);
    }

    @Step("Click Delete on the rule set {name}")
    public DeleteRuleSetModalWindow clickDeleteByName(String name) {
        rowLiByName(name).$(byXpath(DELETE_BTN_IN_ROW)).shouldBe(visible).click();
        return new DeleteRuleSetModalWindow(driver);
    }

    /** The rule-set names in display order (top to bottom) — the ordering oracle for sort / drag tests. */
    public List<String> orderedNames() {
        return nameCells.texts();
    }

    /**
     * Drag the {@code fromName} rule set onto {@code toName} via its dnd-kit drag handle (PointerSensor).
     * Uses W3C pointer actions (press → move over target → small nudge → release) so dnd-kit registers
     * the move. Returns this page; the test asserts the new order (UI) and the persisted priority (API).
     */
    @Step("Drag the rule set {fromName} onto {toName}")
    public RuleEnginePage reorderByDrag(String fromName, String toName) {
        SelenideElement fromHandle = rowLiByName(fromName).$(byXpath(DRAG_HANDLE_IN_ROW)).shouldBe(visible);
        SelenideElement toHandle = rowLiByName(toName).$(byXpath(DRAG_HANDLE_IN_ROW)).shouldBe(visible);
        new Actions(driver.getWebDriver())
                .moveToElement(fromHandle).clickAndHold()
                .moveByOffset(0, 5)
                .moveToElement(toHandle)
                .moveByOffset(0, 5)
                .release()
                .perform();
        return this;
    }
}
