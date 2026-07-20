package io.example.qa.ui.progressivedialer;

import io.example.qa.BaseUiTest;
import io.example.qa.LoginFlow;
import io.example.qa.data.Role;
import io.example.qa.factory.UserFactory;
import io.example.qa.factory.model.TestUser;
import io.example.qa.pages.ProgressiveDialerSettingsPage;
import io.qameta.allure.AllureId;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import org.testng.annotations.AfterClass;
import org.testng.annotations.Test;

import static com.codeborne.selenide.WebDriverConditions.urlContaining;

/**
 * EXAMPLE-2056 — access control on the Progressive Dialer settings page. Uses {@link BaseUiTest} (a fresh
 * Chrome per method) so each scenario controls its own authentication: Scenario 3 opens the page with NO
 * session (expects the login redirect), Scenario 2 opens it as an Agent that lacks the
 * {@code AccessSettings} permission (expects the access-denied redirect). Read-only — no settings are
 * mutated, so this class is parallel-safe alongside the rest of the feature.
 */
@Epic("Progressive Dialer")
@Feature("Progressive Dialer Settings")
@Story("[ProgressiveDialerV1] [Settings] EXAMPLE-2056 Error Handling")
public class ProgressiveDialerAccessTest extends BaseUiTest {

    private final UserFactory userFactory = new UserFactory();

    @AfterClass(alwaysRun = true)
    public void cleanup() {
        userFactory.cleanup();
    }

    @Test(description = "Unauthenticated request to the settings page redirects to the login page (Sc3)")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("25127")
    public void unauthenticatedRedirectsToLogin() {
        // No login performed: a fresh session opening the protected route is bounced to /login.
        new ProgressiveDialerSettingsPage(driver).open();
        driver.webdriver().shouldHave(urlContaining("/login"));
    }

    @Test(description = "A user without the Settings permission is denied access to the settings page (Sc2)")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("25128")
    public void noPermissionUserGetsAccessDenied() {
        TestUser agent = userFactory.create(Role.AGENT);
        LoginFlow.loginAndLand(driver, agent.getEmail(), agent.getPassword());

        new ProgressiveDialerSettingsPage(driver).open();
        driver.webdriver().shouldHave(urlContaining("/access-denied"));
    }
}
