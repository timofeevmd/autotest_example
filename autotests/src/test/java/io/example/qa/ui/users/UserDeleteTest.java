package io.example.qa.ui.users;

import io.example.qa.BaseUsersUiTest;
import io.example.qa.data.Role;
import io.example.qa.data.UiText;
import io.example.qa.factory.model.TestUser;
import io.example.qa.modalwindow.UserProfileModalWindow;
import io.example.qa.pages.AlertBanner;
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

import static com.codeborne.selenide.CollectionCondition.size;
import static com.codeborne.selenide.CollectionCondition.sizeGreaterThan;
import static com.codeborne.selenide.Condition.visible;

/**
 * EXAMPLE-99 US_5 "Delete a user profile". One Chrome session per class; base provisions the unique session
 * admin, this class seeds two Agents (one to delete, one to keep on Cancel).
 */
@Epic("Settings")
@Feature("Users page — EXAMPLE-99 Delete a user profile")
@Story("US_5 Delete a user profile")
public class UserDeleteTest extends BaseUsersUiTest {

    private TestUser deleteUser;
    private TestUser keepUser;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        deleteUser = sessionFactory.create(Role.AGENT);
        keepUser = sessionFactory.create(Role.AGENT);
    }

    private UserProfileModalWindow openProfileOf(UsersPage users, TestUser user) {
        users.clickFilters().setEmailFilter(user.getEmail()).clickApply();
        users.rows().shouldHave(sizeGreaterThan(0));
        return users.openFirstRow();
    }

    @Test(description = "Admin deletes a user — removed from the list")
    @AllureId("26363")
    @Severity(SeverityLevel.BLOCKER)
    public void adminDeletesUser() {
        UsersPage users = new UsersPage(driver).openByUrl();
        openProfileOf(users, deleteUser).clickDelete().confirmDelete();

        // Success banner auto-dismisses (~3s) → assert it right after confirm, before any re-filter.
        new AlertBanner(driver).shouldShowSuccess(UiText.USER_DELETED);

        users.clickFilters().setEmailFilter(deleteUser.getEmail()).clickApply();
        users.rows().shouldHave(size(0));
        users.noResults().shouldBe(visible);
        // Backend absence oracle: the user is gone from GET /users (not merely hidden by the filter).
        SoftAssert softly = new SoftAssert();
        softly.assertNull(sessionFactory.fetchByEmail(deleteUser.getEmail()), "deleted user gone from GET /users");
        softly.assertAll();
    }

    @Test(description = "Cancel keeps the user")
    @AllureId("26364")
    @Severity(SeverityLevel.MINOR)
    public void cancelKeepsUser() {
        UsersPage users = new UsersPage(driver).openByUrl();
        UserProfileModalWindow profile = openProfileOf(users, keepUser).clickDelete().cancelDelete();

        profile.title().shouldBe(visible);
        // Backend oracle: Cancel kept the user (still present in GET /users), not just the dialog open.
        SoftAssert softly = new SoftAssert();
        softly.assertNotNull(sessionFactory.fetchByEmail(keepUser.getEmail()), "cancelled user still present in GET /users");
        softly.assertAll();
    }
}
