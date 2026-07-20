package io.example.qa.ui.ruleengine;

import io.example.qa.BaseRuleEngineUiTest;
import io.example.qa.api.dto.response.RuleSetResponse;
import io.example.qa.data.UiText;
import io.example.qa.factory.RuleEngineFactory;
import io.example.qa.factory.model.TestBrand;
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

import static com.codeborne.selenide.Condition.disabled;
import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Condition.visible;

/**
 * EXAMPLE-1562 — rule-set NAME validation (BVA + syntax) on the Create form (Status tab). The FE Zod
 * schema enforces 1–64 chars ("Too long" over 64), uniqueness ("Already exists" — covered in
 * {@link StatusRuleCreateTest}) and no two consecutive identical special characters ("Split the
 * special characters"). Boundary set: 64 (max, accepted) / 65 (max+1, rejected). Atomic.
 */
@Epic("Settings")
@Feature("Brands")
@Story("[Rule Engine] EXAMPLE-1562 Status Rules Management")
public class RuleSetNameValidationTest extends BaseRuleEngineUiTest {

    private TestBrand hostBrand;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        hostBrand = brandFactory.create();
    }

    /** A Latin+digit name of exactly {@code len} chars (no consecutive specials), unique by prefix. */
    private static String nameOfLength(int len) {
        StringBuilder sb = new StringBuilder(RuleEngineFactory.uniqueName());
        while (sb.length() < len) {
            sb.append('a');
        }
        return sb.substring(0, len);
    }

    private RuleSetFormPage openCreateForm() {
        return new RuleEnginePage(driver)
                .openForBrand(hostBrand.getId(), RuleEnginePage.TAB_STATUS)
                .clickAddSetOfRules();
    }

    @Test(description = "Name of 65 chars (max+1) is rejected inline with 'Too long' and Create disabled")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26910")
    public void nameTooLongRejected() {
        RuleSetFormPage form = openCreateForm().setName(nameOfLength(65));
        form.nameError().shouldBe(visible).shouldHave(text(UiText.RULE_NAME_TOO_LONG));
        form.submitButton().shouldBe(disabled);
    }

    @Test(description = "Two consecutive identical special characters are rejected — 'Split the special characters'")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26912")
    public void consecutiveSpecialsRejected() {
        RuleSetFormPage form = openCreateForm().setName("QA__name");   // '__' = two identical specials
        form.nameError().shouldBe(visible).shouldHave(text(UiText.RULE_NAME_SPLIT_SPECIALS));
        form.submitButton().shouldBe(disabled);
    }

    @Test(description = "Name of exactly 64 chars (max) is accepted — the rule set is created")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26914")
    public void nameMaxLengthAccepted() {
        String name = nameOfLength(64);

        openCreateForm()
                .setName(name)
                .selectRuleType("Total calls")
                .selectCondition("More than")
                .setNumberOfCalls("5")
                .selectResultType("Archive lead")
                .clickCreate()
                .confirmCreate();

        RuleSetResponse api = ruleEngineFactory.fetchByName(hostBrand.getId(), RuleEngineFactory.STATUS, name);
        SoftAssert softly = new SoftAssert();
        softly.assertNotNull(api, "64-char-named rule set persisted");
        softly.assertEquals(api.getName(), name, "persisted 64-char name");
        new RuleEnginePage(driver).rowByName(name).shouldBe(visible);
        softly.assertAll();
    }
}
