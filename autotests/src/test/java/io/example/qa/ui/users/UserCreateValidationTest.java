package io.example.qa.ui.users;

import io.example.qa.BaseUsersUiTest;
import io.example.qa.modalwindow.AddUserModalWindow;
import io.example.qa.pages.UsersPage;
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
import static com.codeborne.selenide.Condition.exist;
import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Condition.visible;

/**
 * EXAMPLE-96 US_2 — field-level validation of the Create-user form (the AC_4 "Frontend validates the
 * entered text" branch + the Components validation table). Messages are asserted verbatim against
 * the app Zod schema (createUserSchema) — the source of truth, not the story copy.
 * <p>
 * No user is ever submitted (the form stays open on invalid input), so no cleanup is needed.
 */
@Epic("Settings")
@Feature("Users page — EXAMPLE-96 Create a user")
@Story("US_2 Create a user — field validation")
public class UserCreateValidationTest extends BaseUsersUiTest {

    private static final String VALID_64 = "a".repeat(64);
    private static final String OVER_65 = "a".repeat(65);

    private AddUserModalWindow openCreateForm() {
        new UsersPage(driver).openByUrl().addUserButton().shouldBe(visible).click();
        return new AddUserModalWindow(driver);
    }

    // ---------- Password policy (BVA + EP on the complexity rules) ----------

    @DataProvider(name = "weakPasswords")
    public static Object[][] weakPasswords() {
        return new Object[][]{
                {"Ab1!", "Too short"},                          // < 8 symbols
                {"Abc 1!def", "Spaces are not allowed"},        // whitespace
                {"Abcdefg!", "At least 1 digit"},               // no digit
                {"abcdefg1!", "At least 1 upper case letter"},  // no upper
                {"ABCDEFG1!", "At least 1 lower case letter"},  // no lower
                {"Abcdefg1", "At least 1 special character"},   // no special
        };
    }

    @Test(dataProvider = "weakPasswords",
            description = "Create form rejects a password that violates a complexity rule")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("26368")
    public void passwordPolicyRejected(String password, String expectedMessage) {
        Allure.parameter("password", password);
        Allure.parameter("expected", expectedMessage);

        AddUserModalWindow form = openCreateForm().setPassword(password);

        // === Assert: the exact policy message is shown and Create stays disabled ===
        form.passwordError().shouldBe(visible).shouldHave(text(expectedMessage));
        form.createButton().shouldBe(disabled);
    }

    @Test(description = "Create form accepts a password that meets every rule (min-length boundary = 8)")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26370")
    public void passwordBoundaryValidAccepted() {
        AddUserModalWindow form = openCreateForm().setPassword("Abcdef1!"); // exactly 8, all classes

        // === Assert: no password error is shown ===
        form.passwordError().shouldNot(exist);
    }

    // ---------- Email format ----------

    @DataProvider(name = "invalidEmails")
    public static Object[][] invalidEmails() {
        return new Object[][]{
                {"plainaddress"},        // no @
                {"user@domain"},         // no TLD
                {"@example.com"},        // empty local part
                {"user @example.com"},   // space in local part
                {"user@exa mple.com"},   // space in domain
        };
    }

    @Test(dataProvider = "invalidEmails",
            description = "Create form rejects a malformed email")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("26372")
    public void emailFormatRejected(String email) {
        Allure.parameter("email", email);

        AddUserModalWindow form = openCreateForm().setEmail(email);

        // === Assert: the format message is shown and Create stays disabled ===
        form.emailError().shouldBe(visible).shouldHave(text("Please enter a valid email."));
        form.createButton().shouldBe(disabled);
    }

    // ---------- First Name length boundary (max 64) ----------

    @DataProvider(name = "firstNameLength")
    public static Object[][] firstNameLength() {
        return new Object[][]{
                {VALID_64, null},      // max-length boundary — valid
                {OVER_65, "Too long"}, // over max
        };
    }

    @Test(dataProvider = "firstNameLength",
            description = "Create form validates the First Name max length (64)")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26374")
    public void firstNameLengthValidated(String value, String expectedMessage) {
        Allure.parameter("length", String.valueOf(value.length()));
        Allure.parameter("expected", expectedMessage == null ? "(valid)" : expectedMessage);

        AddUserModalWindow form = openCreateForm().setFirstName(value);

        if (expectedMessage == null) {
            form.firstNameError().shouldNot(exist);
        } else {
            form.firstNameError().shouldBe(visible).shouldHave(text(expectedMessage));
        }
    }

    @Test(description = "Create form flags an emptied mandatory First Name")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26376")
    public void firstNameMandatory() {
        // Type one char then delete it so the onChange validation sees an empty mandatory field.
        AddUserModalWindow form = openCreateForm().setFirstName("a").backspaceFirstName();

        form.firstNameError().shouldBe(visible).shouldHave(text("The field is mandatory"));
        form.createButton().shouldBe(disabled);
    }

    // ---------- Last Name length boundary (optional + max 64) ----------

    @DataProvider(name = "lastNameLength")
    public static Object[][] lastNameLength() {
        return new Object[][]{
                {VALID_64, null},      // max-length boundary — valid
                {OVER_65, "Too long"}, // over max
        };
    }

    @Test(dataProvider = "lastNameLength",
            description = "Create form validates the Last Name max length (64, optional field)")
    @Severity(SeverityLevel.MINOR)
    @AllureId("26378")
    public void lastNameLengthValidated(String value, String expectedMessage) {
        Allure.parameter("length", String.valueOf(value.length()));
        Allure.parameter("expected", expectedMessage == null ? "(valid)" : expectedMessage);

        AddUserModalWindow form = openCreateForm().setLastName(value);

        if (expectedMessage == null) {
            form.lastNameError().shouldNot(exist);
        } else {
            form.lastNameError().shouldBe(visible).shouldHave(text(expectedMessage));
        }
    }

    @Test(description = "Create form accepts an empty Last Name (optional)")
    @Severity(SeverityLevel.MINOR)
    @AllureId("26380")
    public void lastNameOptionalEmptyValid() {
        // Type one char then delete it — an emptied optional field must NOT raise a validation error.
        AddUserModalWindow form = openCreateForm().setLastName("a").backspaceLastName();

        form.lastNameError().shouldNot(exist);
    }
}
