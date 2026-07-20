package io.example.qa.ui.users;

import io.example.qa.BaseUsersUiTest;
import io.example.qa.api.dto.response.UserResponse;
import io.example.qa.assertions.UserAssertions;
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

import static com.codeborne.selenide.CollectionCondition.sizeGreaterThan;
import static com.codeborne.selenide.Condition.exist;
import static com.codeborne.selenide.Condition.visible;

/**
 * EXAMPLE-98 US_4 "Edit a user profile". One Chrome session per class; base provisions the unique session
 * admin, this class seeds two Agents (one is mutated by the persisted-edit test, one for rejection).
 */
@Epic("Settings")
@Feature("Users page — EXAMPLE-98 Edit a user profile")
@Story("US_4 Edit a user profile")
public class UserEditTest extends BaseUsersUiTest {

    private TestUser editUser;
    private TestUser emptyUser;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        editUser = sessionFactory.create(Role.AGENT);
        emptyUser = sessionFactory.create(Role.AGENT);
    }

    private UserProfileModalWindow openProfileOf(TestUser user) {
        UsersPage users = new UsersPage(driver).openByUrl();
        users.clickFilters().setEmailFilter(user.getEmail()).clickApply();
        users.rows().shouldHave(sizeGreaterThan(0));
        return users.openFirstRow();
    }

    @Test(description = "Admin edits the first name; UI reflects the persisted GET /users/{id} value")
    @AllureId("26361")
    @Severity(SeverityLevel.BLOCKER)
    public void adminEditsFirstName() {
        String newFirstName = "Edited" + (System.currentTimeMillis() % 100000);

        UserProfileModalWindow profile = openProfileOf(editUser);
        profile.clickEdit().setFirstName(newFirstName).clickSave().confirmSave();
        profile.title().shouldNot(exist); // the profile dialog closes on success

        // Full state after edit: the First Name changed; everything else is unchanged.
        UserResponse api = sessionFactory.fetch(editUser.getUserId());
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(api.getUserId(), (Integer) editUser.getUserId(), "userId unchanged");
        softly.assertEquals(api.getFirstName(), newFirstName, "firstName changed");
        softly.assertEquals(api.getLastName(), editUser.getLastName(), "lastName unchanged");
        softly.assertEquals(api.getEmail(), editUser.getEmail(), "email unchanged");
        softly.assertEquals(api.getRole(), editUser.getRole().apiValue(), "role unchanged");
        // Audit fields are real ISO-8601 timestamps and ordered (createdAt <= updatedAt) — a stronger
        // oracle than "not blank": catches a malformed/swapped audit field after the edit.
        UserAssertions.assertTimestamps(api.getCreatedAt(), api.getUpdatedAt());

        UserProfileModalWindow reopened = openProfileOf(editUser);
        softly.assertEquals(reopened.firstNameValue(), api.getFirstName(), "UI First Name vs API");
        softly.assertAll();
    }

    @Test(description = "Empty First Name is rejected on edit")
    @AllureId("26362")
    @Severity(SeverityLevel.NORMAL)
    public void emptyFirstNameRejected() {
        UserProfileModalWindow profile = openProfileOf(emptyUser);
        profile.clickEdit().clearFirstName().clickSave();

        // FE surfaced the rejection (mandatory-field message) ...
        profile.mandatoryMessage().shouldBe(visible);
        // ... and the backend value is unchanged.
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(sessionFactory.fetch(emptyUser.getUserId()).getFirstName(), emptyUser.getFirstName(),
                "backend firstName unchanged");
        softly.assertAll();
    }
}
