package io.example.qa.ui.progressivedialer;

import io.example.qa.BaseProgressiveDialerUiTest;
import io.example.qa.data.UiText;
import io.example.qa.pages.ProgressiveDialerSettingsPage;
import io.qameta.allure.AllureId;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import org.testng.annotations.Test;

import static io.example.qa.pages.ProgressiveDialerSettingsPage.Field.DIAL_RATIO;
import static io.example.qa.pages.ProgressiveDialerSettingsPage.Field.EFFECTIVE_RATIO_CAP;
import static io.example.qa.pages.ProgressiveDialerSettingsPage.Field.MAX_DIAL_DURATION;
import static io.example.qa.pages.ProgressiveDialerSettingsPage.Field.MIN_CONNECTED_CALLS;
import static io.example.qa.pages.ProgressiveDialerSettingsPage.Field.MIN_READY_AGENTS;
import static io.example.qa.pages.ProgressiveDialerSettingsPage.Field.RECOVERY_DURATION;
import static io.example.qa.pages.ProgressiveDialerSettingsPage.Field.TARGET_ABANDON;
import static io.example.qa.pages.ProgressiveDialerSettingsPage.Field.WAITING_PERIOD;

/**
 * EXAMPLE-2056 Scenario 4 — inline field validation on the Progressive Dialer settings form. Every numeric
 * field is exercised with its boundary set (min-1 / min / min+1 / max-1 / max / max+1 / empty); the
 * asserted strings are the canonical ranges (EXAMPLE-1982 Q4) AND the verbatim app Zod messages, so a
 * doc-accurate assertion matches the FE. Each check runs through the page object's fluent
 * {@code shouldRejectValue}/{@code shouldAcceptValue}/{@code shouldRequireValue} assertions — the test
 * never holds or passes a {@code SelenideElement}; it addresses a field by its {@code Field} name and
 * reads as a chain.
 * <p>
 * Parallel-safe: these tests type WITHOUT saving (they never persist), and each ensures the master
 * toggle (and the relevant guard) is ON locally — so they neither depend on nor race the GLOBAL
 * {@code /admin/dialer-settings} singleton that {@code ProgressiveDialerSettingsMutationTest} owns.
 */
@Epic("Progressive Dialer")
@Feature("Progressive Dialer Settings")
@Story("[ProgressiveDialerV1] [Settings] EXAMPLE-2056 Error Handling")
public class ProgressiveDialerValidationTest extends BaseProgressiveDialerUiTest {

    // ---- pacing fields ----

    @Test(description = "Dial Ratio inline validation — range 1.0-5.0, empty required, 1.55 stripped to 1.5")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("25130")
    public void validateDialRatio() {
        new ProgressiveDialerSettingsPage(driver).open().ensureMasterOn()
                .shouldRejectValue(DIAL_RATIO, "0.9", UiText.PD_RANGE_DIAL_RATIO)
                .shouldAcceptValue(DIAL_RATIO, "1.0")
                .shouldAcceptValue(DIAL_RATIO, "1.1")
                .shouldAcceptValue(DIAL_RATIO, "4.9")
                .shouldAcceptValue(DIAL_RATIO, "5.0")
                .shouldRejectValue(DIAL_RATIO, "5.1", UiText.PD_RANGE_DIAL_RATIO)
                .shouldRequireValue(DIAL_RATIO)
                // EXAMPLE-2056 UI_9 / Q6: more than one decimal is silently stripped to one decimal (not an error).
                .shouldStripValue(DIAL_RATIO, "1.55", "1.5");
    }

    @Test(description = "Target Abandon Rate inline validation — range 0.1%-100%, empty required")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("25131")
    public void validateTargetAbandonRate() {
        new ProgressiveDialerSettingsPage(driver).open().ensureMasterOn()
                .shouldRejectValue(TARGET_ABANDON, "0", UiText.PD_RANGE_ABANDON)
                .shouldAcceptValue(TARGET_ABANDON, "0.1")
                .shouldAcceptValue(TARGET_ABANDON, "50")
                .shouldAcceptValue(TARGET_ABANDON, "100")
                .shouldRejectValue(TARGET_ABANDON, "100.1", UiText.PD_RANGE_ABANDON)
                .shouldRequireValue(TARGET_ABANDON);
    }

    @Test(description = "Waiting Period inline validation — range 5-30 sec, empty required")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("25132")
    public void validateWaitingPeriod() {
        new ProgressiveDialerSettingsPage(driver).open().ensureMasterOn()
                .shouldRejectValue(WAITING_PERIOD, "4", UiText.PD_RANGE_WAITING)
                .shouldAcceptValue(WAITING_PERIOD, "5")
                .shouldAcceptValue(WAITING_PERIOD, "6")
                .shouldAcceptValue(WAITING_PERIOD, "29")
                .shouldAcceptValue(WAITING_PERIOD, "30")
                .shouldRejectValue(WAITING_PERIOD, "31", UiText.PD_RANGE_WAITING)
                .shouldRequireValue(WAITING_PERIOD);
    }

    @Test(description = "Max Dial Duration inline validation — range 10-300 sec, empty required")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("25133")
    public void validateMaxDialDuration() {
        // Set Waiting period to its minimum first so the cross-field rule (MDD >= WP) never masks the
        // single-field range check at the low boundary (10 >= 5).
        new ProgressiveDialerSettingsPage(driver).open().ensureMasterOn()
                .setWaitingPeriod("5")
                .shouldRejectValue(MAX_DIAL_DURATION, "9", UiText.PD_RANGE_MAX_DIAL)
                .shouldAcceptValue(MAX_DIAL_DURATION, "10")
                .shouldAcceptValue(MAX_DIAL_DURATION, "11")
                .shouldAcceptValue(MAX_DIAL_DURATION, "299")
                .shouldAcceptValue(MAX_DIAL_DURATION, "300")
                .shouldRejectValue(MAX_DIAL_DURATION, "301", UiText.PD_RANGE_MAX_DIAL)
                .shouldRequireValue(MAX_DIAL_DURATION);
    }

    // ---- safeguard fields (the guard toggle must be ON for the field to be editable) ----

    @Test(description = "Small-pool Min Ready Agents inline validation — range 1-10, empty required")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("25134")
    public void validateMinReadyAgents() {
        ProgressiveDialerSettingsPage page = new ProgressiveDialerSettingsPage(driver).open().ensureMasterOn();
        page.ensureGuardOn(page.smallPoolSwitch())
                .shouldRejectValue(MIN_READY_AGENTS, "0", UiText.PD_RANGE_MIN_READY)
                .shouldAcceptValue(MIN_READY_AGENTS, "1")
                .shouldAcceptValue(MIN_READY_AGENTS, "2")
                .shouldAcceptValue(MIN_READY_AGENTS, "9")
                .shouldAcceptValue(MIN_READY_AGENTS, "10")
                .shouldRejectValue(MIN_READY_AGENTS, "11", UiText.PD_RANGE_MIN_READY)
                .shouldRequireValue(MIN_READY_AGENTS);
    }

    @Test(description = "Cold-start Min Connected Calls inline validation — range 1-100, empty required")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("25135")
    public void validateMinConnectedCalls() {
        ProgressiveDialerSettingsPage page = new ProgressiveDialerSettingsPage(driver).open().ensureMasterOn();
        page.ensureGuardOn(page.coldStartSwitch())
                .shouldRejectValue(MIN_CONNECTED_CALLS, "0", UiText.PD_RANGE_MIN_CALLS)
                .shouldAcceptValue(MIN_CONNECTED_CALLS, "1")
                .shouldAcceptValue(MIN_CONNECTED_CALLS, "2")
                .shouldAcceptValue(MIN_CONNECTED_CALLS, "99")
                .shouldAcceptValue(MIN_CONNECTED_CALLS, "100")
                .shouldRejectValue(MIN_CONNECTED_CALLS, "101", UiText.PD_RANGE_MIN_CALLS)
                .shouldRequireValue(MIN_CONNECTED_CALLS);
    }

    @Test(description = "Cold-start Effective Ratio cap inline validation — range 1.0-5.0, empty required")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("25136")
    public void validateEffectiveRatioCap() {
        ProgressiveDialerSettingsPage page = new ProgressiveDialerSettingsPage(driver).open().ensureMasterOn();
        page.ensureGuardOn(page.coldStartSwitch())
                .shouldRejectValue(EFFECTIVE_RATIO_CAP, "0.9", UiText.PD_RANGE_COLD_CAP)
                .shouldAcceptValue(EFFECTIVE_RATIO_CAP, "1.0")
                .shouldAcceptValue(EFFECTIVE_RATIO_CAP, "1.1")
                .shouldAcceptValue(EFFECTIVE_RATIO_CAP, "4.9")
                .shouldAcceptValue(EFFECTIVE_RATIO_CAP, "5.0")
                .shouldRejectValue(EFFECTIVE_RATIO_CAP, "5.1", UiText.PD_RANGE_COLD_CAP)
                .shouldRequireValue(EFFECTIVE_RATIO_CAP);
    }

    @Test(description = "Abandon-rate Recovery duration inline validation — range 1-30 min, empty required")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("25137")
    public void validateRecoveryDuration() {
        ProgressiveDialerSettingsPage page = new ProgressiveDialerSettingsPage(driver).open().ensureMasterOn();
        page.ensureGuardOn(page.abandonRateSwitch())
                .shouldRejectValue(RECOVERY_DURATION, "0", UiText.PD_RANGE_RECOVERY)
                .shouldAcceptValue(RECOVERY_DURATION, "1")
                .shouldAcceptValue(RECOVERY_DURATION, "2")
                .shouldAcceptValue(RECOVERY_DURATION, "29")
                .shouldAcceptValue(RECOVERY_DURATION, "30")
                .shouldRejectValue(RECOVERY_DURATION, "31", UiText.PD_RANGE_RECOVERY)
                .shouldRequireValue(RECOVERY_DURATION);
    }

    // ---- multi-field / cross-field / negative ----

    @Test(description = "Save stays disabled while any field is invalid; correcting all fields re-enables Save")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("25138")
    public void saveDisabledWhileAnyFieldInvalid() {
        ProgressiveDialerSettingsPage page = new ProgressiveDialerSettingsPage(driver).open().ensureMasterOn();
        // Pick valid corrections guaranteed to DIFFER from the currently loaded values, so the form ends
        // up dirty (hence Save re-enables) regardless of what a concurrent run persisted into the global
        // singleton — a fixed correction could coincidentally equal the loaded default and leave it clean.
        String dValid = "3".equals(page.valueOf(DIAL_RATIO)) ? "2" : "3";
        String wValid = "20".equals(page.valueOf(WAITING_PERIOD)) ? "10" : "20";

        page.typeInvalid(DIAL_RATIO, "6").saveShouldBeDisabled()
                .typeInvalid(WAITING_PERIOD, "2").saveShouldBeDisabled()
                // Correct the first field — the second is still invalid, so Save stays disabled.
                .correctValue(DIAL_RATIO, dValid).saveShouldBeDisabled()
                // Correct the last invalid field — now every field is valid and dirty, so Save is enabled.
                .correctValue(WAITING_PERIOD, wValid).saveShouldBeEnabled();
    }

    @Test(description = "Non-numeric input is rejected by a numeric field — value not accepted, Save disabled")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("25139")
    public void nonNumericInputRejected() {
        new ProgressiveDialerSettingsPage(driver).open().ensureMasterOn()
                .shouldRejectNonNumeric(DIAL_RATIO, "abc");
    }

    @Test(description = "Cross-field: Max Dial Duration below Waiting Period is rejected (FE rule)")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("27081")
    public void maxDialDurationCrossFieldRule() {
        // app's Zod schema ENFORCES maxDialDuration >= waitingPeriod, error "Cannot be less than
        // Waiting period". This regression test locks that IMPLEMENTED behaviour.
        // FINDING (filed on EXAMPLE-2056): the analyst Q5 answer in EXAMPLE-1982 declared the two fields
        // independent — the FE adds a cross-field rule that contradicts Q5. Reconcile spec vs impl.
        new ProgressiveDialerSettingsPage(driver).open().ensureMasterOn()
                .setWaitingPeriod("30")
                // 10 is in range [10,300] but below WP=30 → rejected by the cross-field rule.
                .shouldRejectValue(MAX_DIAL_DURATION, "10", UiText.PD_MAX_DIAL_LT_WAITING)
                // Recovery: raising MDD to >= WP clears the cross-field error.
                .shouldAcceptValue(MAX_DIAL_DURATION, "30");
    }

    @Test(description = "While the master toggle is OFF, fields are disabled and validation is skipped")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("27082")
    public void validationSkippedWhileMasterOff() {
        // With the dialer disabled all pacing/safeguard inputs are disabled — no value can be entered,
        // so no validation runs.
        new ProgressiveDialerSettingsPage(driver).open().ensureMasterOff()
                .fieldsShouldBeDisabled(DIAL_RATIO, TARGET_ABANDON, WAITING_PERIOD, MAX_DIAL_DURATION);
    }
}
