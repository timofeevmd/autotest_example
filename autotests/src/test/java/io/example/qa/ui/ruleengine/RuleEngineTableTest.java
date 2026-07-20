package io.example.qa.ui.ruleengine;

import io.example.qa.BaseRuleEngineUiTest;
import io.example.qa.data.UiText;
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

import static com.codeborne.selenide.Condition.attribute;
import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Condition.visible;

/**
 * EXAMPLE-1562 AC_1 "View Rule Engine Table". One Chrome session per class; the base provisions the unique
 * session Admin, this class seeds a HOST brand with one Status rule set (for the row-render checks) and
 * a separate EMPTY brand (for the no-results message). Atomic: one assertion focus per test.
 */
@Epic("Settings")
@Feature("Brands")
@Story("[Rule Engine] EXAMPLE-1562 Status Rules Management")
public class RuleEngineTableTest extends BaseRuleEngineUiTest {

    private TestBrand hostBrand;
    private TestBrand emptyBrand;
    private TestRuleSet seededSet;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        hostBrand = brandFactory.create();
        seededSet = ruleEngineFactory.createStatusRuleSet(hostBrand.getId());
        emptyBrand = brandFactory.create();
    }

    @Test(description = "Status rules tab is selected by default when the Rule Engine page opens")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26888")
    public void statusTabActiveByDefault() {
        RuleEnginePage page = new RuleEnginePage(driver).openForBrand(hostBrand.getId(), RuleEnginePage.TAB_STATUS);
        page.statusTab().shouldBe(visible).shouldHave(attribute("aria-pressed", "true"));
    }

    @Test(description = "A seeded Status rule set renders as a row showing its name")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("26890")
    public void seededRuleSetRendersRow() {
        RuleEnginePage page = new RuleEnginePage(driver).openForBrand(hostBrand.getId(), RuleEnginePage.TAB_STATUS);
        page.rowByName(seededSet.getName()).shouldBe(visible);
        page.statusChipByName(seededSet.getName()).shouldHave(text("Active"));
    }

    @Test(description = "A brand with no rule sets shows the 'No rule sets have been created yet.' message")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26892")
    public void emptyBrandShowsNoResults() {
        RuleEnginePage page = new RuleEnginePage(driver).openForBrand(emptyBrand.getId(), RuleEnginePage.TAB_STATUS);
        page.emptyState().shouldBe(visible).shouldHave(text(UiText.NO_RULE_SETS));
    }

    @Test(description = "Switching to the Ranking rules tab marks it active (aria-pressed)")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26894")
    public void rankingTabActivates() {
        RuleEnginePage page = new RuleEnginePage(driver).openForBrand(hostBrand.getId(), RuleEnginePage.TAB_STATUS);
        page.openTab(RuleEnginePage.TAB_RANKING);
        page.rankingTab().shouldHave(attribute("aria-pressed", "true"));
    }

    @Test(description = "Switching to the Lead queue rules tab marks it active (aria-pressed)")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26896")
    public void leadQueueTabActivates() {
        RuleEnginePage page = new RuleEnginePage(driver).openForBrand(hostBrand.getId(), RuleEnginePage.TAB_STATUS);
        page.openTab(RuleEnginePage.TAB_LEAD_QUEUE);
        page.leadQueueTab().shouldHave(attribute("aria-pressed", "true"));
    }
}
