package io.example.qa.ui.users;

import io.example.qa.BaseUsersUiTest;
import io.example.qa.data.Role;
import io.example.qa.factory.model.TestUser;
import io.example.qa.pages.UsersPage;
import io.qameta.allure.AllureId;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import org.testng.annotations.Test;

import static com.codeborne.selenide.Condition.exist;

/**
 * EXAMPLE-95 US_1 — role restriction on the Users page. Its session logs in as a UNIQUE Agent (not the
 * Admin the rest of the feature uses), so it runs safely in parallel with the other classes.
 */
@Epic("Settings")
@Feature("Users page — EXAMPLE-95 Get all system users")
@Story("US_1 Get all system users — access control")
public class UsersAccessTest extends BaseUsersUiTest {

    /** This class's Chrome session authenticates as a unique Agent. */
    @Override
    protected TestUser createSessionUser() {
        return sessionFactory.create(Role.AGENT);
    }

    @Test(description = "Non-admin (Agent) cannot access the Users page")
    @AllureId("26351")
    @Severity(SeverityLevel.BLOCKER)
    public void agentCannotAccessUsersPage() {
        UsersPage users = new UsersPage(driver).openByUrl();

        // === Assert: access is denied — the Users list is NOT shown ===
        users.title().shouldNot(exist);
    }
}
