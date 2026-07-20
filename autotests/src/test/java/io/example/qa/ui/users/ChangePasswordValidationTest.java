package io.example.qa.ui.users;

import io.example.qa.BaseUsersUiTest;
import io.example.qa.data.Role;
import io.example.qa.factory.model.TestUser;
import io.example.qa.modalwindow.ChangePasswordModalWindow;
import io.example.qa.pages.UsersPage;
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

import static com.codeborne.selenide.CollectionCondition.sizeGreaterThan;
import static com.codeborne.selenide.Condition.disabled;
import static com.codeborne.selenide.Condition.exist;
import static com.codeborne.selenide.Condition.text;

/**
 * EXAMPLE-113 US_7 — password-policy validation of the Change-password modal (AC_5). Messages asserted
 * verbatim against the app Zod schema (changePasswordSchema). One Chrome session per class;
 * base provisions the unique session admin, this class seeds one Agent.
 */
@Epic("Settings")
@Feature("Users page — EXAMPLE-113 Change a user's password")
@Story("US_7 Change a user's password — field validation")
public class ChangePasswordValidationTest extends BaseUsersUiTest {

    private TestUser user;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        user = sessionFactory.create(Role.AGENT);
    }

    private ChangePasswordModalWindow openChangePassword() {
        UsersPage users = new UsersPage(driver).openByUrl();
        users.clickFilters().setEmailFilter(user.getEmail()).clickApply();
        users.rows().shouldHave(sizeGreaterThan(0));
        return users.openFirstRow().clickChangePassword();
    }

    @DataProvider(name = "weakPasswords")
    public static Object[][] weakPasswords() {
        return new Object[][]{
                {"Ab1!", "Too short"},
                {"Abc 1!def", "Spaces are not allowed"},
                {"Abcdefg!", "At least 1 digit"},
                {"abcdefg1!", "At least 1 upper case letter"},
                {"ABCDEFG1!", "At least 1 lower case letter"},
                {"Abcdefg1", "At least 1 special character"},
        };
    }

    @Test(dataProvider = "weakPasswords",
            description = "Change-password modal rejects a password that violates a complexity rule")
    @AllureId("26382")
    @Severity(SeverityLevel.CRITICAL)
    public void passwordPolicyRejected(String password, String expectedMessage) {
        Allure.parameter("password", password);
        Allure.parameter("expected", expectedMessage);

        ChangePasswordModalWindow dialog = openChangePassword()
                .setNewPassword(password)
                .setConfirmPassword(password);

        dialog.newPasswordError().shouldHave(text(expectedMessage));
        dialog.saveButton().shouldBe(disabled);
    }

    @Test(description = "Change-password modal accepts a password that meets every rule (boundary = 8)")
    @AllureId("26384")
    @Severity(SeverityLevel.NORMAL)
    public void passwordBoundaryValidAccepted() {
        ChangePasswordModalWindow dialog = openChangePassword()
                .setNewPassword("Abcdef1!")
                .setConfirmPassword("Abcdef1!");

        dialog.newPasswordError().shouldNot(exist);
        dialog.saveButton().shouldNotBe(disabled);
    }
}
