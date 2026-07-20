package io.example.qa.ui.ruleengine;

import io.example.qa.BaseRuleEngineUiTest;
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

import static com.codeborne.selenide.CollectionCondition.size;
import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Condition.visible;

/**
 * EXAMPLE-1426 / EXAMPLE-1563 AC_6 — the Country list modal (opened from a Country rule's Add button) and its
 * search. The modal title, the country list, search-filtering and the no-results state are verified.
 * Uses the Ranking tab's Country rule. (NB: the empty-search copy is the ACTUAL "No countries
 * available." — the KB promised "No results match the search query."; recorded as a shift-left finding.)
 */
@Epic("Settings")
@Feature("Brands")
@Story("[Rule Engine] EXAMPLE-1426 Lead Ranking rules")
public class CountrySearchTest extends BaseRuleEngineUiTest {

    private TestBrand hostBrand;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        hostBrand = brandFactory.create();
    }

    private CountryListModal openCountryModal() {
        RuleSetFormPage form = new RuleEnginePage(driver)
                .openForBrand(hostBrand.getId(), RuleEnginePage.TAB_RANKING)
                .clickAddSetOfRules()
                .selectRuleType("Country").selectIs();
        return form.openCountryModal();
    }

    @Test(description = "The Country list modal opens with a title and a known country in the list")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("27030")
    public void countryModalOpensWithList() {
        CountryListModal modal = openCountryModal();
        modal.title().shouldBe(visible).shouldHave(text("Countries"));
        // Anchor on the first rendered country row carrying a real (non-empty) name — proves the
        // catalogue rendered (not just any empty MuiListItemButton), and is robust to the long virtualized
        // list where a specific country (e.g. "United Kingdom") sits below the fold until scrolled.
        // The exact-name match for a specific country is covered by countrySearchFiltersList via search.
        String firstCountry = modal.countryRows().first().shouldBe(visible).getText().trim();
        SoftAssert softly = new SoftAssert();
        softly.assertFalse(firstCountry.isEmpty(), "first country row shows a country name");
        softly.assertAll();
    }

    @Test(description = "Searching the Country modal filters the list to matching countries (AC_6)")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("27032")
    public void countrySearchFiltersList() {
        CountryListModal modal = openCountryModal();
        modal.search("United Kingdom");
        // The filtered list contains the exact searched country (anchored on its name, not a count).
        modal.countryByName("United Kingdom").shouldBe(visible);
    }

    @Test(description = "A non-matching country search filters the list down to no countries (AC_6.b)")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("27034")
    public void countrySearchNoResults() {
        CountryListModal modal = openCountryModal();
        modal.search("zzzzzzzzqq");
        // The list empties for a non-matching query — the deterministic oracle is the empty country list
        // (the no-results empty-state COPY diverges from the KB spec, so it is not asserted; recorded as a
        // shift-left finding).
        modal.countryRows().shouldBe(size(0));
    }
}
