package io.example.qa.ui.ruleengine;

import io.example.qa.BaseRuleEngineUiTest;
import io.example.qa.api.dto.response.RuleSetResponse;
import io.example.qa.factory.RuleEngineFactory;
import io.example.qa.factory.model.TestBrand;
import io.example.qa.factory.model.TestLeadQueue;
import io.example.qa.modalwindow.CountryListModal;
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

import java.util.List;
import java.util.Map;

import static com.codeborne.selenide.Condition.visible;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * EXAMPLE-1563 AC_2 — creating a Lead Queue rule set with each rule option (Lead age, Country, Status,
 * Marketing Source, Lead is unassigned from agent) + the Assign-to-queue result against a real seeded
 * Lead Queue. Oracle: API list + rendered row.
 */
@Epic("Settings")
@Feature("Brands")
@Story("[Rule Engine] EXAMPLE-1563 Lead Queue Rules")
public class QueueRuleOptionsTest extends BaseRuleEngineUiTest {

    private TestBrand hostBrand;
    private TestLeadQueue hostQueue;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        hostBrand = brandFactory.create();
        hostQueue = leadQueueFactory.createForBrand(hostBrand.getId(), hostBrand.getName());
    }

    private RuleSetFormPage openCreateForm() {
        return new RuleEnginePage(driver)
                .openForBrand(hostBrand.getId(), RuleEnginePage.TAB_LEAD_QUEUE)
                .clickAddSetOfRules();
    }

    private RuleSetResponse created(String name) {
        return ruleEngineFactory.fetchByName(hostBrand.getId(), RuleEngineFactory.LEAD_QUEUE, name);
    }

    @Test(description = "Create a Lead-queue rule set with a Lead age rule (condition + period + number)")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("27036")
    public void createWithLeadAgeRule() {
        String name = RuleEngineFactory.uniqueName();
        openCreateForm()
                .setName(name)
                .selectRuleType("Lead age").selectCondition("More than").selectLeadAgePeriod("Days").setNumber("30")
                .selectResultType("Assign lead to lead queue").selectLeadQueue(hostQueue.getName())
                .clickCreate().confirmCreate();

        RuleSetResponse api = created(name);
        SoftAssert softly = new SoftAssert();
        softly.assertNotNull(api, "rule set with Lead age rule persisted");
        Map<String, Object> rule = api.getRules().get(0);
        softly.assertEquals(rule.get("type"), "age", "rule type");
        // The "30 Days" entry persists as durationCriteria {value:30, unit:"days"} (FE TimePeriod.Days).
        @SuppressWarnings("unchecked")
        Map<String, Object> duration = (Map<String, Object>) rule.get("durationCriteria");
        softly.assertNotNull(duration, "Lead age duration persisted");
        softly.assertEquals(((Number) duration.get("value")).intValue(), 30, "Lead age = 30");
        softly.assertEquals(duration.get("unit"), "days", "Lead age period = Days");
        new RuleEnginePage(driver).rowByName(name).shouldBe(visible);
        softly.assertAll();
    }

    @Test(description = "Create a Lead-queue rule set with a Country rule (modal)")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("27038")
    public void createWithCountryRule() {
        String name = RuleEngineFactory.uniqueName();
        RuleSetFormPage form = openCreateForm().setName(name).selectRuleType("Country").selectIs();
        CountryListModal modal = form.openCountryModal();
        modal.selectFirstCountry();
        modal.save()
                .selectResultType("Assign lead to lead queue").selectLeadQueue(hostQueue.getName())
                .clickCreate().confirmCreate();

        RuleSetResponse api = created(name);
        SoftAssert softly = new SoftAssert();
        softly.assertNotNull(api, "rule set with Country rule persisted");
        Map<String, Object> rule = api.getRules().get(0);
        softly.assertEquals(rule.get("type"), "country", "rule type");
        // "is" persists operator=eq; the picked country persists as a single ISO code in stringCriteria.
        // TODO: anchor the exact picked country — the modal exposes the country NAME but the FE stores the
        // ISO CODE (CountriesPicker valueKey='code'), so the captured text can't be compared 1:1 without a
        // name→code lookup. Anchoring the value SHAPE (exactly one code persisted, operator=eq) instead.
        softly.assertEquals(rule.get("operator"), "eq", "Country 'is' → eq");
        @SuppressWarnings("unchecked")
        List<Object> codes = (List<Object>) rule.get("stringCriteria");
        softly.assertEquals(codes.size(), 1, "a single country code persisted");
        softly.assertTrue(String.valueOf(codes.get(0)) != null && !String.valueOf(codes.get(0)).isBlank(), "persisted country code is non-blank");
        new RuleEnginePage(driver).rowByName(name).shouldBe(visible);
        softly.assertAll();
    }

    @Test(description = "Create a Lead-queue rule set with a Status rule (is → status)")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("27040")
    public void createWithStatusRule() {
        String name = RuleEngineFactory.uniqueName();
        RuleSetFormPage form = openCreateForm().setName(name).selectRuleType("Status").selectIs();
        form.selectFirstStatus();
        form.selectResultType("Assign lead to lead queue").selectLeadQueue(hostQueue.getName())
                .clickCreate().confirmCreate();

        RuleSetResponse api = created(name);
        SoftAssert softly = new SoftAssert();
        softly.assertNotNull(api, "rule set with Status rule persisted");
        // The Lead-Queue "Status" rule option maps to the backend rule type "new_status".
        Map<String, Object> rule = api.getRules().get(0);
        softly.assertEquals(rule.get("type"), "new_status", "rule type");
        // "is" persists operator=eq and the chosen status id in `value`.
        // TODO: anchor the exact picked status — selectFirstStatus() returns the status NAME but the FE
        // stores the status ID in `value`, so the captured text can't be compared 1:1 without a name→id
        // lookup. Anchoring the value SHAPE (a positive status id persisted under operator=eq) instead.
        softly.assertEquals(rule.get("operator"), "eq", "Status 'is' → eq");
        softly.assertTrue(((Number) rule.get("value")).intValue() > 0, "a real status id persisted");
        new RuleEnginePage(driver).rowByName(name).shouldBe(visible);
        softly.assertAll();
    }

    @Test(description = "Create a Lead-queue rule set with a Marketing Source rule")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("27042")
    public void createWithMarketingSourceRule() {
        String name = RuleEngineFactory.uniqueName();
        openCreateForm()
                .setName(name)
                .selectRuleType("Marketing Source").selectIs().setMarketingSource("TikTokAds")
                .selectResultType("Assign lead to lead queue").selectLeadQueue(hostQueue.getName())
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
        // containsExactly is a fluent multi-element matcher with no single SoftAssert equivalent — kept HARD.
        assertThat(sources).as("entered Marketing Source persisted").containsExactly("TikTokAds");
        new RuleEnginePage(driver).rowByName(name).shouldBe(visible);
        softly.assertAll();
    }

    @Test(description = "Create a Lead-queue rule set with a Lead-is-unassigned rule (no sub-fields)")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("27044")
    public void createWithUnassignedRule() {
        String name = RuleEngineFactory.uniqueName();
        openCreateForm()
                .setName(name)
                .selectRuleType("Lead is unassigned from agent")
                .selectResultType("Assign lead to lead queue").selectLeadQueue(hostQueue.getName())
                .clickCreate().confirmCreate();

        RuleSetResponse api = created(name);
        SoftAssert softly = new SoftAssert();
        softly.assertNotNull(api, "rule set with Lead-is-unassigned rule persisted");
        softly.assertEquals(api.getRules().get(0).get("type"), "lead_is_unassigned_from_agent", "rule type");
        new RuleEnginePage(driver).rowByName(name).shouldBe(visible);
        softly.assertAll();
    }
}
