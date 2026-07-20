package io.example.qa.ui.ruleengine;

import io.example.qa.BaseRuleEngineUiTest;
import io.example.qa.factory.RuleEngineFactory;
import io.example.qa.factory.model.TestBrand;
import io.example.qa.factory.model.TestRuleSet;
import io.example.qa.modalwindow.DeleteRuleSetModalWindow;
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

import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Condition.visible;

/**
 * EXAMPLE-1562 AC_5 "Delete Rule Set" (Status tab). Delete opens a confirmation ("Delete rule set");
 * confirming removes the rule set, cancelling keeps it. Each test seeds its OWN rule set. The success
 * banner is not asserted (suppressed by the confirmed FE toast bug); the oracle is keyed API absence
 * + the row disappearing. Atomic.
 */
@Epic("Settings")
@Feature("Brands")
@Story("[Rule Engine] EXAMPLE-1562 Status Rules Management")
public class RuleSetDeleteTest extends BaseRuleEngineUiTest {

    private TestBrand hostBrand;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        hostBrand = brandFactory.create();
    }

    @Test(description = "The delete confirmation shows the 'Delete rule set' title and warning text")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26936")
    public void deleteConfirmationShowsCopy() {
        TestRuleSet set = ruleEngineFactory.createStatusRuleSet(hostBrand.getId());

        DeleteRuleSetModalWindow dialog = new RuleEnginePage(driver)
                .openForBrand(hostBrand.getId(), RuleEnginePage.TAB_STATUS)
                .clickDeleteByName(set.getName());

        dialog.title().shouldBe(visible).shouldHave(text("Delete rule set"));
        dialog.message().shouldHave(text("Are you sure you want to delete the rule set?"));
    }

    @Test(description = "Confirming delete removes the rule set (row gone, API absent)")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("26938")
    public void confirmDeleteRemovesRuleSet() {
        TestRuleSet set = ruleEngineFactory.createStatusRuleSet(hostBrand.getId());

        RuleEnginePage page = new RuleEnginePage(driver)
                .openForBrand(hostBrand.getId(), RuleEnginePage.TAB_STATUS);
        page.clickDeleteByName(set.getName()).confirmDelete();

        page.rowByName(set.getName()).shouldNot(visible);
        SoftAssert softly = new SoftAssert();
        softly.assertNull(ruleEngineFactory.fetchByName(hostBrand.getId(), RuleEngineFactory.STATUS, set.getName()),
                "rule set absent from the API after delete");
        softly.assertAll();
    }

    @Test(description = "Cancel on the delete confirmation keeps the rule set")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26940")
    public void cancelDeleteKeepsRuleSet() {
        TestRuleSet set = ruleEngineFactory.createStatusRuleSet(hostBrand.getId());

        RuleEnginePage page = new RuleEnginePage(driver)
                .openForBrand(hostBrand.getId(), RuleEnginePage.TAB_STATUS);
        page.clickDeleteByName(set.getName()).clickCancel();

        page.rowByName(set.getName()).shouldBe(visible);
        SoftAssert softly = new SoftAssert();
        softly.assertNotNull(ruleEngineFactory.fetchByName(hostBrand.getId(), RuleEngineFactory.STATUS, set.getName()),
                "rule set still present after Cancel");
        softly.assertAll();
    }
}
