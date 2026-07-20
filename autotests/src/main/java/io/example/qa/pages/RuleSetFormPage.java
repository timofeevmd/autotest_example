package io.example.qa.pages;

import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.SelenideElement;
import io.example.qa.core.BasePage;
import io.example.qa.modalwindow.CountryListModal;
import io.example.qa.modalwindow.RuleSetConfirmModalWindow;
import io.qameta.allure.Step;
import org.openqa.selenium.Keys;
import org.openqa.selenium.support.FindBy;

import static com.codeborne.selenide.Condition.visible;
import static com.codeborne.selenide.Selectors.byXpath;

/**
 * The inline "Create rule set" / "Edit rule set" / "View rule set" form of the Rule Engine page
 * (app {@code RuleSetForm}). It is NOT a portal dialog — it is an MUI {@code Paper} that REPLACES
 * the list region (the route gains {@code &ruleSetId=&mode=create|edit|view}). It carries the
 * "Rule set name *" text field, an Active/Inactive {@code Switch}, a Rules section and a Results
 * section (each a dynamic field array: a "Rule *"/"Result *" {@code Select} that reveals type-specific
 * sub-fields), and the footer Cancel + Create/Save buttons.
 * <p>
 * Selects are MUI {@code Select}s scoped by their {@code InputLabel} text; their options are picked
 * from the single open {@code MuiMenu-list} by a relative descent (the sanctioned exception). Each
 * select label is distinct ("Rule *", "Condition", "Result *", "Action") so no positional locator is
 * needed. Submitting is two steps by design: {@link #clickCreate()} / {@link #clickSave()} opens the
 * {@link RuleSetConfirmModalWindow}; the test then confirms there. One user action per method.
 */
public class RuleSetFormPage extends BasePage<RuleSetFormPage> {

    // An option in the currently-open Select menu (relative descent from the open menu list).
    private static final String OPTION_IN_MENU = ".//li[normalize-space()=%s]";

    // The Rules-section "Add" button precedes the "THEN" divider; the Results-section one follows it.
    private static final String RULES_ADD_BTN = "//button[normalize-space()='Add'][following::*[normalize-space()='THEN']]";
    private static final String RESULTS_ADD_BTN = "//button[normalize-space()='Add'][preceding::*[normalize-space()='THEN']]";
    // The empty (freshly appended) rule/result type select. After "Add" the Add button is hidden (an
    // empty row exists) and an empty MUI Select renders a zero-width space (so a "no text" predicate
    // can't find it). Anchor instead on stable layout landmarks: the appended rule select is the LAST
    // select before the "THEN" divider; the appended result select is the LAST select before the
    // footer "Cancel" button. "[1]" on the reverse 'preceding' axis = nearest, not a positional index.
    private static final String EMPTY_RULE_SELECT =
            "//p[normalize-space()='THEN']/preceding::div[contains(@class,'MuiSelect-select')][1]";
    private static final String EMPTY_RESULT_SELECT =
            "//button[normalize-space()='Cancel']/preceding::div[contains(@class,'MuiSelect-select')][1]";

    @FindBy(xpath = "//div[contains(@class,'MuiTextField-root')]"
            + "[.//label[starts-with(normalize-space(.),'Rule set name')]]//input")
    private SelenideElement nameInput;

    // The name field's inline helper text (FE Zod errors: "Too long" / "Already exists" / "Split …").
    @FindBy(xpath = "//div[contains(@class,'MuiTextField-root')]"
            + "[.//label[starts-with(normalize-space(.),'Rule set name')]]"
            + "//p[contains(@class,'MuiFormHelperText-root')]")
    private SelenideElement nameError;

    // The Active/Inactive status switch (the only Switch on the form).
    @FindBy(xpath = "//span[contains(@class,'MuiSwitch-root')]//input")
    private SelenideElement statusSwitchInput;

    @FindBy(xpath = "//span[contains(@class,'MuiSwitch-root')]")
    private SelenideElement statusSwitch;

    // The rule-type / result-type / sub-field selects, scoped by their distinct InputLabel.
    @FindBy(xpath = "//div[contains(@class,'MuiFormControl-root')][.//label[normalize-space(.)='Rule *']]"
            + "//div[contains(@class,'MuiSelect-select')]")
    private SelenideElement ruleTypeSelect;

    @FindBy(xpath = "//div[contains(@class,'MuiFormControl-root')][.//label[normalize-space(.)='Result *']]"
            + "//div[contains(@class,'MuiSelect-select')]")
    private SelenideElement resultTypeSelect;

    @FindBy(xpath = "//div[contains(@class,'MuiFormControl-root')][.//label[normalize-space(.)='Condition']]"
            + "//div[contains(@class,'MuiSelect-select')]")
    private SelenideElement conditionSelect;

    @FindBy(xpath = "//div[contains(@class,'MuiFormControl-root')][.//label[normalize-space(.)='Action']]"
            + "//div[contains(@class,'MuiSelect-select')]")
    private SelenideElement actionSelect;

    @FindBy(xpath = "//div[contains(@class,'MuiTextField-root')]"
            + "[.//label[normalize-space(.)='Number of calls']]//input")
    private SelenideElement numberOfCallsInput;

    @FindBy(xpath = "//div[contains(@class,'MuiTextField-root')][.//label[normalize-space(.)='Value']]//input")
    private SelenideElement rankValueInput;

    // The "Lead rank" rule's integer input is labelled "Rank number" (distinct from "Number of calls").
    @FindBy(xpath = "//div[contains(@class,'MuiTextField-root')]"
            + "[.//label[normalize-space(.)='Rank number']]//input")
    private SelenideElement rankNumberInput;

    // The "Assign lead to lead queue" result reveals a "Lead Queue" Select listing the brand's queues.
    @FindBy(xpath = "//div[contains(@class,'MuiFormControl-root')][.//label[normalize-space(.)='Lead Queue']]"
            + "//div[contains(@class,'MuiSelect-select')]")
    private SelenideElement leadQueueSelect;

    // --- is / is not radio (Country / Status / Marketing Source rules) — click the FormControlLabel ---
    @FindBy(xpath = "//label[contains(@class,'MuiFormControlLabel-root')][normalize-space()='is']")
    private SelenideElement radioIs;

    @FindBy(xpath = "//label[contains(@class,'MuiFormControlLabel-root')][normalize-space()='is not']")
    private SelenideElement radioIsNot;

    // --- status-picker comboboxes (Previous Status / New Status / Status), scoped by InputLabel ---
    @FindBy(xpath = "//div[contains(@class,'MuiFormControl-root')][.//label[normalize-space(.)='Previous Status']]"
            + "//div[contains(@class,'MuiSelect-select')]")
    private SelenideElement previousStatusSelect;

    @FindBy(xpath = "//div[contains(@class,'MuiFormControl-root')][.//label[normalize-space(.)='New Status']]"
            + "//div[contains(@class,'MuiSelect-select')]")
    private SelenideElement newStatusSelect;

    @FindBy(xpath = "//div[contains(@class,'MuiFormControl-root')][.//label[normalize-space(.)='Status']]"
            + "//div[contains(@class,'MuiSelect-select')]")
    private SelenideElement statusSelect;

    // Lead age: a "Lead age" period select (Months/Days/...) ; Lock lead: a "Period" select.
    @FindBy(xpath = "//div[contains(@class,'MuiFormControl-root')][.//label[normalize-space(.)='Lead age']]"
            + "//div[contains(@class,'MuiSelect-select')]")
    private SelenideElement leadAgePeriodSelect;

    @FindBy(xpath = "//div[contains(@class,'MuiFormControl-root')][.//label[normalize-space(.)='Period']]"
            + "//div[contains(@class,'MuiSelect-select')]")
    private SelenideElement lockPeriodSelect;

    // Lead age / Lock lead integer input, both labelled "Number" (only one present per atomic test).
    @FindBy(xpath = "//div[contains(@class,'MuiTextField-root')][.//label[normalize-space(.)='Number']]//input")
    private SelenideElement numberInput;

    // Marketing Source rule text input.
    @FindBy(xpath = "//div[contains(@class,'MuiTextField-root')]"
            + "[.//label[normalize-space(.)='Marketing Source']]//input")
    private SelenideElement marketingSourceInput;

    // Country rule: the "Add" (empty) / "Edit" button beside the readonly "(Country)" field opens the modal.
    @FindBy(xpath = "//div[contains(@class,'MuiBox-root')][.//input[@placeholder='(Country)']]"
            + "//button[normalize-space()='Add' or normalize-space()='Edit']")
    private SelenideElement countryTriggerButton;

    // The MUI tooltip text that appears on hover of an info icon (role=tooltip).
    @FindBy(xpath = "//div[contains(@class,'MuiTooltip-tooltip')]")
    private SelenideElement tooltip;

    // The "Lead age" rule info icon — the help svg immediately following the "Lead age" FormControl
    // (MUI emits no data-testid here, so anchor structurally on the labelled control's next svg sibling).
    @FindBy(xpath = "//div[contains(@class,'MuiFormControl-root')][.//label[normalize-space(.)='Lead age']]"
            + "/following-sibling::*[name()='svg'][1]")
    private SelenideElement leadAgeInfoIcon;

    // The "Lock lead" result info icon — the help svg immediately following the "Period" FormControl.
    @FindBy(xpath = "//div[contains(@class,'MuiFormControl-root')][.//label[normalize-space(.)='Period']]"
            + "/following-sibling::*[name()='svg'][1]")
    private SelenideElement lockInfoIcon;

    // The currently open Select option menu (only one is ever open at a time).
    @FindBy(xpath = "//ul[contains(@class,'MuiMenu-list')]")
    private SelenideElement openMenu;

    @FindBy(xpath = "//ul[contains(@class,'MuiMenu-list')]/li")
    private ElementsCollection openMenuOptions;

    @FindBy(xpath = RULES_ADD_BTN)
    private SelenideElement addRuleButton;

    @FindBy(xpath = RESULTS_ADD_BTN)
    private SelenideElement addResultButton;

    @FindBy(xpath = EMPTY_RULE_SELECT)
    private SelenideElement emptyRuleSelect;

    @FindBy(xpath = EMPTY_RESULT_SELECT)
    private SelenideElement emptyResultSelect;

    // The Rules / Results "Add" buttons (within their bordered sections, before the THEN divider).
    @FindBy(xpath = "//button[normalize-space()='Cancel']")
    private SelenideElement cancelButton;

    // The form's primary submit button — "Create" (create) or "Save" (edit); the only submit in a <form>.
    @FindBy(xpath = "//form//button[@type='submit']")
    private SelenideElement submitButton;

    // The read-only View-mode header name (Typography h5) + Back button.
    @FindBy(xpath = "//button[normalize-space()='Back']")
    private SelenideElement backButton;

    @FindBy(xpath = "//*[contains(@class,'MuiTypography-h5')]")
    private SelenideElement viewName;

    public RuleSetFormPage(SelenideDriver driver) {
        super(driver);
    }

    // --- exposed elements (assertions live in the test) ---

    public SelenideElement nameInput() {
        return nameInput;
    }

    public SelenideElement nameError() {
        return nameError;
    }

    public SelenideElement submitButton() {
        return submitButton;
    }

    public SelenideElement statusSwitchInput() {
        return statusSwitchInput;
    }

    public SelenideElement ruleTypeSelect() {
        return ruleTypeSelect;
    }

    public SelenideElement viewName() {
        return viewName;
    }

    // --- atomic actions: one user action per method ---

    @Step("Enter the rule set name {value}")
    public RuleSetFormPage setName(String value) {
        clearAndType(nameInput, value);
        return this;
    }

    @Step("Toggle the Active/Inactive status switch")
    public RuleSetFormPage toggleStatus() {
        statusSwitch.shouldBe(visible).click();
        return this;
    }

    @Step("Select the rule type {label}")
    public RuleSetFormPage selectRuleType(String label) {
        openAndPick(ruleTypeSelect, label);
        return this;
    }

    @Step("Select the result type {label}")
    public RuleSetFormPage selectResultType(String label) {
        openAndPick(resultTypeSelect, label);
        return this;
    }

    @Step("Select the condition operator {label}")
    public RuleSetFormPage selectCondition(String label) {
        openAndPick(conditionSelect, label);
        return this;
    }

    @Step("Select the rank action {label}")
    public RuleSetFormPage selectAction(String label) {
        openAndPick(actionSelect, label);
        return this;
    }

    @Step("Enter the number of calls {value}")
    public RuleSetFormPage setNumberOfCalls(String value) {
        clearAndType(numberOfCallsInput, value);
        return this;
    }

    @Step("Enter the rank value {value}")
    public RuleSetFormPage setRankValue(String value) {
        clearAndType(rankValueInput, value);
        return this;
    }

    @Step("Enter the rank number {value}")
    public RuleSetFormPage setRankNumber(String value) {
        clearAndType(rankNumberInput, value);
        return this;
    }

    @Step("Select the lead queue {label}")
    public RuleSetFormPage selectLeadQueue(String label) {
        openAndPick(leadQueueSelect, label);
        return this;
    }

    // --- is/is not radio + status/country/marketing/lead-age/lock sub-fields ---

    @Step("Choose the 'is' radio option")
    public RuleSetFormPage selectIs() {
        radioIs.shouldBe(visible).click();
        return this;
    }

    @Step("Choose the 'is not' radio option")
    public RuleSetFormPage selectIsNot() {
        radioIsNot.shouldBe(visible).click();
        return this;
    }

    /** Open the Previous Status picker and select the first available status; returns its name. */
    @Step("Select the first Previous Status option")
    public String selectFirstPreviousStatus() {
        return openAndPickFirst(previousStatusSelect);
    }

    /** Open the Status picker (Queue 'Status' rule or Status 'Change status' result) and pick the first. */
    @Step("Select the first Status option")
    public String selectFirstStatus() {
        return openAndPickFirst(statusSelect);
    }

    @Step("Enter the Marketing Source {value}")
    public RuleSetFormPage setMarketingSource(String value) {
        clearAndType(marketingSourceInput, value);
        return this;
    }

    @Step("Select the Lead age period {label}")
    public RuleSetFormPage selectLeadAgePeriod(String label) {
        openAndPick(leadAgePeriodSelect, label);
        return this;
    }

    @Step("Select the Lock-lead period {label}")
    public RuleSetFormPage selectLockPeriod(String label) {
        openAndPick(lockPeriodSelect, label);
        return this;
    }

    @Step("Enter the number {value}")
    public RuleSetFormPage setNumber(String value) {
        clearAndType(numberInput, value);
        return this;
    }

    @Step("Open the country list modal")
    public CountryListModal openCountryModal() {
        countryTriggerButton.shouldBe(visible).click();
        return new CountryListModal(driver);
    }

    @Step("Hover the Lead age info icon")
    public RuleSetFormPage hoverLeadAgeInfo() {
        leadAgeInfoIcon.shouldBe(visible).hover();
        return this;
    }

    @Step("Hover the Lock-lead info icon")
    public RuleSetFormPage hoverLockInfo() {
        lockInfoIcon.shouldBe(visible).hover();
        return this;
    }

    public SelenideElement tooltip() {
        return tooltip;
    }

    public SelenideElement addRuleButton() {
        return addRuleButton;
    }

    public SelenideElement addResultButton() {
        return addResultButton;
    }

    public SelenideElement numberOfCallsInput() {
        return numberOfCallsInput;
    }

    /** Open an MUI Select and click its FIRST option; returns the option text. Closes the menu if it stays open. */
    private String openAndPickFirst(SelenideElement select) {
        select.shouldBe(visible).click();
        SelenideElement first = openMenuOptions.first().shouldBe(visible);
        String text = first.getText().trim();
        first.click();
        if (openMenu.is(visible)) {
            openMenu.sendKeys(Keys.ESCAPE);   // multiselect keeps the menu open — dismiss it
        }
        return text;
    }

    @Step("Click Create on the rule set form")
    public RuleSetConfirmModalWindow clickCreate() {
        submitButton.shouldBe(visible).click();
        return new RuleSetConfirmModalWindow(driver);
    }

    @Step("Click Save on the rule set form")
    public RuleSetConfirmModalWindow clickSave() {
        submitButton.shouldBe(visible).click();
        return new RuleSetConfirmModalWindow(driver);
    }

    @Step("Click Cancel on the rule set form")
    public RuleEnginePage clickCancel() {
        cancelButton.shouldBe(visible).click();
        return new RuleEnginePage(driver);
    }

    // --- dropdown inspection (decision-table coverage: option catalogue + removal/exclusivity) ---

    @Step("Open the rule-type dropdown")
    public RuleSetFormPage openRuleTypeMenu() {
        ruleTypeSelect.shouldBe(visible).click();
        return this;
    }

    @Step("Open the result-type dropdown")
    public RuleSetFormPage openResultTypeMenu() {
        resultTypeSelect.shouldBe(visible).click();
        return this;
    }

    @Step("Click Add in the Rules section")
    public RuleSetFormPage clickAddRule() {
        addRuleButton.shouldBe(visible).click();
        return this;
    }

    @Step("Click Add in the Results section")
    public RuleSetFormPage clickAddResult() {
        addResultButton.shouldBe(visible).click();
        return this;
    }

    @Step("Open the newly added (empty) rule-type dropdown")
    public RuleSetFormPage openEmptyRuleMenu() {
        emptyRuleSelect.shouldBe(visible).click();
        return this;
    }

    @Step("Open the newly added (empty) result-type dropdown")
    public RuleSetFormPage openEmptyResultMenu() {
        emptyResultSelect.shouldBe(visible).click();
        return this;
    }

    /** An option element in the currently open Select menu — for presence/absence assertions. */
    public SelenideElement menuOption(String text) {
        return openMenu.$(byXpath(String.format(OPTION_IN_MENU, quote(text))));
    }

    /** All option elements in the currently open Select menu — for count assertions. */
    public ElementsCollection menuOptions() {
        return openMenuOptions;
    }

    @Step("Click Back from the View form")
    public RuleEnginePage clickBack() {
        backButton.shouldBe(visible).click();
        return new RuleEnginePage(driver);
    }

    /** Open an MUI Select and click the option whose label equals {@code optionText} in the open menu. */
    private void openAndPick(SelenideElement select, String optionText) {
        select.shouldBe(visible).click();
        openMenu.shouldBe(visible)
                .$(byXpath(String.format(OPTION_IN_MENU, quote(optionText))))
                .shouldBe(visible)
                .click();
    }

    /**
     * Replace a controlled MUI/React input's content: select the whole line (End, Shift+Home) and
     * Delete so React's onChange clears, then type so onChange validation fires (Selenide
     * {@code setValue("")} does not clear React-managed state).
     */
    private void clearAndType(SelenideElement field, String value) {
        field.shouldBe(visible).click();
        field.sendKeys(Keys.END);
        field.sendKeys(Keys.chord(Keys.SHIFT, Keys.HOME));
        field.sendKeys(Keys.DELETE);
        field.sendKeys(value);
    }

    /** XPath string literal — wrap in single quotes (option labels here contain no apostrophes). */
    private static String quote(String s) {
        return "'" + s + "'";
    }
}
