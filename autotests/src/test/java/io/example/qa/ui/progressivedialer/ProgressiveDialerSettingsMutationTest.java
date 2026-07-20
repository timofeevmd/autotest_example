package io.example.qa.ui.progressivedialer;

import io.example.qa.BaseProgressiveDialerUiTest;
import io.example.qa.api.dto.response.DialerSettingsResponse;
import io.example.qa.data.UiText;
import io.example.qa.factory.DialerSettingsFactory;
import io.example.qa.pages.AlertBanner;
import io.example.qa.pages.ProgressiveDialerSettingsPage;
import io.qameta.allure.AllureId;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Condition.value;
import static com.codeborne.selenide.Condition.visible;

/**
 * EXAMPLE-2054 — Configure Progressive Dialer settings. These are the MUTATING tests: each edits the form,
 * Saves (through the confirmation dialog) and cross-checks the persisted state against
 * {@code GET /admin/dialer-settings} (the API oracle) plus the success toast. Because the settings are a
 * GLOBAL singleton, this is the ONLY class that writes the persisted value; TestNG runs its methods
 * SERIALLY (one class), each test seeds its own API precondition so it is order-independent, and the
 * base restores the captured original on a green class.
 */
@Epic("Progressive Dialer")
@Feature("Progressive Dialer Settings")
@Story("[ProgressiveDialerV1] [Settings] EXAMPLE-2054 Configure Progressive Dialer settings")
public class ProgressiveDialerSettingsMutationTest extends BaseProgressiveDialerUiTest {

    @BeforeClass(alwaysRun = true)
    public void seed() {
        // First mutation captures the true original for restore-on-green; leaves an all-valid, enabled baseline.
        dialerFactory.seedBaseline(true);
    }

    @Test(description = "Open settings — page renders and every field is pre-populated with the saved values")
    @Severity(SeverityLevel.BLOCKER)
    @AllureId("25114")
    public void pageRendersPrePopulated() {
        dialerFactory.seedBaseline(true); // known enabled baseline so this is order-independent within the class
        DialerSettingsResponse api = dialerFactory.fetch(); // oracle read first (race-robust on the singleton)

        ProgressiveDialerSettingsPage page = new ProgressiveDialerSettingsPage(driver).open();
        page.pacingSection().shouldBe(visible);
        page.callTimingSection().shouldBe(visible);
        page.safeguardSection().shouldBe(visible);
        page.saveButton().shouldBe(visible);
        page.discardButton().shouldBe(visible);

        page.dialRatioInput().shouldHave(value(fmt(api.getDialRatio())));
        page.targetAbandonRateInput().shouldHave(value(fmt(api.getTargetAbandonRate())));
        page.waitingPeriodInput().shouldHave(value(String.valueOf(api.getWaitingPeriodSec())));
        page.maxDialDurationInput().shouldHave(value(String.valueOf(api.getMaxDialDurationSec())));
        page.minReadyAgentsInput().shouldHave(value(String.valueOf(api.getSmallPoolMinAgents())));
        page.minConnectedCallsInput().shouldHave(value(String.valueOf(api.getColdStartMinCalls())));
        page.effectiveRatioCapInput().shouldHave(value(fmt(api.getColdStartCap())));
        page.recoveryDurationInput().shouldHave(value(String.valueOf(api.getAbandonRecoveryMin())));

        page.statusChip().shouldHave(text(api.getProgressiveEnabled()
                ? UiText.PD_STATUS_ACTIVE : UiText.PD_STATUS_DISABLED));
        page.modeChip().shouldHave(text(api.getDialRatio() > 1
                ? UiText.PD_MODE_PROGRESSIVE : UiText.PD_MODE_BASIC));
    }

    @Test(description = "Enable the dialer with valid settings — status Active, success toast, persisted enabled")
    @Severity(SeverityLevel.BLOCKER)
    @AllureId("25116")
    public void enableDialer() {
        dialerFactory.apply(DialerSettingsFactory.defaults().progressiveEnabled(false).build()); // precondition: disabled

        ProgressiveDialerSettingsPage page = new ProgressiveDialerSettingsPage(driver).open();
        page.toggleMaster() // OFF -> ON
                .clickSave().confirmSave();

        new AlertBanner(driver).shouldShowSuccess(UiText.PD_SETTINGS_SAVED);
        SoftAssert sa = new SoftAssert();
        sa.assertTrue(dialerFactory.fetch().getProgressiveEnabled(), "progressiveEnabled after enabling via UI");
        sa.assertAll();
        page.statusChip().shouldHave(text(UiText.PD_STATUS_ACTIVE));
    }

    @Test(description = "Disable the dialer — status Disabled, success toast, persisted disabled")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("25118")
    public void disableDialer() {
        dialerFactory.apply(DialerSettingsFactory.defaults().progressiveEnabled(true).build()); // precondition: enabled

        ProgressiveDialerSettingsPage page = new ProgressiveDialerSettingsPage(driver).open();
        page.toggleMaster() // ON -> OFF
                .clickSave().confirmSave();

        new AlertBanner(driver).shouldShowSuccess(UiText.PD_SETTINGS_SAVED);
        SoftAssert sa = new SoftAssert();
        sa.assertFalse(dialerFactory.fetch().getProgressiveEnabled(), "progressiveEnabled after disabling via UI");
        sa.assertAll();
        page.statusChip().shouldHave(text(UiText.PD_STATUS_DISABLED));
    }

    @Test(description = "Update Dial Ratio — mode pill derives Basic(1.0)/Progressive(>1.0), value persisted")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("25119")
    public void updateDialRatioAndMode() {
        dialerFactory.apply(DialerSettingsFactory.defaults().progressiveEnabled(true).dialRatio(3.0).build());

        ProgressiveDialerSettingsPage page = new ProgressiveDialerSettingsPage(driver).open();
        SoftAssert sa = new SoftAssert();

        page.setDialRatio("1.0");
        page.modeChip().shouldHave(text(UiText.PD_MODE_BASIC));
        page.clickSave().confirmSave();
        new AlertBanner(driver).shouldShowSuccess(UiText.PD_SETTINGS_SAVED);
        sa.assertEquals(dialerFactory.fetch().getDialRatio(), (Double) 1.0, "dialRatio persisted (Basic)");

        page.setDialRatio("2.5");
        page.modeChip().shouldHave(text(UiText.PD_MODE_PROGRESSIVE));
        page.clickSave().confirmSave();
        new AlertBanner(driver).shouldShowSuccess(UiText.PD_SETTINGS_SAVED);
        sa.assertEquals(dialerFactory.fetch().getDialRatio(), (Double) 2.5, "dialRatio persisted (Progressive)");
        sa.assertAll();
    }

    @Test(description = "Update Target / Waiting period / Max dial duration in one Save — all persisted")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("25120")
    public void updatePacingFieldsInOneSave() {
        dialerFactory.apply(DialerSettingsFactory.defaults().progressiveEnabled(true).build());

        ProgressiveDialerSettingsPage page = new ProgressiveDialerSettingsPage(driver).open();
        page.setTargetAbandonRate("5")
                .setWaitingPeriod("10")
                .setMaxDialDuration("60")
                .clickSave().confirmSave();
        new AlertBanner(driver).shouldShowSuccess(UiText.PD_SETTINGS_SAVED);

        DialerSettingsResponse api = dialerFactory.fetch();
        SoftAssert sa = new SoftAssert();
        sa.assertEquals(api.getTargetAbandonRate(), (Double) 5.0, "targetAbandonRate persisted");
        sa.assertEquals(api.getWaitingPeriodSec(), (Integer) 10, "waitingPeriodSec persisted");
        sa.assertEquals(api.getMaxDialDurationSec(), (Integer) 60, "maxDialDurationSec persisted");
        sa.assertAll();
    }

    @Test(description = "Update each safeguard parameter — all persisted")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("25121")
    public void updateSafeguardParameters() {
        dialerFactory.apply(DialerSettingsFactory.defaults().progressiveEnabled(true)
                .smallPoolEnabled(true).coldStartEnabled(true).abandonGuardEnabled(true).build());

        ProgressiveDialerSettingsPage page = new ProgressiveDialerSettingsPage(driver).open();
        page.setMinReadyAgents("7")
                .setMinConnectedCalls("40")
                .setEffectiveRatioCap("1.5")
                .setRecoveryDuration("10")
                .clickSave().confirmSave();
        new AlertBanner(driver).shouldShowSuccess(UiText.PD_SETTINGS_SAVED);

        DialerSettingsResponse api = dialerFactory.fetch();
        SoftAssert sa = new SoftAssert();
        sa.assertEquals(api.getSmallPoolMinAgents(), (Integer) 7, "smallPoolMinAgents persisted");
        sa.assertEquals(api.getColdStartMinCalls(), (Integer) 40, "coldStartMinCalls persisted");
        sa.assertEquals(api.getColdStartCap(), (Double) 1.5, "coldStartCap persisted");
        sa.assertEquals(api.getAbandonRecoveryMin(), (Integer) 10, "abandonRecoveryMin persisted");
        sa.assertAll();
    }

    @Test(description = "Toggle each safeguard OFF — all three guard flags persisted as disabled")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("25122")
    public void toggleSafeguardsPersist() {
        dialerFactory.apply(DialerSettingsFactory.defaults().progressiveEnabled(true)
                .smallPoolEnabled(true).coldStartEnabled(true).abandonGuardEnabled(true).build());

        ProgressiveDialerSettingsPage page = new ProgressiveDialerSettingsPage(driver).open();
        page.toggleSmallPool()
                .toggleColdStart()
                .toggleAbandonRate()
                .clickSave().confirmSave();
        new AlertBanner(driver).shouldShowSuccess(UiText.PD_SETTINGS_SAVED);

        DialerSettingsResponse api = dialerFactory.fetch();
        SoftAssert sa = new SoftAssert();
        sa.assertFalse(api.getSmallPoolEnabled(), "smallPoolEnabled persisted OFF");
        sa.assertFalse(api.getColdStartEnabled(), "coldStartEnabled persisted OFF");
        sa.assertFalse(api.getAbandonGuardEnabled(), "abandonGuardEnabled persisted OFF");
        sa.assertAll();
    }

    @Test(description = "E2E: configure several fields, enable, Save, reopen — all values persisted (round-trip)")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("25126")
    public void configureEnableAndPersistRoundTrip() {
        dialerFactory.apply(DialerSettingsFactory.defaults().progressiveEnabled(false).dialRatio(1.0)
                .targetAbandonRate(3.0).waitingPeriodSec(15).maxDialDurationSec(30).build());

        ProgressiveDialerSettingsPage page = new ProgressiveDialerSettingsPage(driver).open();
        page.toggleMaster() // enable
                .setDialRatio("2.0")
                .setTargetAbandonRate("5")
                .setWaitingPeriod("10")
                .setMaxDialDuration("60")
                .clickSave().confirmSave();
        new AlertBanner(driver).shouldShowSuccess(UiText.PD_SETTINGS_SAVED);

        DialerSettingsResponse api = dialerFactory.fetch();
        SoftAssert sa = new SoftAssert();
        sa.assertTrue(api.getProgressiveEnabled(), "enabled persisted");
        sa.assertEquals(api.getDialRatio(), (Double) 2.0, "dialRatio persisted");
        sa.assertEquals(api.getTargetAbandonRate(), (Double) 5.0, "targetAbandonRate persisted");
        sa.assertEquals(api.getWaitingPeriodSec(), (Integer) 10, "waitingPeriodSec persisted");
        sa.assertEquals(api.getMaxDialDurationSec(), (Integer) 60, "maxDialDurationSec persisted");
        sa.assertAll();

        // Reopen — the UI reflects the persisted values.
        page.open();
        page.dialRatioInput().shouldHave(value("2"));
        page.targetAbandonRateInput().shouldHave(value("5"));
        page.waitingPeriodInput().shouldHave(value("10"));
        page.maxDialDurationInput().shouldHave(value("60"));
        page.statusChip().shouldHave(text(UiText.PD_STATUS_ACTIVE));
        page.modeChip().shouldHave(text(UiText.PD_MODE_PROGRESSIVE));
    }

    /** Format a settings double the way the form renders it: whole numbers without a trailing ".0". */
    private static String fmt(Double d) {
        if (d == null) {
            return "";
        }
        if (d == Math.rint(d) && !d.isInfinite()) {
            return String.valueOf(d.intValue());
        }
        return String.valueOf(d);
    }
}
