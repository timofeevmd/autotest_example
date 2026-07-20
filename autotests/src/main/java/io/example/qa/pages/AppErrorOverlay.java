package io.example.qa.pages;

import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.SelenideDriver;
import io.example.qa.core.BasePage;
import io.qameta.allure.Step;
import org.openqa.selenium.support.FindBy;

import static com.codeborne.selenide.Condition.visible;

/**
 * The global full-page error overlay rendered by app's {@code Root} ON TOP of a hidden Outlet:
 * {@code NotFound} ("404. Page not found!") when an API call whose URL equals the current path returns
 * 400, and {@code ServerError} ("500. Internal server error.") on a 5xx GET. The heading is a
 * {@code MuiTypography-h3}; the underlying page (hidden via {@code display:none}) may carry its own h3,
 * so the VISIBLE heading is selected from the collection and its text EXTRACTED for the assertion.
 */
public class AppErrorOverlay extends BasePage<AppErrorOverlay> {

    @FindBy(xpath = "//*[contains(concat(' ',normalize-space(@class),' '),' MuiTypography-h3 ')]")
    private ElementsCollection headings;

    public AppErrorOverlay(SelenideDriver driver) {
        super(driver);
    }

    /** Text of the visible overlay heading (the underlying page's h3, if any, is hidden). */
    @Step("Read the error-overlay heading")
    public String visibleHeadingText() {
        return headings.filterBy(visible).first().shouldBe(visible).text().trim();
    }
}
