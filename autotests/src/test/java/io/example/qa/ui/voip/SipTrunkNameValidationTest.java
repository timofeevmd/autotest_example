package io.example.qa.ui.voip;

import io.example.qa.BaseSipTrunkUiTest;
import io.example.qa.factory.model.TestBrand;
import io.example.qa.pages.BrandSipTrunksPage;
import io.example.qa.pages.SipTrunkFormPage;
import io.qameta.allure.Allure;
import io.qameta.allure.AllureId;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import static com.codeborne.selenide.Condition.disabled;
import static com.codeborne.selenide.Condition.exist;
import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Condition.visible;

/**
 * EXAMPLE-280 — field-level validation of the SIP Trunk Name input. Messages are asserted verbatim against
 * the app Zod schema {@code voipFormSchema} (the source of truth), not the story copy. No trunk
 * is submitted, so only a host brand is seeded.
 * <p>
 * NOTE (shift-left): a name &gt; 16 chars is blocked by the FE ("Too long", Create disabled); the
 * backend still answers a submitted over-long name with HTTP 500 (the long-standing EXAMPLE-280 bug), so
 * these tests deliberately assert the FE contract only and never submit an invalid name.
 */
@Epic("Settings")
@Feature("Brands")
@Story("[VoIP] EXAMPLE-930 SIP Trunk management. Create SIP Trunk")
public class SipTrunkNameValidationTest extends BaseSipTrunkUiTest {

    private static final String CHARSET_MSG =
            "The name can include Latin letters, numbers, space, a hyphen (-) or an underscore(_)";
    private static final String CONSECUTIVE_MSG = "Split the special characters";

    private TestBrand hostBrand;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        hostBrand = brandFactory.create();
    }

    private SipTrunkFormPage openCreateForm() {
        return new BrandSipTrunksPage(driver).openCreateForm(hostBrand.getId());
    }

    @DataProvider(name = "invalidNames")
    public static Object[][] invalidNames() {
        return new Object[][]{
                {"a".repeat(17), "Too long"},
                {"Trunk@1", CHARSET_MSG},
                {"Кир", CHARSET_MSG},
                {"ab--cd", CONSECUTIVE_MSG},
                {"ab__cd", CONSECUTIVE_MSG},
        };
    }

    @Test(dataProvider = "invalidNames",
            description = "Create form rejects an invalid trunk name with the exact message")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("26642")
    public void invalidNameRejected(String value, String expectedMessage) {
        Allure.parameter("name", value);
        Allure.parameter("expected", expectedMessage);

        SipTrunkFormPage form = openCreateForm().setName(value);

        form.nameError().shouldBe(visible).shouldHave(text(expectedMessage));
        form.createButton().shouldBe(disabled);
    }

    @DataProvider(name = "validNames")
    public static Object[][] validNames() {
        return new Object[][]{
                {"a"},
                {"a".repeat(16)},
                {"ab-c_d e"},
        };
    }

    @Test(dataProvider = "validNames",
            description = "Create form accepts a valid trunk name (no name error)")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26643")
    public void validNameAccepted(String value) {
        Allure.parameter("name", value);

        SipTrunkFormPage form = openCreateForm().setName(value);

        form.nameError().shouldNot(exist);
    }

    @Test(description = "Emptied mandatory trunk name is flagged")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26644")
    public void emptyNameMandatory() {
        SipTrunkFormPage form = openCreateForm().setName("a").clearName();

        form.nameError().shouldBe(visible).shouldHave(text("The field is mandatory"));
        form.createButton().shouldBe(disabled);
    }
}
