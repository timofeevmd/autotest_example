package io.example.qa;

import io.example.qa.api.client.AuthApiClient;
import io.example.qa.factory.NotificationFactory;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.BeforeMethod;

/**
 * Feature base for the Notification Center suite (EXAMPLE-1399 / EXAMPLE-1461). Adds ONLY what is specific to
 * notifications on top of {@link BaseFeatureUiTest}'s shared infrastructure (one Chrome + one unique
 * session user per class):
 * <ul>
 *   <li>the session user's Bearer token + a {@link NotificationFactory} bound to it — notifications are
 *       per-recipient, and the session user is exactly the one logged into the browser, so a system
 *       notification it triggers via the factory is the one that shows in ITS bell;</li>
 *   <li>a per-method reset ({@code DELETE /notifications}) so each test starts from a known-empty bell —
 *       the reset is per-session-user, so parallel classes never interfere (each owns its recipient);</li>
 *   <li>cleanup of the recipient's notifications on a green class.</li>
 * </ul>
 * Notifications are gated by NO backend feature flag (verified in {@code feature_flags.go}), so the suite
 * is environment-agnostic; it is run against STAGE here only because that is where these tests were
 * verified green (the admin demo account resolves there).
 */
public abstract class BaseNotificationsUiTest extends BaseFeatureUiTest {

    /** The session user's API token (the session user is the bell's recipient); set after login. */
    protected String sessionToken;
    /** Triggers/reads/clears notifications for the session user (the browser-logged-in recipient). */
    protected NotificationFactory notifications;

    /**
     * Runs AFTER {@link BaseFeatureUiTest#startSession()} (TestNG runs a superclass {@code @BeforeClass}
     * before the subclass one), so {@code sessionUser} already exists and is logged in. Obtains its API
     * token and binds the notification factory to it.
     */
    @BeforeClass(alwaysRun = true)
    public void initNotifications() {
        sessionToken = new AuthApiClient()
                .login(sessionUser.getEmail(), sessionUser.getPassword())
                .getToken();
        notifications = new NotificationFactory(sessionToken);
    }

    /** Start every test from an empty bell (the recipient's own notifications only). */
    @BeforeMethod(alwaysRun = true)
    public void resetNotifications() {
        if (notifications != null) {
            notifications.clear();
        }
    }

    @Override
    protected void cleanupFeatureData() {
        if (notifications != null) {
            notifications.clear();
        }
    }

    @Override
    public String reproductionData() {
        return super.reproductionData()
                + "Notification recipient = the session login user above; its bell unread count at "
                + "failure can be read via GET /notifications/unread-count with that user's token.\n";
    }
}
