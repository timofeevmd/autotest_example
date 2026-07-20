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

import static com.codeborne.selenide.CollectionCondition.sizeGreaterThan;
import static com.codeborne.selenide.Condition.exist;
import static com.codeborne.selenide.Condition.visible;

/**
 * EXAMPLE-97 US_3 — the Close button dismisses the profile and returns to the users table (AC_5.2.2/3).
 * One Chrome session per class; base provisions the unique session admin, this class seeds one Agent.
 */
@Epic("Settings")
@Feature("Users page — EXAMPLE-97 Read a user profile")
@Story("US_3 Read a user profile — close flow")
public class UserProfileCloseTest extends BaseUsersUiTest {

    private TestUser user;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        user = sessionFactory.create(Role.AGENT);
    }

    @Test(description = "Close (X) dismisses the profile and shows the users table")
    @AllureId("26390")
    @Severity(SeverityLevel.NORMAL)
    public void closeButtonClosesProfile() {
        UsersPage users = new UsersPage(driver).openByUrl();
        users.clickFilters().setEmailFilter(user.getEmail()).clickApply();
        users.rows().shouldHave(sizeGreaterThan(0));

        UserProfileModalWindow profile = users.openFirstRow();
        profile.title().shouldBe(visible);

        profile.clickClose();

        profile.title().shouldNot(exist);
        users.table().shouldBe(visible);
    }
}
