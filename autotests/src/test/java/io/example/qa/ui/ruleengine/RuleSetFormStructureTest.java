package io.example.qa.ui.ruleengine;

import io.example.qa.BaseRuleEngineUiTest;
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

import static com.codeborne.selenide.Condition.disabled;
import static com.codeborne.selenide.Condition.exactValue;
import static com.codeborne.selenide.Condition.exist;
import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Condition.visible;

/**
 * EXAMPLE-1562/1426/1563 — Create/Edit form structure & validation details: negative-integer rejection
 * (FR-11), the Results "Add" hidden when the only option is chosen (FR-16), info-icon tooltips (FR-17),
 * the Edit pre-fill (AC_3.3), the Create/Update confirmation copy, and positive name validation.
 */
@Epic("Settings")
@Feature("Brands")
@Story("[Rule Engine] EXAMPLE-1562 Status Rules Management")
public class RuleSetFormStructureTest extends BaseRuleEngineUiTest {

    private TestBrand hostBrand;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        hostBrand = brandFactory.create();
    }

    private RuleSetFormPage openStatusCreate() {
        return new RuleEnginePage(driver)
                .openForBrand(hostBrand.getId(), RuleEnginePage.TAB_STATUS).clickAddSetOfRules();
    }

    @Test(description = "A negative numeric value cannot be submitted — Create stays disabled (FR-11)")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("27002")
    public void negativeNumberCannotBeSubmitted() {
        // The number field visually accepts the '-' (FR-11.a input-level block is NOT enforced — a
        // shift-left finding), but the Zod `nonnegative` schema rejects it, so Create never enables.
        openStatusCreate()
                .selectRuleType("Total calls").selectCondition("More than").setNumberOfCalls("-5")
                .selectResultType("Archive lead")
                .submitButton().shouldBe(disabled);
    }

    @Test(description = "Results 'Add' is hidden when the only result option is already selected (FR-16)")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("27004")
    public void resultsAddHiddenWhenSingleOptionSelected() {
        // Ranking has exactly one result option ("Rank"); once chosen, no more results can be added.
        new RuleEnginePage(driver)
                .openForBrand(hostBrand.getId(), RuleEnginePage.TAB_RANKING)
                .clickAddSetOfRules()
                .selectResultType("Rank")
                .addResultButton().shouldNot(exist);
    }

    @Test(description = "Lead age rule shows the info tooltip 'How long the lead exists in the system' (FR-17)")
    @Severity(SeverityLevel.MINOR)
    @AllureId("27006")
    public void leadAgeInfoTooltip() {
        RuleSetFormPage form = new RuleEnginePage(driver)
                .openForBrand(hostBrand.getId(), RuleEnginePage.TAB_LEAD_QUEUE)
                .clickAddSetOfRules()
                .selectRuleType("Lead age");
        form.hoverLeadAgeInfo();
        form.tooltip().shouldBe(visible).shouldHave(text("How long the lead exists in the system"));
    }

    @Test(description = "Lock lead result shows the info tooltip 'How long the lead should be locked...' (FR-17)")
    @Severity(SeverityLevel.MINOR)
    @AllureId("27008")
    public void lockLeadInfoTooltip() {
        RuleSetFormPage form = openStatusCreate()
                .selectRuleType("Total calls").selectCondition("More than").setNumberOfCalls("3")
                .selectResultType("Lock lead");
        form.hoverLockInfo();
        form.tooltip().shouldBe(visible).shouldHave(text("How long the lead should be locked in the system"));
    }

    @Test(description = "The Edit form opens pre-filled with the existing rule-set name (AC_3.3)")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("27010")
    public void editFormPrefilledWithName() {
        TestRuleSet set = ruleEngineFactory.createStatusRuleSet(hostBrand.getId());
        RuleSetFormPage edit = new RuleEnginePage(driver)
                .openForBrand(hostBrand.getId(), RuleEnginePage.TAB_STATUS)
                .clickEditByName(set.getName());
        edit.nameInput().shouldHave(exactValue(set.getName()));
    }

    @Test(description = "The create confirmation shows the exact text 'Are you sure you want to create a rule set?'")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("27012")
    public void createConfirmationText() {
        openStatusCreate()
                .setName(RuleEngineFactory.uniqueName())
                .selectRuleType("Total calls").selectCondition("More than").setNumberOfCalls("5")
                .selectResultType("Archive lead")
                .clickCreate()
                .message().shouldHave(text("Are you sure you want to create a rule set?"));
    }

    @Test(description = "The update confirmation shows the 'Update rule set' title and text")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("27014")
    public void updateConfirmationCopy() {
        TestRuleSet set = ruleEngineFactory.createStatusRuleSet(hostBrand.getId());
        var confirm = new RuleEnginePage(driver)
                .openForBrand(hostBrand.getId(), RuleEnginePage.TAB_STATUS)
                .clickEditByName(set.getName())
                .setName(RuleEngineFactory.uniqueName())
                .clickSave();
        confirm.title().shouldHave(text("Update rule set"));
        confirm.message().shouldHave(text("Are you sure you want to update the rule set?"));
    }

    @Test(description = "A valid rule-set name shows no inline error")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("27016")
    public void validNameShowsNoError() {
        openStatusCreate().setName(RuleEngineFactory.uniqueName()).nameError().shouldNot(exist);
    }
}
