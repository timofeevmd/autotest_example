package io.example.qa.pages;

import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.SelenideElement;
import io.example.qa.core.BasePage;
import io.qameta.allure.Step;
import org.openqa.selenium.support.FindBy;

import static com.codeborne.selenide.Condition.enabled;
import static com.codeborne.selenide.Condition.visible;

/**
 * Login screen of app.
 * <p>
 * Locator policy (project standard): XPath only, declared via {@code @FindBy} on fields —
 * never an inline {@code $x()} lookup. Anchored on stable attributes (@name / @type) and on
 * text via normalize-space(). Elements are wired to the single injected driver by PageFactory.
 */
public class LoginPage extends BasePage<LoginPage> {

    @FindBy(xpath = "//input[@name='email']")
    private SelenideElement emailInput;

    @FindBy(xpath = "//input[@name='password']")
    private SelenideElement passwordInput;

    @FindBy(xpath = "//button[@type='submit'][normalize-space()='Login']")
    private SelenideElement loginButton;

    public LoginPage(SelenideDriver driver) {
        super(driver);
    }

    @Step("Open the login page")
    public LoginPage openPage() {
        driver.open("/example");
        emailInput.shouldBe(visible);
        return this;
    }

    @Step("Log in as {email}")
    public CustomersPage loginAs(String email, String password) {
        emailInput.setValue(email);
        passwordInput.setValue(password);
        // The submit button stays disabled until react-hook-form / Zod marks the form valid.
        loginButton.shouldBe(enabled).click();
        // After login the index route redirects to /example.
        return new CustomersPage(driver);
    }
}
