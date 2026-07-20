package io.example.qa.ui.progressivedialer;

import io.example.qa.BaseProgressiveDialerUiTest;
import io.example.qa.modalwindow.SaveSettingsConfirmModalWindow;
import io.example.qa.modalwindow.UnsavedChangesModalWindow;
import io.example.qa.data.UiText;
import io.example.qa.pages.ProgressiveDialerSettingsPage;
import io.qameta.allure.AllureId;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import org.testng.annotations.Test;

import static com.codeborne.selenide.Condition.disabled;
import static com.codeborne.selenide.Condition.enabled;
import static com.codeborne.selenide.Condition.exist;
import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Condition.value;
import static com.codeborne.selenide.WebDriverConditions.urlContaining;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * EXAMPLE-2054 — form-interaction behaviour that does NOT persist anything: the safeguard-field enablement
 * rule (Sc5/6), the Save-confirmation dialog Cancel path (Sc4), Discard (Sc4) and the navigate-away
 * unsaved-changes guard (Sc7). All value-agnostic (no Save committed; they ensure the master toggle ON
 * locally), so they parallelise with the mutating class without racing the GLOBAL settings singleton.
 */
@Epic("Progressive Dialer")
@Feature("Progressive Dialer Settings")
@Story("[ProgressiveDialerV1] [Settings] EXAMPLE-2054 Configure Progressive Dialer settings")
public class ProgressiveDialerNavigationTest extends BaseProgressiveDialerUiTest {

    @Test(description = "Safeguard number fields are disabled until their guard is ON; master OFF disables all")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("27080")
    public void safeguardFieldsEnabledByTheirGuard() {
        ProgressiveDialerSettingsPage page = new ProgressiveDialerSettingsPage(driver).open().ensureMasterOn();

        // Small-pool guard gates Min Ready Agents.
        page.ensureGuardOn(page.smallPoolSwitch());
        page.minReadyAgentsInput().shouldBe(enabled);
        page.toggleSmallPool();
        page.minReadyAgentsInput().shouldBe(disabled);
        page.toggleSmallPool();
        page.minReadyAgentsInput().shouldBe(enabled);

        // Cold-start ramp gates Min Connected Calls + Effective Ratio cap.
        page.ensureGuardOn(page.coldStartSwitch());
        page.minConnectedCallsInput().shouldBe(enabled);
        page.effectiveRatioCapInput().shouldBe(enabled);
        page.toggleColdStart();
        page.minConnectedCallsInput().shouldBe(disabled);
        page.effectiveRatioCapInput().shouldBe(disabled);
        page.toggleColdStart();

        // Abandon-rate safeguard gates Recovery duration.
        page.ensureGuardOn(page.abandonRateSwitch());
        page.recoveryDurationInput().shouldBe(enabled);
        page.toggleAbandonRate();
        page.recoveryDurationInput().shouldBe(disabled);
        page.toggleAbandonRate();

        // Master OFF disables every pacing + safeguard control.
        page.toggleMaster();
        // Anchor the toggle's ACTUAL state first — a silent no-op toggle would otherwise let
        // pre-disabled fields pass the disabled checks below without the master ever flipping off.
        assertThat(page.isOn(page.masterSwitch())).isFalse();
        page.dialRatioInput().shouldBe(disabled);
        page.targetAbandonRateInput().shouldBe(disabled);
        page.waitingPeriodInput().shouldBe(disabled);
        page.maxDialDurationInput().shouldBe(disabled);
        page.minReadyAgentsInput().shouldBe(disabled);
    }

    @Test(description = "Save confirmation dialog — Cancel aborts the save, keeping the unsaved change")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("27078")
    public void saveConfirmationCancelAborts() {
        ProgressiveDialerSettingsPage page = new ProgressiveDialerSettingsPage(driver).open().ensureMasterOn();
        // Dirty the form with a valid value guaranteed to differ from the loaded one (concurrency-safe).
        String dDirty = "3".equals(page.dialRatioInput().getValue()) ? "2" : "3";
        page.setDialRatio(dDirty);

        SaveSettingsConfirmModalWindow dialog = page.clickSave();
        dialog.title().shouldBe(com.codeborne.selenide.Condition.visible)
                .shouldHave(text(UiText.PD_SAVE_CONFIRM_TITLE));
        dialog.clickCancel();

        // Cancel closes the dialog WITHOUT saving: the form keeps the unsaved value and Save stays enabled.
        page.dialRatioInput().shouldHave(value(dDirty));
        page.saveButton().shouldBe(enabled);
    }

    @Test(description = "Discard reverts unsaved changes to the values loaded on open; form becomes pristine")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("27079")
    public void discardRevertsUnsavedChanges() {
        ProgressiveDialerSettingsPage page = new ProgressiveDialerSettingsPage(driver).open().ensureMasterOn();
        String originalDialRatio = page.dialRatioInput().getValue();
        String originalTarget = page.targetAbandonRateInput().getValue();

        page.setDialRatio("3.0");
        page.setTargetAbandonRate("7");
        page.saveButton().shouldBe(enabled); // form is now dirty

        page.clickDiscard();
        page.dialRatioInput().shouldHave(value(originalDialRatio));
        page.targetAbandonRateInput().shouldHave(value(originalTarget));
        page.saveButton().shouldBe(disabled);
        page.discardButton().shouldBe(disabled);
    }

    @Test(description = "Navigate away with unsaved changes — guard modal appears; Cancel stays, Don't save leaves")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("25123")
    public void unsavedChangesGuardOnNavigateAway() {
        ProgressiveDialerSettingsPage page = new ProgressiveDialerSettingsPage(driver).open().ensureMasterOn();
        // Dirty the form with a valid value guaranteed to differ from the loaded one (concurrency-safe).
        String dDirty = "3".equals(page.dialRatioInput().getValue()) ? "2" : "3";
        page.setDialRatio(dDirty);

        page.clickCustomersNav();
        UnsavedChangesModalWindow modal = new UnsavedChangesModalWindow(driver);
        modal.title().shouldBe(com.codeborne.selenide.Condition.visible)
                .shouldHave(text(UiText.PD_UNSAVED_TITLE));

        // Cancel keeps the user on the Progressive Dialer page with the edit preserved.
        modal.clickCancel();
        driver.webdriver().shouldHave(urlContaining("/progressive-dialer"));
        page.dialRatioInput().shouldHave(value(dDirty));

        // Trigger again and choose Don't save — navigation proceeds, edits discarded.
        page.clickCustomersNav();
        new UnsavedChangesModalWindow(driver).clickDontSave();
        driver.webdriver().shouldHave(urlContaining("/customers"));
    }

    @Test(description = "Navigate away with no changes — navigation proceeds without the guard modal")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("25124")
    public void noModalWhenNoChanges() {
        ProgressiveDialerSettingsPage page = new ProgressiveDialerSettingsPage(driver).open();
        // No edits — navigating away goes straight through, no unsaved-changes dialog.
        page.clickCustomersNav();
        // Positively assert the guard modal never appeared (its title locator only matches the
        // "Save changes before leaving" dialog), in addition to confirming navigation completed.
        new UnsavedChangesModalWindow(driver).title().shouldNot(exist);
        driver.webdriver().shouldHave(urlContaining("/customers"));
    }
}
