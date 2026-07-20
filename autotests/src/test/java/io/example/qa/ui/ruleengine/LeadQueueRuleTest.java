package io.example.qa.ui.ruleengine;

import io.example.qa.BaseRuleEngineUiTest;
import io.example.qa.api.dto.response.RuleSetResponse;
import io.example.qa.data.UiText;
import io.example.qa.factory.RuleEngineFactory;
import io.example.qa.factory.model.TestBrand;
import io.example.qa.factory.model.TestLeadQueue;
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
import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Condition.visible;

/**
 * EXAMPLE-1563 — Lead Queue rules (Lead queue tab): table (empty + seeded row), the Create-form rule /
 * result option catalogues, full create-through-the-UI (assigning to a real seeded Lead Queue), and
 * Delete. The class seeds one host brand + one host Lead Queue; queue rule sets assign leads to it.
 * The success banner is not asserted (suppressed by the confirmed FE toast bug); oracle = API + row.
 */
@Epic("Settings")
@Feature("Brands")
@Story("[Rule Engine] EXAMPLE-1563 Lead Queue Rules")
public class LeadQueueRuleTest extends BaseRuleEngineUiTest {

    private TestBrand hostBrand;
    private TestBrand emptyBrand;
    private TestLeadQueue hostQueue;
    private TestRuleSet seededSet;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        hostBrand = brandFactory.create();
        hostQueue = leadQueueFactory.createForBrand(hostBrand.getId(), hostBrand.getName());
        seededSet = ruleEngineFactory.createQueueRuleSet(hostBrand.getId(), hostQueue.getId());
        emptyBrand = brandFactory.create();
    }

    private RuleSetFormPage openCreateForm() {
        return new RuleEnginePage(driver)
                .openForBrand(hostBrand.getId(), RuleEnginePage.TAB_LEAD_QUEUE)
                .clickAddSetOfRules();
    }

    @Test(description = "A brand with no Lead-queue rule sets shows the no-results message")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26948")
    public void leadQueueTabEmptyState() {
        new RuleEnginePage(driver)
                .openForBrand(emptyBrand.getId(), RuleEnginePage.TAB_LEAD_QUEUE)
                .emptyState().shouldBe(visible).shouldHave(text(UiText.NO_RULE_SETS));
    }

    @Test(description = "A seeded Lead-queue rule set renders as a row on the Lead queue tab")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("26950")
    public void seededQueueRuleRendersRow() {
        RuleEnginePage page = new RuleEnginePage(driver)
                .openForBrand(hostBrand.getId(), RuleEnginePage.TAB_LEAD_QUEUE);
        page.rowByName(seededSet.getName()).shouldBe(visible);
        page.statusChipByName(seededSet.getName()).shouldHave(text("Active"));
    }

    @Test(description = "Lead-queue rule dropdown lists exactly its six rule options")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26952")
    public void queueRuleDropdownListsOptions() {
        RuleSetFormPage form = openCreateForm().openRuleTypeMenu();
        form.menuOption("Lead rank").shouldBe(visible);
        form.menuOption("Lead age").shouldBe(visible);
        form.menuOption("Country").shouldBe(visible);
        form.menuOption("Status").shouldBe(visible);
        form.menuOption("Marketing Source").shouldBe(visible);
        form.menuOption("Lead is unassigned from agent").shouldBe(visible);
        form.menuOptions().shouldHave(size(6));
    }

    @Test(description = "Lead-queue result dropdown offers exactly one option — Assign lead to lead queue")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26954")
    public void queueResultDropdownHasOnlyAssign() {
        RuleSetFormPage form = openCreateForm().openResultTypeMenu();
        form.menuOption("Assign lead to lead queue").shouldBe(visible);
        form.menuOptions().shouldHave(size(1));
    }

    @Test(description = "Admin creates a Lead-queue rule set (Lead rank > 5 → Assign to queue) — matches API")
    @Severity(SeverityLevel.BLOCKER)
    @AllureId("26956")
    public void adminCreatesQueueRuleSet() {
        String name = RuleEngineFactory.uniqueName();

        openCreateForm()
                .setName(name)
                .selectRuleType("Lead rank")
                .selectCondition("More than")
                .setRankNumber("5")
                .selectResultType("Assign lead to lead queue")
                .selectLeadQueue(hostQueue.getName())
                .clickCreate()
                .confirmCreate();

        // Banner not asserted (confirmed FE toast bug); oracle = API + rendered row.
        RuleSetResponse api = ruleEngineFactory.fetchByName(hostBrand.getId(), RuleEngineFactory.LEAD_QUEUE, name);
        SoftAssert softly = new SoftAssert();
        softly.assertNotNull(api, "created Lead-queue rule set from ruleset-list");
        softly.assertEquals(api.getName(), name, "created rule set name");
        softly.assertEquals(((Number) api.getResult().get("assignToQueue")).longValue(),
                hostQueue.getId(), "result assigns to the seeded queue");
        new RuleEnginePage(driver).rowByName(name).shouldBe(visible);
        softly.assertAll();
    }

    @Test(description = "Confirming delete removes the Lead-queue rule set (row gone, API absent)")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("26958")
    public void confirmDeleteRemovesQueueRule() {
        TestRuleSet set = ruleEngineFactory.createQueueRuleSet(hostBrand.getId(), hostQueue.getId());

        RuleEnginePage page = new RuleEnginePage(driver)
                .openForBrand(hostBrand.getId(), RuleEnginePage.TAB_LEAD_QUEUE);
        page.clickDeleteByName(set.getName()).confirmDelete();

        page.rowByName(set.getName()).shouldNot(visible);
        SoftAssert softly = new SoftAssert();
        softly.assertNull(ruleEngineFactory.fetchByName(hostBrand.getId(), RuleEngineFactory.LEAD_QUEUE, set.getName()),
                "queue rule set absent from API after delete");
        softly.assertAll();
    }
}
