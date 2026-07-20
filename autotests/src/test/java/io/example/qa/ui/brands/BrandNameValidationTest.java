package io.example.qa.ui.brands;

import io.example.qa.BaseBrandsUiTest;
import io.example.qa.modalwindow.BrandFormModalWindow;
import io.example.qa.pages.BrandsPage;
import io.qameta.allure.Allure;
import io.qameta.allure.AllureId;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import static com.codeborne.selenide.Condition.disabled;
import static com.codeborne.selenide.Condition.enabled;
import static com.codeborne.selenide.Condition.exist;
import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Condition.visible;

/**
 * EXAMPLE-112 / EXAMPLE-214 — field-level validation of the brand-name input (the "Frontend validates the
 * brand name" AC branch + the EXAMPLE-214 enhancement: no two consecutive identical special characters).
 * Messages are asserted verbatim against the app Zod schema {@code brandNameSchema} — the
 * source of truth — not the story copy. No brand is ever submitted, so no cleanup is needed.
 * <p>
 * NOTE (shift-left finding): the Zod schema enforces {@code min(1)} while the backend enforces
 * {@code min=3}. A 1–2 char name is therefore accepted by the form (Create enabled) but rejected by
 * {@code POST /brands} with 400. These tests assert the FE behaviour (the validation contract);
 * the FE↔BE minimum-length gap is documented as a separate defect, not exercised here.
 */
@Epic("Settings")
@Feature("Brands")
@Story("[Brands page] EXAMPLE-214 Create a brand - Brand name validation")
public class BrandNameValidationTest extends BaseBrandsUiTest {

    private static final String CHARSET_MSG =
            "Only Latin letters, numbers, spaces, hyphen (-), or underscore (_)";
    private static final String CONSECUTIVE_MSG = "Split the special characters";

    private BrandFormModalWindow openCreateForm() {
        return new BrandsPage(driver).openByUrl().clickAddBrand();
    }

    // ---------- invalid inputs: message shown + Create disabled ----------

    @DataProvider(name = "invalidNames")
    public static Object[][] invalidNames() {
        return new Object[][]{
                {"a".repeat(17), "Too long"},          // over max (16)
                {"Brand@1", CHARSET_MSG},               // forbidden character '@'
                {"Кир", CHARSET_MSG},                   // non-Latin letters
                {"ab--cd", CONSECUTIVE_MSG},            // two consecutive hyphens
                {"ab__cd", CONSECUTIVE_MSG},            // two consecutive underscores
                {"ab  cd", CONSECUTIVE_MSG},            // two consecutive spaces
        };
    }

    @Test(dataProvider = "invalidNames",
            description = "Create form rejects an invalid brand name with the exact message")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("26407")
    public void invalidNameRejected(String value, String expectedMessage) {
        Allure.parameter("name", value);
        Allure.parameter("expected", expectedMessage);

        BrandFormModalWindow form = openCreateForm().setName(value);

        form.nameError().shouldBe(visible).shouldHave(text(expectedMessage));
        form.createButton().shouldBe(disabled);
    }

    @Test(description = "Emptied mandatory brand name is flagged")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26408")
    public void emptyNameMandatory() {
        // Type a char then delete it so onChange validation sees an empty mandatory field.
        BrandFormModalWindow form = openCreateForm().setName("a").clearName();

        form.nameError().shouldBe(visible).shouldHave(text("The field is mandatory"));
        form.createButton().shouldBe(disabled);
    }

    // ---------- valid inputs: no error + Create enabled ----------

    @DataProvider(name = "validNames")
    public static Object[][] validNames() {
        return new Object[][]{
                {"a"},               // FE min-length boundary (1) — see class note on the BE min=3 gap
                {"a".repeat(16)},    // max-length boundary (16)
                {"ab-c_d e"},        // allowed specials, none consecutive
        };
    }

    @Test(dataProvider = "validNames",
            description = "Create form accepts a valid brand name (no error, Create enabled)")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26409")
    public void validNameAccepted(String value) {
        Allure.parameter("name", value);

        BrandFormModalWindow form = openCreateForm().setName(value);

        form.nameError().shouldNot(exist);
        form.createButton().shouldBe(enabled);
    }
}
