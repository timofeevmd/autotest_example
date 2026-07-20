package io.example.qa.ui.users;

import io.example.qa.BaseUsersUiTest;
import io.example.qa.data.Role;
import io.example.qa.factory.model.TestUser;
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
import org.testng.asserts.SoftAssert;

import static com.codeborne.selenide.Condition.disabled;
import static com.codeborne.selenide.Condition.visible;

/**
 * EXAMPLE-98 US_4 — Cancel branches of the edit flow (edit-mode Cancel + Save-Changes confirmation Cancel).
 * One Chrome session per class; base provisions the unique session admin, this class seeds one Agent
 * (never actually modified — both paths cancel).
 */
@Epic("Settings")
@Feature("Users page — EXAMPLE-98 Edit a user profile")
@Story("US_4 Edit a user profile — cancel flows")
public class UserEditCancelTest extends BaseUsersUiTest {

    private TestUser user;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        user = sessionFactory.create(Role.AGENT);
    }

    private UserProfileModalWindow openProfile() {
        return new UsersPage(driver).openByUrl().openProfileByEmail(user.getEmail());
    }

    @Test(description = "Cancel in edit mode reverts the change and exits editing")
    @AllureId("26392")
    @Severity(SeverityLevel.NORMAL)
    public void editCancelButtonReverts() {
        UserProfileModalWindow profile = openProfile();
        profile.clickEdit().setFirstName("ShouldNotStick").cancelEdit();

        profile.firstNameInput().shouldBe(disabled);
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(profile.firstNameValue(), user.getFirstName(), "UI first name reverted");
        softly.assertEquals(sessionFactory.fetch(user.getUserId()).getFirstName(), user.getFirstName(), "API first name not persisted");
        softly.assertAll();
    }

    @Test(description = "Cancel on the Save Changes confirmation keeps the profile, no persistence (AC_8.1)")
    @AllureId("26394")
    @Severity(SeverityLevel.NORMAL)
    public void editConfirmationCancelKeepsProfile() {
        UserProfileModalWindow profile = openProfile();
        profile.clickEdit().setFirstName("ShouldNotStick").clickSave().cancelSaveConfirmation();

        profile.title().shouldBe(visible);
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(sessionFactory.fetch(user.getUserId()).getFirstName(), user.getFirstName(), "API first name not persisted");
        softly.assertAll();
    }
}
