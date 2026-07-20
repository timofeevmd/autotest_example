package io.example.qa.ui.ruleengine;

import io.example.qa.BaseRuleEngineUiTest;
import io.example.qa.api.dto.response.RuleSetResponse;
import io.example.qa.factory.RuleEngineFactory;
import io.example.qa.factory.model.TestBrand;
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
 * EXAMPLE-1426 AC_2 — creating a Lead Ranking rule set with each rule option (Country via the modal,
 * Previous Status, Marketing Source) plus the Rank result. Oracle: API list + rendered row.
 */
@Epic("Settings")
@Feature("Brands")
@Story("[Rule Engine] EXAMPLE-1426 Lead Ranking rules")
public class RankingRuleOptionsTest extends BaseRuleEngineUiTest {

    private TestBrand hostBrand;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        hostBrand = brandFactory.create();
    }

    private RuleSetFormPage openCreateForm() {
        return new RuleEnginePage(driver)
                .openForBrand(hostBrand.getId(), RuleEnginePage.TAB_RANKING)
                .clickAddSetOfRules();
    }

    private RuleSetResponse created(String name) {
        return ruleEngineFactory.fetchByName(hostBrand.getId(), RuleEngineFactory.RANKING, name);
    }

    @Test(description = "Create a Ranking rule set with a Country rule (is → pick a country in the modal)")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("27024")
    public void createWithCountryRule() {
        String name = RuleEngineFactory.uniqueName();
        RuleSetFormPage form = openCreateForm().setName(name).selectRuleType("Country").selectIs();
        CountryListModal modal = form.openCountryModal();
        modal.selectFirstCountry();
        modal.save()
                .selectResultType("Rank").selectAction("Increased by").setRankValue("50")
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
        softly.assertTrue(String.valueOf(codes.get(0)) != null && !String.valueOf(codes.get(0)).isBlank(),
                "persisted country code is non-blank");
        // "Increased by 50" → result delta +50 (mirrors RankingRuleCreateTest's delta assertion).
        softly.assertEquals(((Number) api.getResult().get("delta")).intValue(), 50,
                "Increased by 50 → delta +50");
        new RuleEnginePage(driver).rowByName(name).shouldBe(visible);
        softly.assertAll();
    }

    @Test(description = "Create a Ranking rule set with a Previous Status rule")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("27026")
    public void createWithPreviousStatusRule() {
        String name = RuleEngineFactory.uniqueName();
        RuleSetFormPage form = openCreateForm().setName(name).selectRuleType("Previous Status").selectIs();
        form.selectFirstPreviousStatus();
        form.selectResultType("Rank").selectAction("Decreased by").setRankValue("25")
                .clickCreate().confirmCreate();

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
        // "Decreased by 25" → result delta -25 (mirrors RankingRuleCreateTest's delta assertion).
        softly.assertEquals(((Number) api.getResult().get("delta")).intValue(), -25,
                "Decreased by 25 → delta -25");
        new RuleEnginePage(driver).rowByName(name).shouldBe(visible);
        softly.assertAll();
    }

    @Test(description = "Create a Ranking rule set with a Marketing Source rule")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("27028")
    public void createWithMarketingSourceRule() {
        String name = RuleEngineFactory.uniqueName();
        openCreateForm()
                .setName(name)
                .selectRuleType("Marketing Source").selectIs().setMarketingSource("GoogleAds")
                .selectResultType("Rank").selectAction("Increased by").setRankValue("10")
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
        // containsExactly is a fluent multi-condition matcher (size + order + elements) with no clean
        // single SoftAssert equivalent — kept HARD as AssertJ.
        assertThat(sources).as("entered Marketing Source persisted").containsExactly("GoogleAds");
        // "Increased by 10" → result delta +10 (mirrors RankingRuleCreateTest's delta assertion).
        softly.assertEquals(((Number) api.getResult().get("delta")).intValue(), 10,
                "Increased by 10 → delta +10");
        new RuleEnginePage(driver).rowByName(name).shouldBe(visible);
        softly.assertAll();
    }
}
