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

import static com.codeborne.selenide.CollectionCondition.allMatch;
import static com.codeborne.selenide.CollectionCondition.size;
import static com.codeborne.selenide.CollectionCondition.sizeGreaterThan;
import static com.codeborne.selenide.Condition.visible;

/**
 * EXAMPLE-100 US_6 "Filter the system users". One Chrome session per class; base provisions the unique
 * session admin, this class seeds one Agent. Central cleanup / retain-on-bug.
 */
@Epic("Settings")
@Feature("Users page — EXAMPLE-100 Filter the system users")
@Story("US_6 Filter the system users")
public class UsersFilterTest extends BaseUsersUiTest {

    private TestUser user;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        user = sessionFactory.create(Role.AGENT);
    }

    @Test(description = "Filter by Email returns the matching user; row matches GET /users")
    @AllureId("26352")
    @Severity(SeverityLevel.BLOCKER)
    public void filterByEmailReturnsMatch() {
        UsersPage users = new UsersPage(driver).openByUrl();
        users.clickFilters().setEmailFilter(user.getEmail()).clickApply();

        users.rows().shouldHave(sizeGreaterThan(0));
        // Full state of the seeded user as returned by GET /users (the complete UserResponse DTO).
        UserResponse api = sessionFactory.fetchByEmail(user.getEmail());
        UserAssertions.assertFreshUserMatches(api, user);
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(users.firstRowEmail(), api.getEmail(), "Email cell");
        softly.assertEquals(users.firstRowLastName(), api.getLastName(), "Last Name cell");
        softly.assertAll();
    }

    @Test(description = "Filter by Role returns only that role")
    @AllureId("26353")
    @Severity(SeverityLevel.NORMAL)
    public void filterByRoleReturnsOnlyThatRole() {
        UsersPage users = new UsersPage(driver).openByUrl();
        String agent = Role.AGENT.apiValue();
        users.clickFilters().selectRoleFilter(agent).clickApply();

        // Role-CELL anchored: every visible row's Role column equals the filtered role (case-insensitively),
        // so a row whose email/name/brand merely contains the role word cannot pass.
        users.roleCells().shouldHave(sizeGreaterThan(0))
                .shouldHave(allMatch("every row Role cell = " + agent,
                        e -> e.getText().trim().equalsIgnoreCase(agent)));
    }

    @Test(description = "No results message for a non-matching filter")
    @AllureId("26354")
    @Severity(SeverityLevel.NORMAL)
    public void noResultsForNonMatchingFilter() {
        UsersPage users = new UsersPage(driver).openByUrl();
        users.clickFilters().setEmailFilter("no-such-user-zzz@example.test").clickApply();

        users.noResults().shouldBe(visible);
        users.rows().shouldHave(size(0));
    }

    @Test(description = "Reset clears filters and restores the full list")
    @AllureId("26355")
    @Severity(SeverityLevel.NORMAL)
    public void resetRestoresFullList() {
        UsersPage users = new UsersPage(driver).openByUrl();
        // Capture a real page-1 row before filtering (pagination-robust: the seeded Agent may sit on a
        // later page of the full pre-prod list, but the first visible row is deterministic).
        String firstRowBefore = users.firstRowEmail();
        users.clickFilters().setEmailFilter("no-such-user-zzz@example.test").clickApply();
        users.rows().shouldHave(size(0));

        users.clickReset();

        // Keyed re-confirm: the SAME row present before filtering is back after Reset — proves Reset
        // restored the real data, not merely "some rows" by count.
        users.rowByEmail(firstRowBefore).shouldBe(visible);
    }
}
