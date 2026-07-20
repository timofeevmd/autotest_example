package io.example.qa.api.client;

import io.example.qa.api.dto.response.NotificationItem;
import io.example.qa.api.dto.response.UnreadCountResponse;
import io.example.qa.config.Config;
import io.qameta.allure.Step;
import io.qameta.allure.restassured.AllureRestAssured;

import java.util.List;

import static io.restassured.RestAssured.given;

/**
 * RestAssured client for the per-user Notifications API of api. Every notification is scoped to the
 * recipient resolved from the Bearer JWT (a notification has no public create endpoint — it is emitted by
 * a backend event), so a token is required on every call and the result is exactly that user's bell state.
 *
 * <p>Verified contract — {@code api/internal/application/controllers/notification.go} +
 * {@code integration.go}:
 * <ul>
 *   <li>{@code GET /notifications?limit=&category=} → {@code {"items":[NotificationDTO]}} (cursor envelope;
 *       {@code limit} 1–100, default 20). The popover requests {@code limit=100}.</li>
 *   <li>{@code GET /notifications/unread-count?category=} → {@code {"count":<int64>}}.</li>
 *   <li>{@code DELETE /notifications?category=} → 204, clears all (optionally one category).</li>
 *   <li>{@code POST /import/import-leads} (multipart {@code file}) → 200; emits a {@code csv_import_done}
 *       system notification to the caller UNCONDITIONALLY once the CSV parses (even when every row fails
 *       business validation) — this is the deterministic trigger the bell tests rely on. The CSV must have
 *       EXACTLY the 14 columns {@code ParseLeads} requires (see {@code NotificationFactory}).</li>
 * </ul>
 */
public class NotificationsApiClient {

    public static final String CATEGORY_SYSTEM = "system";

    /** Triggers a leads CSV import as {@code token}'s user, returning the import HTTP status. */
    @Step("API: trigger leads CSV import (emits csv_import_done entity=leads) for the current user")
    public int importLeadsFile(String token, String csv) {
        return uploadCsv(token, "/import/import-leads", csv);
    }

    /**
     * Triggers a USERS CSV import for {@code brandId} as {@code token}'s user (emits
     * {@code csv_import_done} entity=users). Requires {@code brand.UsersIntegrationEnabled}.
     */
    @Step("API: trigger users CSV import on brand {brandId} (emits csv_import_done entity=users)")
    public int importUsersFile(String token, long brandId, String csv) {
        return uploadCsv(token, "/brands/" + brandId + "/import-users", csv);
    }

    /**
     * Triggers a CLIENTS CSV import for {@code brandId} as {@code token}'s user (emits
     * {@code csv_import_done} entity=clients). Requires {@code brand.ClientsIntegrationEnabled}.
     */
    @Step("API: trigger clients CSV import on brand {brandId} (emits csv_import_done entity=clients)")
    public int importClientsFile(String token, long brandId, String csv) {
        return uploadCsv(token, "/brands/" + brandId + "/import-clients", csv);
    }

    private int uploadCsv(String token, String path, String csv) {
        return given()
                .baseUri(Config.apiBaseUrl())
                .filter(new AllureRestAssured())
                .header("Authorization", "Bearer " + token)
                .multiPart("file", "import.csv", csv.getBytes(), "text/csv")
                .when()
                .post(path)
                .then()
                .statusCode(200)
                .extract()
                .statusCode();
    }

    /** The caller's notifications (newest first), optionally narrowed to one {@code category}. */
    @Step("API: list notifications (category={category})")
    public List<NotificationItem> list(String token, String category) {
        var req = given()
                .baseUri(Config.apiBaseUrl())
                .filter(new AllureRestAssured())
                .header("Authorization", "Bearer " + token)
                .queryParam("limit", 100);
        if (category != null) {
            req = req.queryParam("category", category);
        }
        return req
                .when()
                .get("/notifications")
                .then()
                .statusCode(200)
                .extract()
                .jsonPath()
                .getList("items", NotificationItem.class);
    }

    /** The caller's unread count, optionally narrowed to one {@code category}. */
    @Step("API: notifications unread count (category={category})")
    public long unreadCount(String token, String category) {
        var req = given()
                .baseUri(Config.apiBaseUrl())
                .filter(new AllureRestAssured())
                .header("Authorization", "Bearer " + token);
        if (category != null) {
            req = req.queryParam("category", category);
        }
        return req
                .when()
                .get("/notifications/unread-count")
                .then()
                .statusCode(200)
                .extract()
                .as(UnreadCountResponse.class)
                .getCount();
    }

    /** Clears all of the caller's notifications (204). Used to reset state between tests and to clean up. */
    @Step("API: clear all notifications for the current user")
    public void clearAll(String token) {
        given()
                .baseUri(Config.apiBaseUrl())
                .filter(new AllureRestAssured())
                .header("Authorization", "Bearer " + token)
                .when()
                .delete("/notifications")
                .then()
                .statusCode(204);
    }
}
