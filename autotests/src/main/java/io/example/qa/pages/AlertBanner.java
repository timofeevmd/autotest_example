package io.example.qa.pages;

import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.SelenideElement;
import io.example.qa.core.BasePage;
import io.qameta.allure.Step;
import org.openqa.selenium.support.FindBy;

import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Condition.visible;

/**
 * The global success/error banner app shows after an action (a custom Zustand alert rendered as
 * a MUI {@code Alert}, auto-dismissed after ~3s). Verifying it complements the API oracle: the oracle
 * proves the data changed, the banner proves the USER was told it succeeded (the success-message AC).
 * <p>
 * Because the banner auto-dismisses, assert it RIGHT after the action that raises it (before any
 * navigation). One element, assertions live in the test.
 */
public class AlertBanner extends BasePage<AlertBanner> {

    @FindBy(xpath = "//div[contains(@class,'MuiAlert-standardSuccess')]")
    private SelenideElement successBanner;

    public AlertBanner(SelenideDriver driver) {
        super(driver);
    }

    public SelenideElement success() {
        return successBanner;
    }

    /** Wait for the success banner and assert it contains {@code messageFragment} (a stable copy fragment). */
    @Step("Verify the success banner shows {messageFragment}")
    public AlertBanner shouldShowSuccess(String messageFragment) {
        successBanner.shouldBe(visible).shouldHave(text(messageFragment));
        return this;
    }
}
