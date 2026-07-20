package io.example.qa;

import com.codeborne.selenide.SelenideDriver;
import io.example.qa.pages.LoginPage;

import java.util.logging.Logger;

import static com.codeborne.selenide.WebDriverConditions.urlContaining;

/**
 * Resilient UI login. Retries the full open-{@code /login} → submit → land-on-{@code /customers} flow a
 * few times so a TRANSIENT page-load flake (the React bundle rendering slowly while several headless
 * Chromes start at once under parallel/CI load) does NOT fail the caller.
 * <p>
 * This matters most in a {@code @BeforeClass} (e.g. {@code BaseFeatureUiTest.startSession}): TestNG does
 * NOT run {@code RetryAnalyzer} on configuration methods, so a single login blip there fails the
 * {@code @BeforeClass} and TestNG then SKIPS every {@code @Test} in the class (the CI "tests skipped"
 * symptom). Putting the retry here converts that flake into at most a slower-but-successful login, and
 * only a genuinely broken login (all attempts fail) surfaces as an error.
 */
public final class LoginFlow {

    private static final Logger LOG = Logger.getLogger(LoginFlow.class.getName());
    private static final int ATTEMPTS = 3;

    private LoginFlow() {
    }

    /** Log in via the UI and wait for the post-login landing ({@code /customers}); retry on transient flake. */
    public static void loginAndLand(SelenideDriver driver, String email, String password) {
        Throwable last = null;
        for (int attempt = 1; attempt <= ATTEMPTS; attempt++) {
            try {
                new LoginPage(driver).openPage().loginAs(email, password);
                driver.webdriver().shouldHave(urlContaining("/customers"));
                return;
            } catch (Throwable t) {
                last = t;
                LOG.warning("[login] attempt " + attempt + "/" + ATTEMPTS + " for " + email
                        + " failed: " + t.getMessage());
                try {
                    driver.clearCookies(); // drop any half-set session before re-opening /login
                } catch (RuntimeException ignore) {
                    // best-effort reset; the next open() is what actually re-establishes the page
                }
            }
        }
        throw new IllegalStateException("UI login failed after " + ATTEMPTS + " attempts for " + email, last);
    }
}
