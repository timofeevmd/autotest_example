package io.example.qa.ui.notifications;

import io.example.qa.BaseNotificationsUiTest;
import io.example.qa.api.client.BrandUsersApiClient;
import io.example.qa.api.client.NotificationsApiClient;
import io.example.qa.api.dto.response.NotificationItem;
import io.example.qa.data.UiText;
import io.example.qa.factory.BrandFactory;
import io.example.qa.factory.model.TestBrand;
import io.example.qa.pages.NotificationCenterPage;
import io.qameta.allure.AllureId;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import java.util.function.Predicate;

import static com.codeborne.selenide.Condition.attribute;
import static com.codeborne.selenide.Condition.visible;

/**
 * EXAMPLE-1399 — System notification management. Covers the DETERMINISTIC system-event triggers: each of the
 * three {@code csv_import_done} entity variants — leads, users, clients — lands a system notification in
 * the INITIATOR's bell, plus the System tab is reachable. Every trigger is exercised through the product's
 * OWN endpoint (no test-only hook): the import emits the notification to the importing user once the CSV
 * parses, so it is fully deterministic and synchronous. Users/clients imports go through a brand the class
 * provisions (with clients+users integration enabled). Each assertion is cross-checked against the
 * {@code GET /notifications} API oracle (per-recipient → parallel-safe).
 *
 * <p>NOT automated here (kept MANUAL with a verified reason):
 * <ul>
 *   <li><b>leads_recalculate_done (24355)</b> — the emit was VERIFIED live, but recalculation is async AND
 *       processes EVERY lead in the caller's scope: the {@code brandId} filter does not isolate it for an
 *       Admin (a {@code ?brandId=mine} recalc still processed all ~396 stage leads), and the recalc-selected
 *       path needs a seeded lead's internal id which is not cleanly resolvable on the shared stand. So a
 *       clean isolated autotest would reprocess/mutate all shared demo leads on every run — deferred.</li>
 *   <li>the transient system TOAST + its Title/Result-counter/State/Close rendering (24261/24262),
 *       toast-click navigation (24264/24265), role-scoped delivery to other roles (24266/24267/24268),
 *       and retention pruning (24269) — these need the deferred WebSocket-toast test infrastructure
 *       or multiple concurrent role sessions; automating them now would be flaky or fabricated.</li>
 * </ul>
 */
@Epic("Notifications")
@Feature("System notification management")
@Story("[Notifications] EXAMPLE-1399 System notification management")
@Severity(SeverityLevel.CRITICAL)
public class SystemNotificationsTest extends BaseNotificationsUiTest {

    private final BrandFactory brandFactory = new BrandFactory();
    private final BrandUsersApiClient brandUsersApi = new BrandUsersApiClient();
    private TestBrand brand;

    /**
     * Provision a brand with users + clients integration enabled (runs after the base sets up the session
     * user + token). The session user (a global Admin) imports into it, so the emitted notification is
     * addressed to the browser-logged-in user.
     */
    @BeforeClass(alwaysRun = true)
    public void setupBrand() {
        brand = brandFactory.create();
        brandUsersApi.enableClientsIntegration(sessionToken, brand.getId());
    }

    @Override
    protected void cleanupFeatureData() {
        super.cleanupFeatureData();
        brandFactory.cleanup();
    }

    /** Finds the caller's csv_import_done notification for {@code entity}, or fails the test. */
    private NotificationItem requireCsvImportDone(String entity) {
        Predicate<NotificationItem> match = i -> "csv_import_done".equals(i.getSource())
                && i.getPayload() != null && entity.equals(i.getPayload().getEntity());
        NotificationItem n = notifications.list(NotificationsApiClient.CATEGORY_SYSTEM).stream()
                .filter(match).findFirst()
                .orElseThrow(() -> new AssertionError(
                        "csv_import_done (entity=" + entity + ") not delivered to the importing user"));
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(n.getCategory(), "system", "notification category");
        softly.assertTrue(n.getPayload().getTotal() >= 1, "payload total >= 1");
        softly.assertTrue(n.isUnread(), "a freshly delivered notification is unread");
        softly.assertAll();
        return n;
    }

    @Test(description = "[AC_1] System Notifications tab is accessible from the Bell icon")
    @AllureId("24259")
    public void systemTabIsAccessibleFromBell() {
        NotificationCenterPage page = new NotificationCenterPage(driver);
        page.home().openBell();

        page.tab(UiText.NOTIF_TAB_SYSTEM).shouldBe(visible);
        page.clickTab(UiText.NOTIF_TAB_SYSTEM);
        page.tab(UiText.NOTIF_TAB_SYSTEM).shouldHave(attribute("aria-selected", "true"));
    }

    @Test(description = "[System event] csv_import_done (entity=leads) — the initiator receives a system "
            + "notification in the bell after the Leads CSV import completes")
    @AllureId("24352")
    public void leadsCsvImportDeliversSystemNotificationToInitiator() {
        notifications.seedSystemNotification();          // POST /import/import-leads (multi-brand, no brand path)

        NotificationItem n = requireCsvImportDone("leads");
        SoftAssert softly = new SoftAssert();
        softly.assertTrue(notifications.unreadCount(null) >= 1, "global unread count >= 1");
        softly.assertAll();

        assertBellShowsExactly(n);
    }

    @Test(description = "[System event] csv_import_done (entity=users) — the initiator receives a system "
            + "notification in the bell after the Users CSV import completes")
    @AllureId("24353")
    public void usersCsvImportDeliversSystemNotificationToInitiator() {
        notifications.seedUsersImport(brand.getId());    // POST /brands/{id}/import-users

        NotificationItem n = requireCsvImportDone("users");
        assertBellShowsExactly(n);
    }

    @Test(description = "[System event] csv_import_done (entity=customers/clients) — the initiator receives "
            + "a system notification in the bell after the Customers CSV import completes")
    @AllureId("24354")
    public void customersCsvImportDeliversSystemNotificationToInitiator() {
        notifications.seedCustomersImport(brand.getId()); // POST /brands/{id}/import-clients

        NotificationItem n = requireCsvImportDone("clients");
        assertBellShowsExactly(n);
    }

    /**
     * The BE → FE entity-oracle shared by the csv_import_done tests:
     * <ol>
     *   <li>the Navbar unread badge is shown (asserted BEFORE opening the popover — opening starts the
     *       5s auto-mark-read that would zero the badge);</li>
     *   <li>the row whose {@code data-notification-id} equals the BACKEND notification's id is on screen
     *       (proving the displayed row is this exact notification, not merely "some row");</li>
     *   <li>that row's rendered title and counter reflect the backend payload — the title is
     *       "{Entity} import finished" and the body shows "{success} of {total}" (or a failure message),
     *       mirroring how app derives them from {@code payload.entity/success/total/failed}.</li>
     * </ol>
     */
    private void assertBellShowsExactly(NotificationItem n) {
        NotificationCenterPage page = new NotificationCenterPage(driver);
        page.home();
        page.unreadBadge().shouldBe(visible);
        page.openBell().clickTab(UiText.NOTIF_TAB_SYSTEM);

        String entity = n.getPayload().getEntity();
        String rowText = page.rowText(page.rowById(n.getId()));
        SoftAssert softly = new SoftAssert();
        softly.assertTrue(
                rowText.contains(capitalize(entity) + " import finished"),
                "FE row title derived from backend payload.entity");
        if (n.getPayload().getFailed() == 0) {
            softly.assertTrue(
                    rowText.contains(n.getPayload().getSuccess() + " of " + n.getPayload().getTotal()),
                    "FE counter reflects backend payload success/total");
        } else {
            softly.assertTrue(
                    rowText.toLowerCase().contains("fail"),
                    "FE shows a failure result when backend reports failed rows");
        }
        softly.assertAll();
    }

    private static String capitalize(String s) {
        return s == null || s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
