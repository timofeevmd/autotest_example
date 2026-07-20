package io.example.qa.ui.ruleengine;

import io.example.qa.BaseRuleEngineUiTest;
import io.example.qa.api.dto.response.RuleSetResponse;
import io.example.qa.factory.RuleEngineFactory;
import io.example.qa.factory.model.TestBrand;
import io.example.qa.pages.RuleEnginePage;
import io.qameta.allure.AllureId;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import java.util.List;
import java.util.Map;

import static com.codeborne.selenide.Condition.visible;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * EXAMPLE-1562 AC_2 — creating a Status rule set with EACH rule/result option (component coverage beyond
 * the simplest Total-calls→Archive path). Each test drives the full create flow with one option and
 * verifies the rule set persisted with the expected BE rule/result type. Statuses are global on
 * pre-prod (the picker selects the first available). Oracle: API list + rendered row.
 */
@Epic("Settings")
@Feature("Brands")
@Story("[Rule Engine] EXAMPLE-1562 Status Rules Management")
public class StatusRuleOptionsTest extends BaseRuleEngineUiTest {

    private TestBrand hostBrand;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        hostBrand = brandFactory.create();
    }

    private io.example.qa.pages.RuleSetFormPage openCreateForm() {
        return new RuleEnginePage(driver)
                .openForBrand(hostBrand.getId(), RuleEnginePage.TAB_STATUS)
                .clickAddSetOfRules();
    }

    private RuleSetResponse created(String name) {
        return ruleEngineFactory.fetchByName(hostBrand.getId(), RuleEngineFactory.STATUS, name);
    }

    @Test(description = "Create a Status rule set with a Previous Status rule (is → status)")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("26992")
    public void createWithPreviousStatusRule() {
        String name = RuleEngineFactory.uniqueName();
        io.example.qa.pages.RuleSetFormPage form = openCreateForm()
                .setName(name)
                .selectRuleType("Previous Status").selectIs();
        form.selectFirstPreviousStatus();   // returns the chosen status name; breaks the fluent chain
        form.selectResultType("Archive lead").clickCreate().confirmCreate();

        RuleSetResponse api = created(name);
        SoftAssert softly = new SoftAssert();
        softly.assertNotNull(api, "rule set with Previous Status rule persisted");
        Map<String, Object> rule = api.getRules().get(0);
        softly.assertEquals(rule.get("type"), "previous_status", "rule type");
        // "is" persists operator=eq and the chosen status id in `value`.
        // TODO: anchor the exact picked status — selectFirstPreviousStatus() returns the status NAME but
        // the FE stores the status ID in `value`, so the captured text can't be compared 1:1 without a
        // name→id lookup. Anchoring the value SHAPE (a positive status id persisted under operator=eq).
        softly.assertEquals(rule.get("operator"), "eq", "Previous Status 'is' → eq");
        softly.assertTrue(((Number) rule.get("value")).intValue() > 0, "a real status id persisted");
        new RuleEnginePage(driver).rowByName(name).shouldBe(visible);
        softly.assertAll();
    }

    @Test(description = "Create a Status rule set with a Lead rank rule (operator + number)")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("26994")
    public void createWithLeadRankRule() {
        String name = RuleEngineFactory.uniqueName();
        openCreateForm()
                .setName(name)
                .selectRuleType("Lead rank").selectCondition("More than").setRankNumber("3")
                .selectResultType("Archive lead")
                .clickCreate().confirmCreate();

        RuleSetResponse api = created(name);
        SoftAssert softly = new SoftAssert();
        softly.assertNotNull(api, "rule set with Lead rank rule persisted");
        Map<String, Object> rule = api.getRules().get(0);
        softly.assertEquals(rule.get("type"), "rank", "rule type");
        // "More than 3" persists as operator=gt with the entered number in `value`.
        softly.assertEquals(rule.get("operator"), "gt", "Lead rank 'More than' → gt");
        softly.assertEquals(((Number) rule.get("value")).intValue(), 3, "entered Lead rank = 3");
        new RuleEnginePage(driver).rowByName(name).shouldBe(visible);
        softly.assertAll();
    }

    @Test(description = "Create a Status rule set with a Marketing Source rule (is → value)")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26996")
    public void createWithMarketingSourceRule() {
        String name = RuleEngineFactory.uniqueName();
        openCreateForm()
                .setName(name)
                .selectRuleType("Marketing Source").selectIs().setMarketingSource("FacebookAds")
                .selectResultType("Archive lead")
                .clickCreate().confirmCreate();

        RuleSetResponse api = created(name);
        SoftAssert softly = new SoftAssert();
        softly.assertNotNull(api, "rule set with Marketing Source rule persisted");
        Map<String, Object> rule = api.getRules().get(0);
        softly.assertEquals(rule.get("type"), "marketing_source", "rule type");
        // "is" → operator=eq; the entered source persists verbatim as the sole stringCriteria element.
        softly.assertEquals(rule.get("operator"), "eq", "Marketing Source 'is' → eq");
        @SuppressWarnings("unchecked")
        List<Object> sources = (List<Object>) rule.get("stringCriteria");
        // KEPT HARD: containsExactly is a fluent multi-condition matcher with no single SoftAssert mapping.
        assertThat(sources).as("entered Marketing Source persisted").containsExactly("FacebookAds");
        new RuleEnginePage(driver).rowByName(name).shouldBe(visible);
        softly.assertAll();
    }

    @Test(description = "Create a Status rule set with a Change status result")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("26998")
    public void createWithChangeStatusResult() {
        String name = RuleEngineFactory.uniqueName();
        io.example.qa.pages.RuleSetFormPage form = openCreateForm()
                .setName(name)
                .selectRuleType("Total calls").selectCondition("More than").setNumberOfCalls("4")
                .selectResultType("Change status");
        form.selectFirstStatus();
        form.clickCreate().confirmCreate();

        RuleSetResponse api = created(name);
        SoftAssert softly = new SoftAssert();
        softly.assertNotNull(api, "rule set with Change status result persisted");
        // Value-anchored: the "Change status" result carries the chosen status id under `changeStatus`.
        // TODO: anchor the exact target status — selectFirstStatus() returns the status NAME but the FE
        // stores the status ID in `changeStatus`, so the captured text can't be compared 1:1 without a
        // name→id lookup. Anchoring the value SHAPE (a real, positive status id persisted) instead.
        // KEPT HARD: containsKey is a Map matcher outside the SoftAssert mapping; left as AssertJ.
        assertThat(api.getResult()).as("result carries changeStatus").containsKey("changeStatus");
        softly.assertTrue(((Number) api.getResult().get("changeStatus")).intValue() > 0,
                "Change status → a real status id persisted");
        new RuleEnginePage(driver).rowByName(name).shouldBe(visible);
        softly.assertAll();
    }

    @Test(description = "Create a Status rule set with a Lock lead result (period + number)")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("27000")
    public void createWithLockLeadResult() {
        String name = RuleEngineFactory.uniqueName();
        openCreateForm()
                .setName(name)
                .selectRuleType("Total calls").selectCondition("More than").setNumberOfCalls("4")
                .selectResultType("Lock lead").selectLockPeriod("Days").setNumber("7")
                .clickCreate().confirmCreate();

        RuleSetResponse api = created(name);
        SoftAssert softly = new SoftAssert();
        softly.assertNotNull(api, "rule set with Lock lead result persisted");
        // KEPT HARD: containsKey is a Map matcher outside the SoftAssert mapping; left as AssertJ.
        assertThat(api.getResult()).as("result carries lockLeadDuration").containsKey("lockLeadDuration");
        // Value-anchored: the entered "7 Days" persists as lockLeadDuration {value:7, unit:"days"}.
        @SuppressWarnings("unchecked")
        Map<String, Object> lock = (Map<String, Object>) api.getResult().get("lockLeadDuration");
        softly.assertNotNull(lock, "lock duration persisted");
        softly.assertEquals(((Number) lock.get("value")).intValue(), 7, "Lock lead = 7");
        softly.assertEquals(lock.get("unit"), "days", "Lock lead period = Days");
        new RuleEnginePage(driver).rowByName(name).shouldBe(visible);
        softly.assertAll();
    }
}
