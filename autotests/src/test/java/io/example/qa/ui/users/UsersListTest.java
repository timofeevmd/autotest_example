package io.example.qa.ui.users;

import io.example.qa.BaseUsersUiTest;
import io.example.qa.api.dto.response.UserResponse;
import io.example.qa.assertions.UserAssertions;
import io.example.qa.data.Role;
import io.example.qa.factory.model.TestUser;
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

import java.util.List;

import static com.codeborne.selenide.CollectionCondition.sizeGreaterThan;
import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Condition.visible;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * EXAMPLE-95 US_1 "Get all system users" — Settings → Users list page. One Chrome session per class;
 * the base provisions the unique session admin, this class seeds one Agent. Cleanup (or retain-on-bug)
 * is handled centrally by the base.
 */
@Epic("Settings")
@Feature("Users page — EXAMPLE-95 Get all system users")
@Story("US_1 Get all system users")
public class UsersListTest extends BaseUsersUiTest {

    private static final List<String> EXPECTED_COLUMNS =
            List.of("User ID", "First Name", "Last Name", "Email", "Role", "Brand");

    private TestUser user;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        user = sessionFactory.create(Role.AGENT);
    }

    @Test(description = "Admin views the Users list (happy path, via Settings navigation)")
    @AllureId("3332")
    @Severity(SeverityLevel.BLOCKER)
    public void adminViewsUsersList() {
        UsersPage users = new UsersPage(driver).clickSettingsMenu().clickUsersNavLink();

        users.title().shouldBe(visible).shouldHave(text("Users"));
        users.table().shouldBe(visible);
        users.rows().shouldHave(sizeGreaterThan(0));
    }

    @Test(description = "Users table renders all required columns")
    @AllureId("26348")
    @Severity(SeverityLevel.NORMAL)
    public void usersTableRendersAllColumns() {
        UsersPage users = new UsersPage(driver).openByUrl();
        // Wait for the grid to render before snapshotting the header texts (texts() does not auto-wait).
        users.table().shouldBe(visible);
        users.rows().shouldHave(sizeGreaterThan(0));

        assertThat(users.columnHeaders().texts())
                .as("Users table column headers")
                .contains(EXPECTED_COLUMNS.toArray(new String[0]));
    }

    @Test(description = "A newly created user appears in the list; row matches GET /users")
    @AllureId("26349")
    @Severity(SeverityLevel.CRITICAL)
    public void provisionedUserAppearsInList() {
        UsersPage users = new UsersPage(driver).openByUrl();
        users.clickFilters().setEmailFilter(user.getEmail()).clickApply();
        users.rows().shouldHave(sizeGreaterThan(0));

        // Full state of the seeded user as returned by GET /users (the complete UserResponse DTO).
        UserResponse api = sessionFactory.fetchByEmail(user.getEmail());
        UserAssertions.assertFreshUserMatches(api, user);
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(users.firstRowEmail(), api.getEmail(), "Email cell");
        softly.assertEquals(users.firstRowFirstName(), api.getFirstName(), "First Name cell");
        softly.assertEquals(users.firstRowLastName(), api.getLastName(), "Last Name cell");
        softly.assertAll();
    }

    @Test(description = "Sub-header shows Title, Filter and Add User controls")
    @AllureId("26350")
    @Severity(SeverityLevel.MINOR)
    public void subHeaderShowsControls() {
        UsersPage users = new UsersPage(driver).openByUrl();

        users.title().shouldBe(visible).shouldHave(text("Users"));
        users.filtersButton().shouldBe(visible);
        users.addUserButton().shouldBe(visible);
    }
}
