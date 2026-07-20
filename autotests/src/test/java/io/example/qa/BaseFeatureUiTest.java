package io.example.qa;

import com.codeborne.selenide.SelenideConfig;
import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.logevents.SelenideLogger;
import io.example.qa.config.Config;
import io.example.qa.data.Role;
import io.example.qa.factory.UserFactory;
import io.example.qa.factory.model.TestUser;
import io.qameta.allure.selenide.AllureSelenide;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;

import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Shared base for EVERY UI feature suite (Users, Brand, Statuses, …). Owns the infrastructure that
 * is identical across features so a feature base never has to inherit it from an UNRELATED feature:
 * <ul>
 *   <li>one {@link SelenideDriver} — a single Chrome session — per test class;</li>
 *   <li>a unique session login user ({@link #createSessionUser()}, an Admin by default) provisioned
 *       through {@link #sessionFactory}, so classes never share an account and run in parallel
 *       (one Chrome each) without cross-interference;</li>
 *   <li>retain-on-bug: when a test fails, {@link #endSession()} does NOT delete the seeded data — it
 *       is left on the stand for investigation and the {@link #reproductionData()} is attached to the
 *       failed test by {@code TestReportListener}; on a fully green class the data is cleaned up;</li>
 *   <li>the {@link ReproducibleTest} capability the listener keys on (no {@code instanceof} of a
 *       concrete base class).</li>
 * </ul>
 * A feature base adds ONLY its own data factory + the {@link #cleanupFeatureData()} and
 * {@link #reproductionData()} overrides — see {@link BaseBrandsUiTest} / {@link BaseStatusesUiTest}.
 */
public abstract class BaseFeatureUiTest implements ReproducibleTest {

    private static final Logger LOG = Logger.getLogger(BaseFeatureUiTest.class.getName());

    // Strong references so the JVM does not GC these loggers and reset their level (JUL pitfall).
    private static final Logger DEVTOOLS_LOG = Logger.getLogger("org.openqa.selenium.devtools");
    private static final Logger CHROMIUM_LOG = Logger.getLogger("org.openqa.selenium.chromium");
    private static boolean allureListenerRegistered;

    static {
        // Silence Selenium's CDP/DevTools version-mismatch WARNINGs (Chrome ships ahead of the bundled CDP).
        DEVTOOLS_LOG.setLevel(Level.SEVERE);
        CHROMIUM_LOG.setLevel(Level.SEVERE);
    }

    /** Provisions (and, on green runs, cleans up) the session login user; reused by Users tests for data. */
    protected final UserFactory sessionFactory = new UserFactory();

    protected SelenideDriver driver;
    protected TestUser sessionUser;

    /** Flipped by the failure listener when any test in this class fails. */
    private volatile boolean bugFound;

    private static synchronized void registerAllureListenerOnce() {
        if (!allureListenerRegistered) {
            SelenideLogger.addListener("AllureSelenide",
                    new AllureSelenide().screenshots(true).savePageSource(true));
            allureListenerRegistered = true;
        }
    }

    @BeforeClass(alwaysRun = true)
    public void startSession() {
        registerAllureListenerOnce();
        SelenideConfig config = new SelenideConfig()
                .browser(Config.browser())
                .headless(Config.headless())
                .baseUrl(Config.baseUrl())
                .timeout(Config.timeoutMs())
                .browserSize(Config.browserSize())
                .pageLoadStrategy("eager");
        driver = new SelenideDriver(config);

        // Stand prep: a unique login user for this class, then authenticate the session as it.
        sessionUser = createSessionUser();
        loginAs(sessionUser.getEmail(), sessionUser.getPassword());
    }

    @AfterClass(alwaysRun = true)
    public void endSession() {
        try {
            if (bugFound) {
                // A bug was found: KEEP the data on the stand for reproduction (do not delete).
                LOG.warning("[RETAIN] " + getClass().getSimpleName()
                        + " — a test failed; test data is left on the stand for investigation:\n"
                        + reproductionData());
            } else {
                cleanupFeatureData();
                sessionFactory.cleanup();
            }
        } finally {
            if (driver != null) {
                driver.close();
            }
        }
    }

    /**
     * Creates the unique account this class's Chrome session logs in as. Default: a fresh Admin.
     * Override (e.g. to an Agent) for access-control classes.
     */
    protected TestUser createSessionUser() {
        return sessionFactory.create(Role.ADMIN);
    }

    /**
     * Hook for cleanup of feature data NOT held by {@link #sessionFactory} (e.g. a feature factory, or
     * entities created through the UI). Runs only on a green class (skipped when a bug was found).
     * Default: no-op.
     */
    protected void cleanupFeatureData() {
    }

    /**
     * Authenticate the current session via the UI and WAIT for the post-login landing. The wait is
     * essential: tests navigate with a hard {@code openByUrl(...)}, so the auth token must be stored
     * (login fully completed) first — otherwise the hard navigation races the login and lands on
     * /login. All roles redirect to /customers after login.
     */
    protected void loginAs(String email, String password) {
        LoginFlow.loginAndLand(driver, email, password);
    }

    /** Marked by the failure listener; consulted by {@link #endSession()}. */
    @Override
    public void markBugFound() {
        this.bugFound = true;
    }

    /**
     * Reproduction data attached to a failed test's Allure report: the session/login account and
     * every user this base provisioned. Feature bases override to append their own entities
     * ({@code super.reproductionData()} + brands / statuses / …).
     */
    @Override
    public String reproductionData() {
        StringBuilder sb = new StringBuilder();
        sb.append("Environment:\n")
                .append("  front: ").append(Config.baseUrl()).append('\n')
                .append("  api:   ").append(Config.apiBaseUrl()).append('\n');
        if (sessionUser != null) {
            sb.append("Session login user (logged into the browser):\n")
                    .append(formatUser(sessionUser));
        }
        sb.append("Provisioned users (search the DB by userId):\n");
        for (TestUser u : sessionFactory.provisioned()) {
            if (u != sessionUser) {
                sb.append(formatUser(u));
            }
        }
        return sb.toString();
    }

    protected static String formatUser(TestUser u) {
        return "  - userId=" + u.getUserId()
                + " | role=" + u.getRole()
                + " | email=" + u.getEmail()
                + " | password=" + u.getPassword()
                + " | name=" + u.getFirstName() + " " + u.getLastName() + "\n";
    }

    @Override
    public SelenideDriver getDriver() {
        return driver;
    }
}
