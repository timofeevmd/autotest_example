package io.example.qa.ui.ruleengine;

import io.example.qa.BaseRuleEngineUiTest;
import io.example.qa.api.dto.response.RuleSetResponse;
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

import static com.codeborne.selenide.CollectionCondition.size;
import static com.codeborne.selenide.Condition.visible;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * EXAMPLE-1426 — Lead Ranking rules (Ranking tab). The simplest valid Ranking rule set is
 * {@code Total calls More than 5} → {@code Rank Increased by 100}; the only Ranking result is "Rank"
 * (action {Increased by | Decreased by} + value). The base seeds the session Admin; this class seeds a
 * host brand and one EXISTING ranking set (for the table-render check). Atomic.
 */
@Epic("Settings")
@Feature("Brands")
@Story("[Rule Engine] EXAMPLE-1426 Lead Ranking rules")
public class RankingRuleCreateTest extends BaseRuleEngineUiTest {

    private TestBrand hostBrand;
    private TestRuleSet existing;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        hostBrand = brandFactory.create();
        existing = ruleEngineFactory.createRankingRuleSet(hostBrand.getId());
    }

    private RuleSetFormPage openCreateForm() {
        return new RuleEnginePage(driver)
                .openForBrand(hostBrand.getId(), RuleEnginePage.TAB_RANKING)
                .clickAddSetOfRules();
    }

    @Test(description = "A seeded Ranking rule set renders as a row on the Ranking tab")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("26942")
    public void seededRankingRuleRendersRow() {
        new RuleEnginePage(driver)
                .openForBrand(hostBrand.getId(), RuleEnginePage.TAB_RANKING)
                .rowByName(existing.getName()).shouldBe(visible);
    }

    @Test(description = "The Ranking result dropdown offers exactly one option — Rank")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26944")
    public void rankingResultDropdownHasOnlyRank() {
        RuleSetFormPage form = openCreateForm().openResultTypeMenu();
        form.menuOption("Rank").shouldBe(visible);
        form.menuOptions().shouldHave(size(1));
    }

    @Test(description = "Admin creates a Ranking rule set (Total calls > 5 → Rank Increased by 100) — matches API")
    @Severity(SeverityLevel.BLOCKER)
    @AllureId("26946")
    public void adminCreatesRankingRuleSet() {
        String name = RuleEngineFactory.uniqueName();

        openCreateForm()
                .setName(name)
                .selectRuleType("Total calls")
                .selectCondition("More than")
                .setNumberOfCalls("5")
                .selectResultType("Rank")
                .selectAction("Increased by")
                .setRankValue("100")
                .clickCreate()
                .confirmCreate();

        // Banner not asserted (confirmed FE toast bug); oracle = API + rendered row.
        RuleSetResponse api = ruleEngineFactory.fetchByName(hostBrand.getId(), RuleEngineFactory.RANKING, name);
        SoftAssert softly = new SoftAssert();
        softly.assertNotNull(api, "created Ranking rule set from ruleset-list");
        softly.assertEquals(api.getName(), name, "created rule set name");
        assertThat(api.getResult()).as("Ranking result carries a delta").containsKey("delta");
        softly.assertEquals(((Number) api.getResult().get("delta")).intValue(), 100,
                "Increased by 100 → delta +100");
        softly.assertAll();
        new RuleEnginePage(driver).rowByName(name).shouldBe(visible);
    }
}
