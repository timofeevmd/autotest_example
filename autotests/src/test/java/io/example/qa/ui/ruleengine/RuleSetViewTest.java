package io.example.qa.ui.ruleengine;

import io.example.qa.BaseRuleEngineUiTest;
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

import static com.codeborne.selenide.Condition.exactText;
import static com.codeborne.selenide.Condition.exist;
import static com.codeborne.selenide.Condition.visible;

/**
 * EXAMPLE-1562 AC_4 "View Rule Set" (Status tab). View opens a read-only form headed by the rule-set name
 * with a Back button and disabled fields; Back returns to the table. The base seeds the session Admin;
 * this class seeds a host brand + one rule set. Atomic.
 */
@Epic("Settings")
@Feature("Brands")
@Story("[Rule Engine] EXAMPLE-1562 Status Rules Management")
public class RuleSetViewTest extends BaseRuleEngineUiTest {

    private TestBrand hostBrand;
    private TestRuleSet set;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        hostBrand = brandFactory.create();
        set = ruleEngineFactory.createStatusRuleSet(hostBrand.getId());
    }

    @Test(description = "View opens the read-only form headed by the rule-set name")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26930")
    public void viewShowsRuleSetName() {
        RuleSetFormPage view = new RuleEnginePage(driver)
                .openForBrand(hostBrand.getId(), RuleEnginePage.TAB_STATUS)
                .clickViewByName(set.getName());

        view.viewName().shouldBe(visible).shouldHave(exactText(set.getName()));
    }

    @Test(description = "View mode is read-only — no Create/Save submit button is rendered")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26932")
    public void viewIsReadOnly() {
        RuleSetFormPage view = new RuleEnginePage(driver)
                .openForBrand(hostBrand.getId(), RuleEnginePage.TAB_STATUS)
                .clickViewByName(set.getName());

        view.viewName().shouldBe(visible);          // we are on the View form …
        view.submitButton().shouldNot(exist);       // … which renders no Create/Save action
    }

    @Test(description = "Back from the View form returns to the rule-type table")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26934")
    public void backReturnsToTable() {
        RuleEnginePage page = new RuleEnginePage(driver)
                .openForBrand(hostBrand.getId(), RuleEnginePage.TAB_STATUS);
        page.clickViewByName(set.getName()).clickBack();

        page.addSetButton().shouldBe(visible);
        page.rowByName(set.getName()).shouldBe(visible);
    }
}
