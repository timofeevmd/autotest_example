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
import org.testng.asserts.SoftAssert;

import static com.codeborne.selenide.Condition.visible;

/**
 * EXAMPLE-1562 AC_3 "Edit Rule Set" (Status tab). Each test seeds its OWN rule set so renames/toggles
 * don't interfere across tests. The success banner is intentionally NOT asserted (suppressed by the
 * confirmed FE toast bug); the oracle is the API list + the rendered row. Atomic.
 */
@Epic("Settings")
@Feature("Brands")
@Story("[Rule Engine] EXAMPLE-1562 Status Rules Management")
public class RuleSetEditTest extends BaseRuleEngineUiTest {

    private TestBrand hostBrand;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        hostBrand = brandFactory.create();
    }

    @Test(description = "Admin renames a Status rule set — Save persists the new name (API oracle)")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("26924")
    public void renameRuleSet() {
        TestRuleSet set = ruleEngineFactory.createStatusRuleSet(hostBrand.getId());
        String newName = RuleEngineFactory.uniqueName();

        new RuleEnginePage(driver)
                .openForBrand(hostBrand.getId(), RuleEnginePage.TAB_STATUS)
                .clickEditByName(set.getName())
                .setName(newName)
                .clickSave()
                .confirmSave();

        RuleSetResponse renamed = ruleEngineFactory.fetchByName(hostBrand.getId(), RuleEngineFactory.STATUS, newName);
        SoftAssert softly = new SoftAssert();
        softly.assertNotNull(renamed, "rule set under the new name");
        softly.assertEquals((Object) renamed.getId(), set.getId(), "same rule set id after rename");
        softly.assertNull(ruleEngineFactory.fetchByName(hostBrand.getId(), RuleEngineFactory.STATUS, set.getName()),
                "old name no longer resolves");
        new RuleEnginePage(driver).rowByName(newName).shouldBe(visible);
        softly.assertAll();
    }

    @Test(description = "Toggling status to Inactive on edit persists active=false (API oracle)")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26926")
    public void toggleStatusInactive() {
        TestRuleSet set = ruleEngineFactory.createStatusRuleSet(hostBrand.getId());

        new RuleEnginePage(driver)
                .openForBrand(hostBrand.getId(), RuleEnginePage.TAB_STATUS)
                .clickEditByName(set.getName())
                .toggleStatus()
                .clickSave()
                .confirmSave();

        RuleSetResponse updated = ruleEngineFactory.fetchByName(hostBrand.getId(), RuleEngineFactory.STATUS, set.getName());
        SoftAssert softly = new SoftAssert();
        softly.assertNotNull(updated, "rule set still present");
        softly.assertFalse(updated.isActive(), "status toggled to Inactive");
        new RuleEnginePage(driver).statusChipByName(set.getName()).shouldHave(com.codeborne.selenide.Condition.text("Inactive"));
        softly.assertAll();
    }

    @Test(description = "Cancel on the edit form discards the change (name unchanged in API)")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26928")
    public void cancelEditDiscardsChange() {
        TestRuleSet set = ruleEngineFactory.createStatusRuleSet(hostBrand.getId());
        String attempted = RuleEngineFactory.uniqueName();

        new RuleEnginePage(driver)
                .openForBrand(hostBrand.getId(), RuleEnginePage.TAB_STATUS)
                .clickEditByName(set.getName())
                .setName(attempted)
                .clickCancel();

        SoftAssert softly = new SoftAssert();
        softly.assertNull(ruleEngineFactory.fetchByName(hostBrand.getId(), RuleEngineFactory.STATUS, attempted),
                "attempted new name not persisted after Cancel");
        softly.assertNotNull(ruleEngineFactory.fetchByName(hostBrand.getId(), RuleEngineFactory.STATUS, set.getName()),
                "original name preserved");
        softly.assertAll();
    }
}
