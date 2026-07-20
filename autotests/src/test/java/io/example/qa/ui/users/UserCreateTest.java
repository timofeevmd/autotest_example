package io.example.qa.ui.users;

import io.example.qa.BaseUsersUiTest;
import io.example.qa.api.dto.response.UserResponse;
import io.example.qa.assertions.UserAssertions;
import io.example.qa.config.Config;
import io.example.qa.data.Role;
import io.example.qa.data.UiText;
import io.example.qa.modalwindow.AddUserModalWindow;
import io.example.qa.pages.AlertBanner;
import io.example.qa.pages.UsersPage;
import io.qameta.allure.AllureId;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import static com.codeborne.selenide.CollectionCondition.sizeGreaterThan;
import static com.codeborne.selenide.Condition.disabled;
import static com.codeborne.selenide.Condition.visible;

/**
 * EXAMPLE-96 US_2 "Create a user". One Chrome session per class (base logs in as the unique session admin).
 * Users are created through the UI; the created one is cleaned up via {@link #cleanupFeatureData()}
 * only on a green run (retained on failure for investigation).
 */
@Epic("Settings")
@Feature("Users page — EXAMPLE-96 Create a user")
@Story("US_2 Create a user")
public class UserCreateTest extends BaseUsersUiTest {

    private static final String PASSWORD = "Test1234!";
    private String createdEmail;

    @Test(description = "Admin creates a new user (happy path) — table row matches GET /users")
    @AllureId("26356")
    @Severity(SeverityLevel.BLOCKER)
    public void adminCreatesUser() {
        createdEmail = "qa-ui-create-" + System.currentTimeMillis() + "@example.test";
        UsersPage users = new UsersPage(driver).openByUrl();
        users.addUserButton().shouldBe(visible).click();

        new AddUserModalWindow(driver)
                .setFirstName("Auto")
                .setLastName("Created")
                .setEmail(createdEmail)
                .setPassword(PASSWORD)
                .selectRole(Role.AGENT.apiValue())
                .clickCreate()
                .confirmCreate();

        // Success banner (the AC's success message) shown right after creation, before navigating away.
        new AlertBanner(driver).shouldShowSuccess(UiText.USER_CREATED);

        users.clickFilters().setEmailFilter(createdEmail).clickApply();
        users.rows().shouldHave(sizeGreaterThan(0));

        // Full state of the created user as returned by GET /users (the complete UserResponse DTO).
        UserResponse api = sessionFactory.fetchByEmail(createdEmail);
        UserAssertions.assertFreshUserMatches(api, "Auto", "Created", createdEmail, Role.AGENT.apiValue());
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(users.firstRowUserId(), String.valueOf(api.getUserId()), "User ID cell");
        softly.assertEquals(users.firstRowFirstName(), api.getFirstName(), "First Name cell");
        softly.assertEquals(users.firstRowLastName(), api.getLastName(), "Last Name cell");
        softly.assertEquals(users.firstRowEmail(), api.getEmail(), "Email cell");
        softly.assertEquals(users.firstRowRole(), api.getRole(), "Role cell");
        softly.assertAll();
    }

    @Test(description = "Create button is disabled until required fields are valid")
    @AllureId("26357")
    @Severity(SeverityLevel.NORMAL)
    public void createButtonDisabledOnEmptyForm() {
        UsersPage users = new UsersPage(driver).openByUrl();
        users.addUserButton().shouldBe(visible).click();

        new AddUserModalWindow(driver).createButton().shouldBe(disabled);
    }

    @Test(description = "Duplicate email is rejected")
    @AllureId("26358")
    @Severity(SeverityLevel.BLOCKER)
    public void duplicateEmailRejected() {
        UsersPage users = new UsersPage(driver).openByUrl();
        users.addUserButton().shouldBe(visible).click();

        AddUserModalWindow dialog = new AddUserModalWindow(driver)
                .setFirstName("Dup")
                .setLastName("User")
                .setEmail(Config.adminEmail())
                .setPassword(PASSWORD)
                .selectRole(Role.AGENT.apiValue());

        dialog.emailExistsMessage().shouldBe(visible);
        dialog.createButton().shouldBe(disabled);
    }

    /** The UI-created user is not held by sessionFactory — remove it on green runs only. */
    @Override
    protected void cleanupFeatureData() {
        if (createdEmail != null) {
            sessionFactory.deleteByEmail(createdEmail);
        }
    }
}
