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
import io.qameta.allure.Step;
import io.qameta.allure.Story;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import static com.codeborne.selenide.Condition.disabled;
import static com.codeborne.selenide.Condition.visible;

/**
 * EXAMPLE-113 US_7 "Change a user's password". One Chrome session per class; base provisions the unique
 * session admin, this class seeds two Agents (one whose password is changed, one for the mismatch check).
 */
@Epic("Settings")
@Feature("Users page — EXAMPLE-113 Change a user's password")
@Story("US_7 Change a user's password")
public class UserPasswordTest extends BaseUsersUiTest {

    private TestUser changeUser;
    private TestUser mismatchUser;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        changeUser = sessionFactory.create(Role.AGENT);
        mismatchUser = sessionFactory.create(Role.AGENT);
    }

    private UserProfileModalWindow openProfileOf(TestUser user) {
        return new UsersPage(driver).openByUrl().openProfileByEmail(user.getEmail());
    }

    @Step("Verify the user can authenticate with the new password via API")
    private void assertCanLogin(String email, String password) {
        // login() asserts statusCode(200) for these exact creds — a successful auth IS the oracle that
        // the new password works; a 200 is impossible without a token, so no separate token check needed.
        // The change-password commit can take a moment to propagate before the new credential authenticates,
        // so retry briefly: this waits out a transient post-change 401 (it is NOT a mask — after the bounded
        // window it rethrows, so a genuinely non-working password still fails the test).
        AssertionError last = null;
        for (int attempt = 0; attempt < 8; attempt++) {
            try {
                new AuthApiClient().login(email, password);
                return;
            } catch (AssertionError e) {
                last = e;
                com.codeborne.selenide.Selenide.sleep(1000);
            }
        }
        throw last;
    }

    @Test(description = "Admin sets a new password and the user can log in with it")
    @AllureId("26365")
    @Severity(SeverityLevel.BLOCKER)
    public void adminChangesPassword() {
        String newPassword = "NewPass123!";

        openProfileOf(changeUser)
                .clickChangePassword()
                .setNewPassword(newPassword)
                .setConfirmPassword(newPassword)
                .clickSave()
                .confirm();

        assertCanLogin(changeUser.getEmail(), newPassword);
    }

    @Test(description = "Mismatched confirmation is rejected")
    @AllureId("26366")
    @Severity(SeverityLevel.NORMAL)
    public void mismatchedPasswordRejected() {
        ChangePasswordModalWindow dialog = openProfileOf(mismatchUser)
                .clickChangePassword()
                .setNewPassword("NewPass123!")
                .setConfirmPassword("Different456!");

        dialog.mismatchMessage().shouldBe(visible);
        dialog.saveButton().shouldBe(disabled);
    }
}
