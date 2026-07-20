package io.example.qa.ui.ruleengine;

import io.example.qa.BaseRuleEngineUiTest;
import io.example.qa.api.dto.response.RuleSetResponse;
import io.example.qa.data.UiText;
import io.example.qa.factory.RuleEngineFactory;
import io.example.qa.factory.model.TestBrand;
import io.example.qa.factory.model.TestRuleSet;
import io.example.qa.pages.RuleEnginePage;
import io.example.qa.pages.RuleSetFormPage;
import io.qameta.allure.AllureId;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import static com.codeborne.selenide.Condition.disabled;
import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Condition.visible;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * EXAMPLE-1562 AC_2 "Create Rule Set" (Status tab). The simplest valid Status rule set is
 * {@code Total calls More than 5} → {@code Archive lead} (no sub-fields), so these tests need no other
 * entity. The base seeds the session Admin; this class seeds a host brand and one EXISTING rule set
 * (its name collides with the duplicate-name test). Atomic: one assertion focus per test.
 */
@Epic("Settings")
@Feature("Brands")
@Story("[Rule Engine] EXAMPLE-1562 Status Rules Management")
public class StatusRuleCreateTest extends BaseRuleEngineUiTest {

    private TestBrand hostBrand;
    private TestRuleSet existing;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        hostBrand = brandFactory.create();
        existing = ruleEngineFactory.createStatusRuleSet(hostBrand.getId());
    }

    private RuleSetFormPage openCreateForm() {
        return new RuleEnginePage(driver)
                .openForBrand(hostBrand.getId(), RuleEnginePage.TAB_STATUS)
                .clickAddSetOfRules();
    }

    @Test(description = "Admin creates a Status rule set (Total calls > 5 → Archive lead) — matches the API")
    @Severity(SeverityLevel.BLOCKER)
    @AllureId("26898")
    public void adminCreatesStatusRuleSet() {
        String name = RuleEngineFactory.uniqueName();

        openCreateForm()
                .setName(name)
                .selectRuleType("Total calls")
                .selectCondition("More than")
                .setNumberOfCalls("5")
                .selectResultType("Archive lead")
                .clickCreate()
                .confirmCreate();

        // === Assert: the rule set persisted with exactly the entered name (explicit anchors), is Active
        //     by default with the Archive-lead result, and the row is rendered on the Status tab.
        //     NB: the AC success banner "Rule set created successfully" is NOT asserted — it never
        //     renders (confirmed FE bug: useCreateRuleSet overrides the global onSuccess that consumes
        //     meta.successMessage, so the toast is suppressed). Filed as a shift-left finding; the
        //     authoritative success oracle here is the API + the rendered row. ===
        RuleSetResponse api = ruleEngineFactory.fetchByName(hostBrand.getId(), RuleEngineFactory.STATUS, name);
        SoftAssert softly = new SoftAssert();
        softly.assertNotNull(api, "created Status rule set from ruleset-list");
        softly.assertEquals(api.getName(), name, "created rule set name");
        softly.assertTrue(api.isActive(), "created rule set active (default)");
        assertThat(api.getResult()).as("Status result is Archive lead")
                .containsEntry("archiveLead", true);
        new RuleEnginePage(driver).rowByName(name).shouldBe(visible);
        softly.assertAll();
    }

    @Test(description = "Create stays disabled until a rule and result are filled (name only)")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26900")
    public void createDisabledUntilValid() {
        openCreateForm().setName(RuleEngineFactory.uniqueName()).submitButton().shouldBe(disabled);
    }

    @Test(description = "Cancel on the Create form closes it and creates no rule set (API absent)")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26902")
    public void cancelCreatesNothing() {
        String name = RuleEngineFactory.uniqueName();

        openCreateForm()
                .setName(name)
                .selectRuleType("Total calls")
                .selectCondition("More than")
                .setNumberOfCalls("5")
                .selectResultType("Archive lead")
                .clickCancel();

        SoftAssert softly = new SoftAssert();
        softly.assertNull(ruleEngineFactory.fetchByName(hostBrand.getId(), RuleEngineFactory.STATUS, name),
                "no rule set created after Cancel");
        softly.assertAll();
    }

    @Test(description = "The create confirmation shows the 'Create rule set' title and text")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26904")
    public void confirmDialogShowsCreateCopy() {
        new RuleEnginePage(driver)
                .openForBrand(hostBrand.getId(), RuleEnginePage.TAB_STATUS)
                .clickAddSetOfRules()
                .setName(RuleEngineFactory.uniqueName())
                .selectRuleType("Total calls")
                .selectCondition("More than")
                .setNumberOfCalls("5")
                .selectResultType("Archive lead")
                .clickCreate()
                .title().shouldBe(visible).shouldHave(text("Create rule set"));
    }

    @Test(description = "Cancel on the create confirmation keeps the form and creates nothing")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26906")
    public void cancelOnConfirmCreatesNothing() {
        String name = RuleEngineFactory.uniqueName();

        openCreateForm()
                .setName(name)
                .selectRuleType("Total calls")
                .selectCondition("More than")
                .setNumberOfCalls("5")
                .selectResultType("Archive lead")
                .clickCreate()
                .clickCancel();

        SoftAssert softly = new SoftAssert();
        softly.assertNull(ruleEngineFactory.fetchByName(hostBrand.getId(), RuleEngineFactory.STATUS, name),
                "no rule set created after cancelling the confirmation");
        softly.assertAll();
    }

    @Test(description = "A duplicate rule-set name is rejected inline — 'Already exists'")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("26908")
    public void duplicateNameRejected() {
        RuleSetFormPage form = openCreateForm()
                .setName(existing.getName())
                .selectRuleType("Total calls")
                .selectCondition("More than")
                .setNumberOfCalls("5")
                .selectResultType("Archive lead");
        form.clickCreate();   // FE pre-validates uniqueness on submit → inline error, no confirmation

        form.nameError().shouldBe(visible).shouldHave(text(UiText.RULE_NAME_ALREADY_EXISTS));
    }
}
