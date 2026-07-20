package io.example.qa.factory;

import io.example.qa.api.client.NotificationsApiClient;
import io.example.qa.api.dto.response.NotificationItem;
import io.qameta.allure.Step;

import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Provisions notification state for a single recipient (the user whose Bearer {@code token} this factory
 * was built with). A system notification cannot be POSTed directly — it is BORN from a backend event — so
 * the factory triggers the cheapest deterministic emitter: a leads CSV import via
 * {@code POST /import/import-leads}.
 *
 * <p>The api handler emits a {@code csv_import_done} system notification to the importing user
 * UNCONDITIONALLY once the CSV parses (verified in {@code IntegrationController.ImportLeadsFromFile} —
 * {@code emitCSVImportDone} runs after the import regardless of per-row success). So a single
 * structurally-valid row is enough to land exactly one system notification in the user's bell; the row
 * intentionally references a non-existent brand, so it fails business validation
 * ({@code success=0, failed=1, total=1}) but the notification still fires. The tests assert the
 * notification's DELIVERY (source / category / entity / total + the bell entry + counter), not a
 * successful import — a successful import would additionally require seeding a brand.
 *
 * <p>The CSV header is EXACTLY the 14 columns {@code ParseLeads} requires, in the documented order
 * (api {@code internal/application/services/integration/service.go} {@code ParseLeadsFromCSV}):
 * a mismatching count or a missing column is a 400 before any notification is emitted.
 *
 * <p>Notifications have no per-user cascade on user delete and no per-row delete; cleanup is
 * {@link #clear()} ({@code DELETE /notifications}) for the recipient, called by the test base on a green
 * run. Notifications are per-user scoped, so a factory bound to one session user never races another.
 */
public class NotificationFactory {

    /** The exact 14-column leads-import header (order per {@code requiredColumns} in ParseLeadsFromCSV). */
    private static final String CSV_HEADER =
            "lead_id,first_name,last_name,phone_number,telegram_username,country,"
            + "status,marketing_source,agent_id,rank,lead_queue,created_at,locked_until,brand_name";

    /** Users-import header — the columns {@code ParseUsersFromCSV} requires (source_user_id + names). */
    private static final String USERS_CSV_HEADER = "source_user_id,source_full_name,first_name,last_name";

    /** Clients-import header — {@code ParseClientsFromCSV} requires only {@code client_id}. */
    private static final String CLIENTS_CSV_HEADER = "client_id,first_name,last_name,phone_number";

    /** Process-wide sequence seeded from nanoTime — collision-proof lead ids across parallel classes. */
    private static final AtomicLong SEQ = new AtomicLong(System.nanoTime());

    private final NotificationsApiClient api = new NotificationsApiClient();
    private final String token;

    public NotificationFactory(String recipientToken) {
        this.token = recipientToken;
    }

    /** A unique source-system lead id, bounded to a plausible external-id range. */
    private static long uniqueLeadId() {
        return 880_000_000L + (Math.abs(SEQ.incrementAndGet()) % 90_000_000L);
    }

    /**
     * Triggers one leads CSV import, which lands exactly one {@code csv_import_done} (entity=leads) system
     * notification in the recipient's bell. Returns after the import responds 200 — the notification is
     * already persisted server-side at that point (the emit is synchronous, before the HTTP response).
     */
    @Step("Seed one system notification (csv_import_done / leads) for the recipient")
    public void seedSystemNotification() {
        long leadId = uniqueLeadId();
        // One structurally-valid row; brand_name references no real brand → row fails, notification fires.
        String row = leadId + ",Probe,Lead,+447700900100,,GB,,,,2,,,,QA_NOTIF_PROBE_NO_BRAND";
        api.importLeadsFile(token, CSV_HEADER + "\n" + row + "\n");
    }

    /**
     * Triggers a USERS CSV import on {@code brandId} → lands one {@code csv_import_done} (entity=users)
     * system notification in the recipient's bell. The brand must have users-integration enabled. One
     * structurally-valid row (source_user_id + names) is enough; the emit fires after the import runs.
     */
    @Step("Seed one system notification (csv_import_done / users) via brand {brandId}")
    public void seedUsersImport(long brandId) {
        long id = uniqueLeadId();
        String row = id + ",Probe User " + id + ",Probe,User";
        api.importUsersFile(token, brandId, USERS_CSV_HEADER + "\n" + row + "\n");
    }

    /**
     * Triggers a CLIENTS CSV import on {@code brandId} → lands one {@code csv_import_done}
     * (entity=clients) system notification in the recipient's bell. The brand must have
     * clients-integration enabled. One row with a {@code client_id} is enough.
     */
    @Step("Seed one system notification (csv_import_done / clients) via brand {brandId}")
    public void seedCustomersImport(long brandId) {
        long id = uniqueLeadId();
        String row = id + ",Probe,Client,";
        api.importClientsFile(token, brandId, CLIENTS_CSV_HEADER + "\n" + row + "\n");
    }

    /** API oracle: the recipient's notifications (optionally one category; {@code null} = all). */
    public List<NotificationItem> list(String category) {
        return api.list(token, category);
    }

    /** API oracle: the recipient's unread count (optionally one category; {@code null} = all). */
    public long unreadCount(String category) {
        return api.unreadCount(token, category);
    }

    /** Clears the recipient's notifications (reset between tests / cleanup on a green run). */
    @Step("Clear all notifications for the recipient")
    public void clear() {
        api.clearAll(token);
    }
}
