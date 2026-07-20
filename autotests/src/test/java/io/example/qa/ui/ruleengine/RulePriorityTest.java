package io.example.qa.ui.ruleengine;

import io.example.qa.BaseRuleEngineUiTest;
import io.example.qa.api.dto.response.RuleSetResponse;
import io.example.qa.factory.RuleEngineFactory;
import io.example.qa.factory.model.TestBrand;
import io.example.qa.factory.model.TestRuleSet;
import io.example.qa.pages.RuleEnginePage;
import io.qameta.allure.AllureId;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * EXAMPLE-1562 FR-1 / FR-2 — rule-set priority: default ascending sort, a new set lands last with the
 * lowest priority, and drag-and-drop reordering persists. Each test seeds its OWN brand so the
 * single-tab ordering is deterministic. The API ({@code ruleset-list}, priority ASC) is the oracle for
 * the persisted order; the rendered row order is the UI oracle.
 */
@Epic("Settings")
@Feature("Brands")
@Story("[Rule Engine] EXAMPLE-1562 Status Rules Management")
public class RulePriorityTest extends BaseRuleEngineUiTest {

    @BeforeClass(alwaysRun = true)
    public void seed() {
        // brands are seeded per-test for isolation
    }

    @Test(description = "Rule sets are listed by Priority ascending by default (FR-1)")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("27018")
    public void defaultSortByPriorityAscending() {
        TestBrand brand = brandFactory.create();
        TestRuleSet s1 = ruleEngineFactory.createStatusRuleSet(brand.getId());
        TestRuleSet s2 = ruleEngineFactory.createStatusRuleSet(brand.getId());
        TestRuleSet s3 = ruleEngineFactory.createStatusRuleSet(brand.getId());

        RuleEnginePage page = new RuleEnginePage(driver).openForBrand(brand.getId(), RuleEnginePage.TAB_STATUS);
        page.rowByName(s3.getName()).shouldBe(com.codeborne.selenide.Condition.visible);  // wait for the list to render
        List<String> ui = page.orderedNames();

        // API order (priority ASC) is the oracle; the UI must render in the same order.
        List<String> apiOrder = ruleEngineFactory.list(brand.getId(), RuleEngineFactory.STATUS).stream()
                .map(RuleSetResponse::getName).toList();
        assertThat(apiOrder).as("API priority-asc order").containsExactly(s1.getName(), s2.getName(), s3.getName());
        assertThat(ui).as("UI row order equals API priority-asc order").containsExactlyElementsOf(apiOrder);
    }

    @Test(description = "A newly created rule set is added last with the lowest priority (FR-2)")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("27020")
    public void newRuleSetGetsLowestPriority() {
        TestBrand brand = brandFactory.create();
        TestRuleSet first = ruleEngineFactory.createStatusRuleSet(brand.getId());
        String name = RuleEngineFactory.uniqueName();

        new RuleEnginePage(driver)
                .openForBrand(brand.getId(), RuleEnginePage.TAB_STATUS)
                .clickAddSetOfRules()
                .setName(name)
                .selectRuleType("Total calls").selectCondition("More than").setNumberOfCalls("5")
                .selectResultType("Archive lead")
                .clickCreate().confirmCreate();

        RuleSetResponse seeded = ruleEngineFactory.fetchByName(brand.getId(), RuleEngineFactory.STATUS, first.getName());
        RuleSetResponse created = ruleEngineFactory.fetchByName(brand.getId(), RuleEngineFactory.STATUS, name);
        assertThat(created).as("new rule set present").isNotNull();
        assertThat(created.getPriority()).as("new set has the lowest priority (highest number = last)")
                .isGreaterThan(seeded.getPriority());
        RuleEnginePage list = new RuleEnginePage(driver);
        list.rowByName(name).shouldBe(com.codeborne.selenide.Condition.visible);  // wait for the list to render
        assertThat(list.orderedNames()).as("new set rendered last").endsWith(name);
    }

    @Test(description = "Drag-and-drop reorders a rule set and persists the new priority (FR-2)")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("27022")
    public void dragReorderPersists() {
        TestBrand brand = brandFactory.create();
        TestRuleSet a = ruleEngineFactory.createStatusRuleSet(brand.getId());   // priority 1
        TestRuleSet b = ruleEngineFactory.createStatusRuleSet(brand.getId());   // priority 2

        RuleEnginePage page = new RuleEnginePage(driver).openForBrand(brand.getId(), RuleEnginePage.TAB_STATUS);
        page.rowByName(b.getName()).shouldBe(com.codeborne.selenide.Condition.visible);  // wait for the list
        assertThat(page.orderedNames()).as("initial order").containsExactly(a.getName(), b.getName());

        page.reorderByDrag(b.getName(), a.getName());   // drag B above A

        // Wait for the reorder to settle: the first row becomes B. Then assert UI + API order.
        page.nameCells().first().shouldHave(com.codeborne.selenide.Condition.exactText(b.getName()));
        assertThat(page.orderedNames()).as("order after drag").containsExactly(b.getName(), a.getName());
        List<String> apiOrder = ruleEngineFactory.list(brand.getId(), RuleEngineFactory.STATUS).stream()
                .map(RuleSetResponse::getName).toList();
        assertThat(apiOrder).as("persisted priority-asc order after drag").containsExactly(b.getName(), a.getName());
    }
}
