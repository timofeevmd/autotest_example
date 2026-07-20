package io.example.qa.ui.notifications;

import io.example.qa.BaseNotificationsUiTest;
import io.example.qa.api.client.NotificationsApiClient;
import io.example.qa.api.dto.response.NotificationItem;
import io.example.qa.data.UiText;
import io.example.qa.pages.NotificationCenterPage;
import io.qameta.allure.AllureId;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import java.util.List;
import java.util.stream.Collectors;

import static com.codeborne.selenide.CollectionCondition.size;
import static com.codeborne.selenide.CollectionCondition.sizeGreaterThanOrEqual;
import static com.codeborne.selenide.Condition.exist;
import static com.codeborne.selenide.Condition.visible;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * EXAMPLE-1461 — Notification management (bell-center surface). The DETERMINISTIC slice: the bell opens the
 * center with the four tabs, the System tab filters to system notifications, and "Clear all" empties the
 * list and resets the unread counter. System notifications are seeded through the product's own leads-CSV
 * import event (see {@code NotificationFactory}); every UI assertion is cross-checked against the
 * {@code GET /notifications} API oracle (per-recipient, so the suite is parallel-safe).
 *
 * <p>NOT automated here (kept MANUAL — they depend on the WebSocket TOAST push / messenger-inbound
 * simulation the framework does not yet have, so automating them would be flaky or fabricated): every
 * toast behaviour (appear/auto-dismiss-3s/hover-pause/FIFO-stack/show-more-less/close-all —
 * 24238/24239/24240/24241/24243/24246/24247/24248/24249), WhatsApp & Telegram tab content and chat
 * suppression (24233/24234/24250/24251/24252/24254), absolute time + cross-day date sections
 * (24237/24235 — need a notification older than 3h / on a previous day, not creatable via the API on a
 * fresh stand), the mixed All-tab ordering (24231, needs messenger notifications), real-time WS delivery /
 * reconnect (24257), and role-scoped visibility (24255/24256). These are tracked in the Allure TCs and the
 * RTM as needing the deferred WS/messenger test infrastructure or backdated data.
 */
@Epic("Notifications")
@Feature("Notification management")
@Story("[Notifications] EXAMPLE-1461 Notification management")
@Severity(SeverityLevel.CRITICAL)
public class NotificationCenterTest extends BaseNotificationsUiTest {

    @Test(description = "[AC_1] Bell icon opens the notification center with four tabs "
            + "(All / System / WhatsApp / Telegram)")
    @AllureId("24230")
    public void bellOpensCenterWithFourTabs() {
        NotificationCenterPage page = new NotificationCenterPage(driver);
        page.home().openBell();

        page.popover().shouldBe(visible);
        page.tabList().shouldBe(visible);
        page.tabs().shouldHave(size(4));
        // All four labelled tabs resolve (tab(...) throws if a label is missing).
        page.tab(UiText.NOTIF_TAB_ALL).shouldBe(visible);
        page.tab(UiText.NOTIF_TAB_SYSTEM).shouldBe(visible);
        page.tab(UiText.NOTIF_TAB_WHATSAPP).shouldBe(visible);
        page.tab(UiText.NOTIF_TAB_TELEGRAM).shouldBe(visible);

        // Tab IDENTITY: "four tabs" must be EXACTLY [All, System, WhatsApp, Telegram] — close the
        // extra/renamed-tab gap (size(4) alone would pass on the wrong four). MUI CSS-uppercases the
        // label; the chip count is appended ("System 1"), so take the leading word and compare uppercased.
        List<String> labels = page.tabs().texts().stream()
                .map(t -> t.trim().split("\\s")[0].toUpperCase())
                .collect(Collectors.toList());
        assertThat(labels).containsExactlyInAnyOrder(
                UiText.NOTIF_TAB_ALL.toUpperCase(),
                UiText.NOTIF_TAB_SYSTEM.toUpperCase(),
                UiText.NOTIF_TAB_WHATSAPP.toUpperCase(),
                UiText.NOTIF_TAB_TELEGRAM.toUpperCase());
    }

    @Test(description = "[AC_1] System tab displays only system notifications")
    @AllureId("24232")
    public void systemTabDisplaysOnlySystemNotifications() {
        notifications.seedSystemNotification();

        SoftAssert softly = new SoftAssert();
        // API oracle: the only notifications present are system-category (no messenger ones can be seeded).
        List<NotificationItem> all = notifications.list(null);
        softly.assertFalse(all.isEmpty(), "notifications list is not empty");
        assertThat(all).allMatch(n -> "system".equals(n.getCategory()));
        long systemId = all.get(0).getId();

        NotificationCenterPage page = new NotificationCenterPage(driver);
        page.home().openBell().clickTab(UiText.NOTIF_TAB_SYSTEM);

        // BE -> FE: the exact system notification (by id) is shown under the System tab...
        page.rowById(systemId).shouldBe(visible);
        // ...while the messenger tabs are empty. The per-method reset empties the bell and exactly ONE
        // system notification was seeded, so both System and All are deterministically 1 (not just >= 1).
        softly.assertEquals(page.tabCount(UiText.NOTIF_TAB_SYSTEM), 1, "System tab count");
        softly.assertEquals(page.tabCount(UiText.NOTIF_TAB_WHATSAPP), 0, "WhatsApp tab count");
        softly.assertEquals(page.tabCount(UiText.NOTIF_TAB_TELEGRAM), 0, "Telegram tab count");
        softly.assertEquals(page.tabCount(UiText.NOTIF_TAB_ALL), 1, "All tab count");
        softly.assertAll();
    }

    @Test(description = "[FR-23] \"Clear All\" in the bell removes all notifications and resets the counter")
    @AllureId("24258")
    public void clearAllRemovesAllAndResetsCounter() {
        notifications.seedSystemNotification();
        notifications.seedSystemNotification();
        assertThat(notifications.list(null)).hasSizeGreaterThanOrEqualTo(2);

        NotificationCenterPage page = new NotificationCenterPage(driver);
        page.home();
        // Counter is non-zero before clearing (assert on the Navbar before opening — see SystemNotificationsTest).
        page.unreadBadge().shouldBe(visible);

        page.openBell().clickTab(UiText.NOTIF_TAB_ALL);
        page.rows().shouldHave(sizeGreaterThanOrEqual(2));

        page.clickClearAll();

        // Server truth first (the authoritative "counter reset"): the list is emptied and unread = 0.
        page.rows().shouldHave(size(0));
        SoftAssert softly = new SoftAssert();
        softly.assertTrue(notifications.list(null).isEmpty(), "notifications list is empty after clear all");
        softly.assertEquals(notifications.unreadCount(null), 0L, "unread count after clear all");
        // ...then the UI reflects it: the unread badge is gone.
        page.unreadBadge().shouldNot(exist);
        softly.assertAll();
    }

    @Test(description = "[AC_1] A notification under 3 hours old shows a relative time "
            + "(\"now\" / \"X mins ago\" / \"1 hour ago\"), not an absolute hh:mm AM/PM time")
    @AllureId("24236")
    public void freshNotificationShowsRelativeTime() {
        notifications.seedSystemNotification();
        long id = notifications.list(null).get(0).getId();

        NotificationCenterPage page = new NotificationCenterPage(driver);
        page.home().openBell();

        // Read the time of THIS notification's row (bound by backend id), not just "the first row".
        String time = page.rowTimeText(page.rowById(id));
        SoftAssert softly = new SoftAssert();
        // A just-created notification is < 3h old → relative format; never the absolute "hh:mm AM/PM".
        softly.assertTrue(
                time.matches("(?i)\\s*(now|\\d+\\s*min(s)?\\s*ago|\\d+\\s*hour(s)?\\s*ago)\\s*"),
                "relative time on a fresh (<3h) notification");
        assertThat(time.toUpperCase()).doesNotContain("AM").doesNotContain("PM");
        softly.assertAll();
    }
}
