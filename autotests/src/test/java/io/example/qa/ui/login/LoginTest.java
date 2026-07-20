package io.example.qa.ui.login;

import io.example.qa.BaseUiTest;
import io.example.qa.data.CredentialsProvider;
import io.example.qa.data.Role;
import io.example.qa.pages.CustomersPage;
import io.example.qa.pages.LoginPage;
import io.qameta.allure.Allure;
import io.qameta.allure.AllureId;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import org.testng.annotations.Test;

import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Condition.visible;
import static com.codeborne.selenide.WebDriverConditions.urlContaining;

@Epic("Authentication")
@Feature("Login")
public class LoginTest extends BaseUiTest {

    @Test(
            dataProvider = "roleCredentials",
            dataProviderClass = CredentialsProvider.class,
            description = "A user with valid credentials logs in and lands on the Customers page with current data"
    )
    @Story("Valid login by role")
    @AllureId("26520")
    @Severity(SeverityLevel.BLOCKER)
    public void userWithValidCredentialsCanLogIn(Role role, String email, String password) {
        Allure.parameter("role", role.name());

        // Act: log in; the chain lands on the Customers page.
        CustomersPage customersPage = new LoginPage(driver)
                .openPage()
                .loginAs(email, password);

        // === Assert: the Customers page is open and shows current data ===
        driver.webdriver().shouldHave(urlContaining("/customers"));
        customersPage.title().shouldBe(visible).shouldHave(text("Customers"));
        customersPage.table().shouldBe(visible);
    }
}
