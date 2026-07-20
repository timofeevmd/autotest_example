package io.example.qa.ui.statuses;

import io.example.qa.BaseStatusesUiTest;
import io.example.qa.modalwindow.StatusFormModalWindow;
import io.example.qa.pages.StatusesPage;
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
 * EXAMPLE-390 AC_2 / EXAMPLE-2146 — field-level validation of the status-name input. Messages are asserted
 * verbatim against the app Zod schema {@code statusFormSchema} (the source of truth: min 1,
 * max 64, Latin charset, no two consecutive identical special characters). No status is submitted,
 * so no cleanup is needed.
 */
@Epic("Settings")
@Feature("Statuses page — EXAMPLE-390 Status management")
@Story("AC_2 Create status — name validation (EXAMPLE-2146)")
public class StatusNameValidationTest extends BaseStatusesUiTest {

    private static final String CHARSET_MSG =
            "Only Latin letters, numbers, spaces, hyphen (-), or underscore (_)";
    private static final String CONSECUTIVE_MSG = "Split the special characters";

    private StatusFormModalWindow openCreateForm() {
        return new StatusesPage(driver).openByUrl().clickAddStatus();
    }

    @DataProvider(name = "invalidNames")
    public static Object[][] invalidNames() {
        return new Object[][]{
                {"a".repeat(65), "Too long"},          // over max (64)
                {"Status@1", CHARSET_MSG},              // forbidden character '@'
                {"Кир", CHARSET_MSG},                   // non-Latin letters
                {"ab--cd", CONSECUTIVE_MSG},            // two consecutive hyphens
                {"ab__cd", CONSECUTIVE_MSG},            // two consecutive underscores
                {"ab  cd", CONSECUTIVE_MSG},            // two consecutive spaces
        };
    }

    @Test(dataProvider = "invalidNames",
            description = "Create form rejects an invalid status name with the exact message")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("26476")
    public void invalidNameRejected(String value, String expectedMessage) {
        Allure.parameter("name", value);
        Allure.parameter("expected", expectedMessage);

        StatusFormModalWindow form = openCreateForm().setName(value);

        form.nameError().shouldBe(visible).shouldHave(text(expectedMessage));
        form.createButton().shouldBe(disabled);
    }

    @Test(description = "Emptied mandatory status name is flagged")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26477")
    public void emptyNameMandatory() {
        StatusFormModalWindow form = openCreateForm().setName("a").clearName();

        form.nameError().shouldBe(visible).shouldHave(text("The field is mandatory"));
        form.createButton().shouldBe(disabled);
    }

    @DataProvider(name = "validNames")
    public static Object[][] validNames() {
        return new Object[][]{
                {"z"},               // min-length boundary (1)
                {"a".repeat(64)},    // max-length boundary (64)
                {"ab-c_d e"},        // allowed specials, none consecutive
        };
    }

    @Test(dataProvider = "validNames",
            description = "Create form accepts a valid status name (no validation error)")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26478")
    public void validNameAccepted(String value) {
        Allure.parameter("name", value);

        StatusFormModalWindow form = openCreateForm().setName(value);

        // No Zod/format error; once the async uniqueness check passes, Create enables.
        form.nameError().shouldNot(exist);
        form.createButton().shouldBe(enabled);
    }
}
