package io.example.qa.ui.users;

import io.example.qa.BaseUsersUiTest;
import io.example.qa.api.client.AuthApiClient;
import io.example.qa.data.Role;
import io.example.qa.factory.model.TestUser;
import io.example.qa.modalwindow.ChangePasswordModalWindow;
import io.example.qa.modalwindow.UserProfileModalWindow;
import io.example.qa.pages.UsersPage;
import io.qameta.allure.AllureId;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import static com.codeborne.selenide.Condition.exist;
import static com.codeborne.selenide.Condition.visible;

/**
 * EXAMPLE-113 US_7 — Cancel branches of the change-password flow (modal Cancel + confirmation Cancel).
 * One Chrome session per class; base provisions the unique session admin, this class seeds one Agent
 * (password never actually changed — both paths cancel).
 */
@Epic("Settings")
@Feature("Users page — EXAMPLE-113 Change a user's password")
@Story("US_7 Change a user's password — cancel flows")
public class ChangePasswordCancelTest extends BaseUsersUiTest {

    private TestUser user;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        user = sessionFactory.create(Role.AGENT);
    }

    private UserProfileModalWindow openProfile() {
        return new UsersPage(driver).openByUrl().openProfileByEmail(user.getEmail());
    }

    @Test(description = "Cancel on the change-password modal closes it and keeps the profile")
    @AllureId("26396")
    @Severity(SeverityLevel.NORMAL)
    public void modalCancelClosesModal() {
        UserProfileModalWindow profile = openProfile();
        ChangePasswordModalWindow dialog = profile.clickChangePassword();
        dialog.newPasswordInput().shouldBe(visible);

        dialog.clickCancel();

        dialog.newPasswordInput().shouldNot(exist);
        profile.title().shouldBe(visible);
    }

    @Test(description = "Cancel on the confirmation dismisses it without changing the password; "
            + "FE returns to the profile (spec AC_8.1 says change-password window — divergence)")
    @AllureId("26398")
    @Severity(SeverityLevel.NORMAL)
    public void confirmationCancelDismissesWithoutChange() {
        String newPassword = "NewPass123!";
        UserProfileModalWindow profile = openProfile();
        ChangePasswordModalWindow dialog = profile.clickChangePassword()
                .setNewPassword(newPassword)
                .setConfirmPassword(newPassword)
                .clickSave()
                .cancelConfirmation();

        dialog.newPasswordInput().shouldNot(exist);
        profile.title().shouldBe(visible);

        // Oracle: the ORIGINAL password still authenticates (Cancel did not change it). login() asserts
        // statusCode(200) for these creds, so a successful auth is the proof — no separate token check.
        new AuthApiClient().login(user.getEmail(), user.getPassword());
    }
}
