package io.example.qa.pages;

import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.SelenideElement;
import io.example.qa.core.BasePage;
import io.example.qa.data.UiText;
import io.example.qa.modalwindow.SaveSettingsConfirmModalWindow;
import io.example.qa.modalwindow.UnsavedChangesModalWindow;
import io.qameta.allure.Step;
import org.openqa.selenium.Keys;
import org.openqa.selenium.support.FindBy;

import static com.codeborne.selenide.Condition.attribute;
import static com.codeborne.selenide.Condition.disabled;
import static com.codeborne.selenide.Condition.enabled;
import static com.codeborne.selenide.Condition.exactText;
import static com.codeborne.selenide.Condition.value;
import static com.codeborne.selenide.Condition.visible;

/**
 * The GLOBAL Progressive Dialer settings page of app (EXAMPLE-2054 / EXAMPLE-2056), at
 * {@code /example} (NOT brand-scoped). One form: a master enable {@code Switch} (label
 * "Progressive Dialer" + an Active/Disabled status {@code Chip}); a "Pacing behavior" section (Dial
 * ratio + Basic/Progressive mode {@code Chip}, Target abandon rate); a "Call timing" section (Waiting
 * period, Max dial duration); a "Safeguard" section (Small-pool guard, Cold-start ramp, Abandon-rate
 * safeguard — each a toggle gating its number field(s)); and Save / Discard buttons. Save opens a
 * {@link SaveSettingsConfirmModalWindow}; an in-app navigation away from a dirty form opens an
 * {@link UnsavedChangesModalWindow}.
 * <p>
 * app sets NO {@code data-testid}/{@code name} and only auto-generated MUI {@code id}s on these
 * controls (verified against the live stage DOM), so a field is anchored by its visible label text to
 * the nearest enclosing row, then the row's {@code input[type=number]} / {@code MuiSwitch-root} is
 * selected — the sanctioned label-anchored form-field locator (same pattern as
 * {@code SipTrunkFormPage}). The master toggle is anchored on its unique description sentence (the
 * label "Progressive Dialer" also appears as the page title). Each number field carries
 * {@code aria-invalid} ("true" when its value is rejected) and a sibling helper {@code <p>} showing the
 * inline error (or the range hint when valid) — both are read structurally from the field's input via
 * Selenide navigation (no raw locator in a method body). Text is read ONLY to verify the error message.
 */
public class ProgressiveDialerSettingsPage extends BasePage<ProgressiveDialerSettingsPage> {

    // A number field: the input[type=number] inside the nearest row enclosing the given label text.
    private static final String NUM_PRE = "//*[normalize-space(text())='";
    private static final String NUM_POST = "']/ancestor::div[.//input[@type='number']][1]//input[@type='number']";

    // A toggle: the MuiSwitch-root inside the nearest row enclosing the given label text.
    private static final String SW_PRE = "//*[normalize-space(text())='";
    private static final String SW_POST = "']/ancestor::div[.//span[contains(@class,'MuiSwitch-root')]][1]//span[contains(@class,'MuiSwitch-root')]";

    // Row-anchored relative descents (the sanctioned exception): from a @FindBy element, navigate via a
    // RELATIVE constant. The hidden checkbox carries the switch state; the helper <p> is the sibling of
    // the field's TextField wrapper and shows the inline error (red) or the range hint.
    private static final String SWITCH_CHECKBOX = ".//input[@type='checkbox']";
    private static final String TEXTFIELD_CSS = ".MuiTextField-root";

    // --- section landmarks ---
    @FindBy(xpath = "//*[contains(@class,'MuiTypography-overline')][normalize-space()='Pacing behavior']")
    private SelenideElement pacingSection;

    @FindBy(xpath = "//*[contains(@class,'MuiTypography-overline')][normalize-space()='Call timing']")
    private SelenideElement callTimingSection;

    @FindBy(xpath = "//*[contains(@class,'MuiTypography-overline')][normalize-space()='Safeguard']")
    private SelenideElement safeguardSection;

    // --- master toggle + status/mode chips ---
    // Anchored on the master row's unique description (the label "Progressive Dialer" clashes with the title).
    @FindBy(xpath = "//*[contains(normalize-space(.),'the pacing engine places outbound calls automatically')]"
            + "/ancestor::div[.//span[contains(@class,'MuiSwitch-root')]][1]//span[contains(@class,'MuiSwitch-root')]")
    private SelenideElement masterSwitch;

    @FindBy(xpath = "//div[contains(@class,'MuiChip-root')][.//*[normalize-space()='Active' or normalize-space()='Disabled']]")
    private SelenideElement statusChip;

    @FindBy(xpath = "//div[contains(@class,'MuiChip-root')][.//*[normalize-space()='Basic' or normalize-space()='Progressive']]")
    private SelenideElement modeChip;

    // --- pacing inputs ---
    @FindBy(xpath = NUM_PRE + "Dial ratio" + NUM_POST)
    private SelenideElement dialRatioInput;

    @FindBy(xpath = NUM_PRE + "Target abandon rate" + NUM_POST)
    private SelenideElement targetAbandonRateInput;

    // --- timing inputs ---
    @FindBy(xpath = NUM_PRE + "Waiting period" + NUM_POST)
    private SelenideElement waitingPeriodInput;

    @FindBy(xpath = NUM_PRE + "Max dial duration" + NUM_POST)
    private SelenideElement maxDialDurationInput;

    // --- safeguard toggles ---
    @FindBy(xpath = SW_PRE + "Small-pool guard" + SW_POST)
    private SelenideElement smallPoolSwitch;

    @FindBy(xpath = SW_PRE + "Cold-start ramp" + SW_POST)
    private SelenideElement coldStartSwitch;

    @FindBy(xpath = SW_PRE + "Abandon-rate safeguard" + SW_POST)
    private SelenideElement abandonRateSwitch;

    // --- safeguard inputs ---
    @FindBy(xpath = NUM_PRE + "Min Ready Agents" + NUM_POST)
    private SelenideElement minReadyAgentsInput;

    @FindBy(xpath = NUM_PRE + "Min Connected Calls" + NUM_POST)
    private SelenideElement minConnectedCallsInput;

    @FindBy(xpath = NUM_PRE + "Effective Ratio cap" + NUM_POST)
    private SelenideElement effectiveRatioCapInput;

    @FindBy(xpath = NUM_PRE + "Recovery duration" + NUM_POST)
    private SelenideElement recoveryDurationInput;

    // --- form buttons (excluded from any open dialog) ---
    @FindBy(xpath = "//button[normalize-space()='Save'][not(ancestor::div[@role='dialog'])]")
    private SelenideElement saveButton;

    @FindBy(xpath = "//button[normalize-space()='Discard'][not(ancestor::div[@role='dialog'])]")
    private SelenideElement discardButton;

    // In-app sidebar link used to trigger the unsaved-changes guard (a hard URL change would only raise
    // the native beforeunload prompt; the React UnsavedChangesDialog fires on an in-app navigation).
    @FindBy(xpath = "//a[@href='/example']")
    private SelenideElement customersNavLink;

    public ProgressiveDialerSettingsPage(SelenideDriver driver) {
        super(driver);
    }

    /**
     * The validated numeric fields of the form. Lets a test address a field by NAME (never by a DOM
     * handle) so the page object stays the only thing that touches the DOM.
     */
    public enum Field {
        DIAL_RATIO, TARGET_ABANDON, WAITING_PERIOD, MAX_DIAL_DURATION,
        MIN_READY_AGENTS, MIN_CONNECTED_CALLS, EFFECTIVE_RATIO_CAP, RECOVERY_DURATION
    }

    private SelenideElement input(Field field) {
        switch (field) {
            case DIAL_RATIO:          return dialRatioInput;
            case TARGET_ABANDON:      return targetAbandonRateInput;
            case WAITING_PERIOD:      return waitingPeriodInput;
            case MAX_DIAL_DURATION:   return maxDialDurationInput;
            case MIN_READY_AGENTS:    return minReadyAgentsInput;
            case MIN_CONNECTED_CALLS: return minConnectedCallsInput;
            case EFFECTIVE_RATIO_CAP: return effectiveRatioCapInput;
            case RECOVERY_DURATION:   return recoveryDurationInput;
            default: throw new IllegalArgumentException("Unmapped field: " + field);
        }
    }

    // --- navigation ---

    @Step("Open the Progressive Dialer settings page")
    public ProgressiveDialerSettingsPage open() {
        driver.open("/example");
        return this;
    }

    @Step("Navigate to Customers via the sidebar")
    public ProgressiveDialerSettingsPage clickCustomersNav() {
        customersNavLink.shouldBe(visible).click();
        return this;
    }

    // --- exposed elements (assertions live in the test) ---

    public SelenideElement pacingSection() {
        return pacingSection;
    }

    public SelenideElement callTimingSection() {
        return callTimingSection;
    }

    public SelenideElement safeguardSection() {
        return safeguardSection;
    }

    public SelenideElement statusChip() {
        return statusChip;
    }

    public SelenideElement modeChip() {
        return modeChip;
    }

    public SelenideElement saveButton() {
        return saveButton;
    }

    public SelenideElement discardButton() {
        return discardButton;
    }

    public SelenideElement dialRatioInput() {
        return dialRatioInput;
    }

    public SelenideElement targetAbandonRateInput() {
        return targetAbandonRateInput;
    }

    public SelenideElement waitingPeriodInput() {
        return waitingPeriodInput;
    }

    public SelenideElement maxDialDurationInput() {
        return maxDialDurationInput;
    }

    public SelenideElement minReadyAgentsInput() {
        return minReadyAgentsInput;
    }

    public SelenideElement minConnectedCallsInput() {
        return minConnectedCallsInput;
    }

    public SelenideElement effectiveRatioCapInput() {
        return effectiveRatioCapInput;
    }

    public SelenideElement recoveryDurationInput() {
        return recoveryDurationInput;
    }

    public SelenideElement masterSwitch() {
        return masterSwitch;
    }

    public SelenideElement smallPoolSwitch() {
        return smallPoolSwitch;
    }

    public SelenideElement coldStartSwitch() {
        return coldStartSwitch;
    }

    public SelenideElement abandonRateSwitch() {
        return abandonRateSwitch;
    }

    /**
     * The inline helper {@code <p>} sibling of a number field's {@code MuiTextField-root} wrapper —
     * shows the Zod error when the value is rejected, the range hint when valid. Internal: tests verify
     * the message through the fluent {@code shouldRejectValue}/{@code shouldRequireValue} methods.
     */
    private SelenideElement helper(SelenideElement numberInput) {
        return numberInput.closest(TEXTFIELD_CSS).sibling(0);
    }

    /** Whether a switch (master or a guard) is currently ON — reads its hidden checkbox state. */
    public boolean isOn(SelenideElement switchRoot) {
        return switchRoot.$x(SWITCH_CHECKBOX).isSelected();
    }

    // --- atomic actions: one user action per method ---

    @Step("Toggle the master Progressive Dialer switch")
    public ProgressiveDialerSettingsPage toggleMaster() {
        masterSwitch.shouldBe(visible).scrollIntoView("{block: 'center'}").click();
        return this;
    }

    /** Ensure the master toggle is ON (so the pacing/safeguard fields are editable) WITHOUT saving. */
    @Step("Ensure the master Progressive Dialer toggle is ON")
    public ProgressiveDialerSettingsPage ensureMasterOn() {
        masterSwitch.shouldBe(visible);
        if (!isOn(masterSwitch)) {
            toggleMaster();
        }
        return this;
    }

    @Step("Toggle the Small-pool guard switch")
    public ProgressiveDialerSettingsPage toggleSmallPool() {
        smallPoolSwitch.shouldBe(visible).scrollIntoView("{block: 'center'}").click();
        return this;
    }

    @Step("Toggle the Cold-start ramp switch")
    public ProgressiveDialerSettingsPage toggleColdStart() {
        coldStartSwitch.shouldBe(visible).scrollIntoView("{block: 'center'}").click();
        return this;
    }

    @Step("Toggle the Abandon-rate safeguard switch")
    public ProgressiveDialerSettingsPage toggleAbandonRate() {
        abandonRateSwitch.shouldBe(visible).scrollIntoView("{block: 'center'}").click();
        return this;
    }

    /** Ensure a guard toggle is ON (so its dependent number field is editable) WITHOUT saving. */
    public ProgressiveDialerSettingsPage ensureGuardOn(SelenideElement guardSwitch) {
        guardSwitch.shouldBe(visible).scrollIntoView("{block: 'center'}");
        if (!isOn(guardSwitch)) {
            guardSwitch.click();
        }
        return this;
    }

    @Step("Set Dial ratio to {value}")
    public ProgressiveDialerSettingsPage setDialRatio(String value) {
        clearAndType(dialRatioInput, value);
        return this;
    }

    @Step("Set Target abandon rate to {value}")
    public ProgressiveDialerSettingsPage setTargetAbandonRate(String value) {
        clearAndType(targetAbandonRateInput, value);
        return this;
    }

    @Step("Set Waiting period to {value}")
    public ProgressiveDialerSettingsPage setWaitingPeriod(String value) {
        clearAndType(waitingPeriodInput, value);
        return this;
    }

    @Step("Set Max dial duration to {value}")
    public ProgressiveDialerSettingsPage setMaxDialDuration(String value) {
        clearAndType(maxDialDurationInput, value);
        return this;
    }

    @Step("Set Min Ready Agents to {value}")
    public ProgressiveDialerSettingsPage setMinReadyAgents(String value) {
        clearAndType(minReadyAgentsInput, value);
        return this;
    }

    @Step("Set Min Connected Calls to {value}")
    public ProgressiveDialerSettingsPage setMinConnectedCalls(String value) {
        clearAndType(minConnectedCallsInput, value);
        return this;
    }

    @Step("Set Effective Ratio cap to {value}")
    public ProgressiveDialerSettingsPage setEffectiveRatioCap(String value) {
        clearAndType(effectiveRatioCapInput, value);
        return this;
    }

    @Step("Set Recovery duration to {value}")
    public ProgressiveDialerSettingsPage setRecoveryDuration(String value) {
        clearAndType(recoveryDurationInput, value);
        return this;
    }

    @Step("Click Save on the Progressive Dialer settings form")
    public SaveSettingsConfirmModalWindow clickSave() {
        saveButton.shouldBe(enabled).scrollIntoView("{block: 'center'}").click();
        return new SaveSettingsConfirmModalWindow(driver);
    }

    @Step("Click Discard on the Progressive Dialer settings form")
    public ProgressiveDialerSettingsPage clickDiscard() {
        discardButton.shouldBe(enabled).scrollIntoView("{block: 'center'}").click();
        return this;
    }

    /** Ensure the master toggle is OFF (toggle only if currently ON) WITHOUT saving. */
    @Step("Ensure the master Progressive Dialer toggle is OFF")
    public ProgressiveDialerSettingsPage ensureMasterOff() {
        masterSwitch.shouldBe(visible);
        if (isOn(masterSwitch)) {
            toggleMaster();
        }
        return this;
    }

    // --- fluent field-validation assertions (verification only; no DOM handle ever leaves the page) ---

    /** Current value of a field — for concurrency-safe "pick a value that differs from the loaded one" logic. */
    public String valueOf(Field field) {
        return input(field).getValue();
    }

    @Step("{field} rejects \"{value}\" with inline error and Save disabled")
    public ProgressiveDialerSettingsPage shouldRejectValue(Field field, String value, String error) {
        SelenideElement f = input(field);
        clearAndType(f, value);
        f.shouldHave(attribute("aria-invalid", "true"));
        helper(f).shouldHave(exactText(error));
        saveButton.shouldBe(disabled);
        return this;
    }

    @Step("{field} accepts \"{value}\"")
    public ProgressiveDialerSettingsPage shouldAcceptValue(Field field, String value) {
        SelenideElement f = input(field);
        clearAndType(f, value);
        f.shouldHave(attribute("aria-invalid", "false"));
        return this;
    }

    @Step("{field} is required — empty value rejected, Save disabled")
    public ProgressiveDialerSettingsPage shouldRequireValue(Field field) {
        SelenideElement f = input(field);
        clearAndType(f, "");
        f.shouldHave(attribute("aria-invalid", "true"));
        helper(f).shouldHave(exactText(UiText.PD_FIELD_REQUIRED));
        saveButton.shouldBe(disabled);
        return this;
    }

    @Step("{field} silently strips \"{typed}\" to \"{stored}\"")
    public ProgressiveDialerSettingsPage shouldStripValue(Field field, String typed, String stored) {
        SelenideElement f = input(field);
        clearAndType(f, typed);
        pacingSection.click(); // blur the field (click outside the input) to apply the strip
        f.shouldHave(value(stored)).shouldHave(attribute("aria-invalid", "false"));
        return this;
    }

    @Step("{field} discards non-numeric input \"{junk}\" and Save stays disabled")
    public ProgressiveDialerSettingsPage shouldRejectNonNumeric(Field field, String junk) {
        SelenideElement f = input(field);
        clearAndType(f, junk);
        f.shouldNotHave(value(junk)); // a type=number input discards letters → never becomes the junk string
        f.shouldHave(attribute("aria-invalid", "true"));
        saveButton.shouldBe(disabled);
        return this;
    }

    @Step("Type invalid \"{value}\" into {field} — field marked invalid")
    public ProgressiveDialerSettingsPage typeInvalid(Field field, String value) {
        SelenideElement f = input(field);
        clearAndType(f, value);
        f.shouldHave(attribute("aria-invalid", "true"));
        return this;
    }

    @Step("Correct {field} to a valid \"{value}\"")
    public ProgressiveDialerSettingsPage correctValue(Field field, String value) {
        SelenideElement f = input(field);
        clearAndType(f, value);
        f.shouldHave(attribute("aria-invalid", "false"));
        return this;
    }

    public ProgressiveDialerSettingsPage saveShouldBeDisabled() {
        saveButton.shouldBe(disabled);
        return this;
    }

    public ProgressiveDialerSettingsPage saveShouldBeEnabled() {
        saveButton.shouldBe(enabled);
        return this;
    }

    @Step("Pacing/safeguard fields are disabled")
    public ProgressiveDialerSettingsPage fieldsShouldBeDisabled(Field... fields) {
        for (Field field : fields) {
            input(field).shouldBe(disabled);
        }
        return this;
    }

    /**
     * Clear a React-controlled number input then type {@code value}. {@code setValue("")} appends on a
     * pre-filled controlled input, so clear via END + SHIFT-HOME + DELETE first. An empty {@code value}
     * leaves the field cleared (to exercise the required-field validation).
     */
    private void clearAndType(SelenideElement field, String value) {
        // Scroll the field clear of the sticky Save/Discard footer before interacting with it.
        field.shouldBe(visible).scrollIntoView("{block: 'center'}").click();
        field.sendKeys(Keys.END);
        field.sendKeys(Keys.chord(Keys.SHIFT, Keys.HOME));
        field.sendKeys(Keys.DELETE);
        if (value != null && !value.isEmpty()) {
            field.sendKeys(value);
        }
    }
}
