package io.example.qa.api.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

/**
 * One item of {@code GET /notifications} (api {@code NotificationDTO}). A notification is born from a
 * backend event (there is no create-notification endpoint) and is scoped to a single recipient user, so
 * a test asserts only over the notifications of the user whose Bearer token issued the request.
 *
 * <p>Verified contract — {@code api/internal/application/dto/notification/types.go} +
 * {@code internal/domain/notification.go}:
 * <ul>
 *   <li>{@code category}: {@code "system"} | {@code "messenger"}</li>
 *   <li>{@code source}: {@code "csv_import_done"} | {@code "leads_recalculate_done"} |
 *       {@code "agent_status_change"} | {@code "scheduled_comm_result"} | {@code "wa_message"} |
 *       {@code "tg_message"}</li>
 *   <li>{@code readAt}: RFC3339 timestamp, or {@code null} when unread</li>
 *   <li>{@code payload}: source-specific; for {@code csv_import_done} it carries
 *       {@code entity}/{@code total}/{@code success}/{@code failed}</li>
 * </ul>
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class NotificationItem {

    private long id;
    private String category;
    private String source;
    private String readAt;
    private String createdAt;
    private Payload payload;

    /** Unread when the backend has not stamped {@code readAt}. */
    public boolean isUnread() {
        return readAt == null;
    }

    /** The {@code csv_import_done} payload fields the tests assert on; other sources leave them at 0/null. */
    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Payload {
        private String entity;
        private int total;
        private int success;
        private int failed;
    }
}
