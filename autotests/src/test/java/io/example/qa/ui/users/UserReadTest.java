package io.example.qa.ui.users;

import io.example.qa.BaseUsersUiTest;
import io.example.qa.api.dto.response.UserResponse;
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
 * EXAMPLE-97 US_3 "Read a user profile". One Chrome session per class; base provisions the unique session
 * admin, this class seeds an Agent and a Manager via {@link #sessionFactory}. Central cleanup / retain-on-bug.
 */
@Epic("Settings")
@Feature("Users page — EXAMPLE-97 Read a user profile")
@Story("US_3 Read a user profile")
public class UserReadTest extends BaseUsersUiTest {

    private TestUser agent;
    private TestUser manager;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        agent = sessionFactory.create(Role.AGENT);
        manager = sessionFactory.create(Role.MANAGER);
    }

    @Test(description = "Admin opens a user profile (fields read-only)")
    @AllureId("26359")
    @Severity(SeverityLevel.BLOCKER)
    public void adminOpensReadOnlyProfile() {
        UserProfileModalWindow profile = new UsersPage(driver).openByUrl().openProfileByEmail(agent.getEmail());

        profile.title().shouldBe(visible);
        profile.firstNameInput().shouldBe(disabled);
    }

    @Test(description = "Profile fields match the entity returned by GET /users/{id}")
    @AllureId("26360")
    @Severity(SeverityLevel.NORMAL)
    public void profileShowsCorrectData() {
        UserProfileModalWindow profile = new UsersPage(driver).openByUrl().openProfileByEmail(manager.getEmail());

        UserResponse api = sessionFactory.fetch(manager.getUserId());
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(profile.firstNameValue(), api.getFirstName(), "First Name");
        softly.assertEquals(profile.lastNameValue(), api.getLastName(), "Last Name");
        softly.assertEquals(profile.emailValue(), api.getEmail(), "Email");
        softly.assertAll();
    }
}
