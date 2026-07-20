package io.example.qa;

import com.codeborne.selenide.SelenideConfig;
import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.logevents.SelenideLogger;
import io.example.qa.config.Config;
import io.example.qa.core.DriverOwner;
import io.qameta.allure.selenide.AllureSelenide;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.BeforeMethod;

import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Base class for UI tests. Owns the lifecycle of a SINGLE {@link SelenideDriver} instance per test
 * method: it is created in {@link #setUpDriver()}, exposed to the test (which hands it to the first
 * Page Object), and disposed in {@link #tearDownDriver()}. Page Objects pass this same instance down
 * the whole chain — no global/static driver is used.
 */
public abstract class BaseUiTest implements DriverOwner {

    // Strong references so the JVM does not GC these loggers and reset their level (JUL pitfall).
    private static final Logger DEVTOOLS_LOG = Logger.getLogger("org.openqa.selenium.devtools");
    private static final Logger CHROMIUM_LOG = Logger.getLogger("org.openqa.selenium.chromium");

    static {
        // Silence Selenium's CDP/DevTools version-mismatch WARNINGs. Chrome ships ahead of the CDP
        // bundled in Selenium; the nearest match is used and CDP is not exercised by these tests.
        DEVTOOLS_LOG.setLevel(Level.SEVERE);
        CHROMIUM_LOG.setLevel(Level.SEVERE);
    }

    protected SelenideDriver driver;

    @BeforeClass(alwaysRun = true)
    public void setUpReporting() {
        SelenideLogger.addListener("AllureSelenide",
                new AllureSelenide().screenshots(true).savePageSource(true));
    }

    @BeforeMethod(alwaysRun = true)
    public void setUpDriver() {
        SelenideConfig config = new SelenideConfig()
                .browser(Config.browser())
                .headless(Config.headless())
                .baseUrl(Config.baseUrl())
                .timeout(Config.timeoutMs())
                .browserSize(Config.browserSize())
                .pageLoadStrategy("eager");
        driver = new SelenideDriver(config);
    }

    @AfterMethod(alwaysRun = true)
    public void tearDownDriver() {
        if (driver != null) {
            driver.close();
        }
    }

    /** Exposes the active driver to the failure listener (for on-failure screenshots). */
    public SelenideDriver getDriver() {
        return driver;
    }
}
