package io.example.qa.ui.ruleengine;

import io.example.qa.BaseRuleEngineUiTest;
import io.example.qa.factory.model.TestBrand;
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

import static com.codeborne.selenide.CollectionCondition.size;
import static com.codeborne.selenide.Condition.exist;
import static com.codeborne.selenide.Condition.visible;

/**
 * EXAMPLE-1562 — Create-form dropdown behaviour on the Status tab (decision-table coverage of the
 * Rules/Results option catalogues + FR-13/14/16 removal/exclusivity rules). The Status tab exposes a
 * fixed catalogue of rule options and exactly three result options (Change status / Archive lead /
 * Lock lead). Selecting an option removes it from the dropdown; selecting "Archive lead" additionally
 * removes "Lock lead" (mutual-exclusion). Atomic: one rule per test.
 */
@Epic("Settings")
@Feature("Brands")
@Story("[Rule Engine] EXAMPLE-1562 Status Rules Management")
public class StatusFormBehaviorTest extends BaseRuleEngineUiTest {

    private TestBrand hostBrand;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        hostBrand = brandFactory.create();
    }

    private RuleSetFormPage openCreateForm() {
        return new RuleEnginePage(driver)
                .openForBrand(hostBrand.getId(), RuleEnginePage.TAB_STATUS)
                .clickAddSetOfRules();
    }

    @Test(description = "Status rule dropdown lists exactly its five rule options")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26916")
    public void ruleDropdownListsStatusOptions() {
        RuleSetFormPage form = openCreateForm().openRuleTypeMenu();
        form.menuOption("Previous Status").shouldBe(visible);
        form.menuOption("New Status").shouldBe(visible);
        form.menuOption("Lead rank").shouldBe(visible);
        form.menuOption("Total calls").shouldBe(visible);
        form.menuOption("Marketing Source").shouldBe(visible);
        form.menuOptions().shouldHave(size(5));
    }

    @Test(description = "Status result dropdown lists exactly the three results (no Assign-agent / Convert)")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("26918")
    public void resultDropdownListsThreeStatusResults() {
        RuleSetFormPage form = openCreateForm().openResultTypeMenu();
        form.menuOption("Change status").shouldBe(visible);
        form.menuOption("Archive lead").shouldBe(visible);
        form.menuOption("Lock lead").shouldBe(visible);
        // Shift-left: EXAMPLE-1562 body listed "Assign to Agent"/"Convert to client" — NOT in the UI.
        form.menuOption("Assign lead to an agent").shouldNot(exist);
        form.menuOptions().shouldHave(size(3));
    }

    @Test(description = "Selecting a rule removes it from the dropdown when adding another rule (FR-16)")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26920")
    public void selectedRuleRemovedFromDropdown() {
        RuleSetFormPage form = openCreateForm()
                .selectRuleType("Total calls")
                .selectCondition("More than")
                .setNumberOfCalls("5")
                .clickAddRule()
                .openEmptyRuleMenu();
        form.menuOption("Total calls").shouldNot(exist);
        form.menuOption("Marketing Source").shouldBe(visible);
    }

    @Test(description = "Selecting 'Archive lead' removes 'Lock lead' from the result dropdown (FR-13)")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("26922")
    public void archiveRemovesLockFromResults() {
        RuleSetFormPage form = openCreateForm()
                .selectResultType("Archive lead")
                .clickAddResult()
                .openEmptyResultMenu();
        form.menuOption("Lock lead").shouldNot(exist);
        form.menuOption("Archive lead").shouldNot(exist);   // already-selected option also removed
        form.menuOption("Change status").shouldBe(visible);
    }
}
