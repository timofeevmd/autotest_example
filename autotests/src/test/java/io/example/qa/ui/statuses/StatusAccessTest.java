package io.example.qa.ui.statuses;

import io.example.qa.BaseStatusesUiTest;
import io.example.qa.data.Role;
import io.example.qa.factory.model.TestUser;
import io.example.qa.pages.StatusesPage;
import io.qameta.allure.AllureId;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import org.testng.annotations.Test;

import static com.codeborne.selenide.Condition.exist;
import static com.codeborne.selenide.WebDriverConditions.urlContaining;

/**
 * EXAMPLE-390 AC_1 — role restriction on the Statuses page ("has the Admin role"). The /statuses route
 * is guarded by the AccessSettings permission; an Agent is redirected to /access-denied. This class
 * logs in as a UNIQUE Agent, so it runs safely in parallel with the Admin classes.
 */
@Epic("Settings")
@Feature("Statuses page — EXAMPLE-390 Status management")
@Story("AC_1 View dialer statuses — access control")
public class StatusAccessTest extends BaseStatusesUiTest {

    @Override
    protected TestUser createSessionUser() {
        return sessionFactory.create(Role.AGENT);
    }

    @Test(description = "Non-admin (Agent) cannot access the Statuses page")
    @Severity(SeverityLevel.BLOCKER)
    @AllureId("26470")
    public void agentCannotAccessStatusesPage() {
        StatusesPage statuses = new StatusesPage(driver).openByUrl();

        // === Assert: access is denied — the Agent is redirected to /access-denied ===
        driver.webdriver().shouldHave(urlContaining("/access-denied"));
        statuses.title().shouldNot(exist);
    }
}
