package io.example.qa.ui.login;

import io.example.qa.BaseUiTest;
import io.example.qa.data.Role;
import io.example.qa.factory.model.TestUser;
import io.example.qa.factory.UserFactory;
import io.example.qa.pages.CustomersPage;
import io.example.qa.pages.LoginPage;
import io.qameta.allure.Allure;
import io.qameta.allure.AllureId;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import org.testng.annotations.AfterClass;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Condition.visible;
import static com.codeborne.selenide.WebDriverConditions.urlContaining;

/**
 * Provisions real Example users (Admin / Manager / Agent) through the API via {@link UserFactory},
 * feeds them into the data-driven test as test users, logs each one in through the UI, and deletes
 * them afterwards. Fresh Manager/Agent users own no customers yet, so the oracle is "authenticated
 * and the Customers page is open" (URL + title) rather than asserting table data.
 */
@Epic("Authentication")
@Feature("Login with API-provisioned users")
public class CreatedUserLoginTest extends BaseUiTest {

    private static final UserFactory USERS = new UserFactory();

    @DataProvider(name = "provisionedUsers")
    public static Object[][] provisionedUsers() {
        return new Object[][]{
                {USERS.create(Role.ADMIN)},
                {USERS.create(Role.MANAGER)},
                {USERS.create(Role.AGENT)},
        };
    }

    @Test(
            dataProvider = "provisionedUsers",
            description = "An API-provisioned user of each role can log in and reach the Customers page"
    )
    @Story("Login with API-provisioned user")
    @AllureId("26522")
    @Severity(SeverityLevel.CRITICAL)
    public void provisionedUserCanLogIn(TestUser user) {
        Allure.parameter("role", user.getRole().name());
        Allure.parameter("email", user.getEmail());

        // Act: log in through the UI with the provisioned credentials.
        CustomersPage customersPage = new LoginPage(driver)
                .openPage()
                .loginAs(user.getEmail(), user.getPassword());

        // === Assert: the provisioned user is authenticated on the Customers page ===
        driver.webdriver().shouldHave(urlContaining("/customers"));
        customersPage.title().shouldBe(visible).shouldHave(text("Customers"));
    }

    @AfterClass(alwaysRun = true)
    public void cleanUpProvisionedUsers() {
        USERS.cleanup();
    }
}
