package io.example.qa.api.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

/**
 * Response of {@code GET /notifications/unread-count} (api {@code UnreadCountResponse}):
 * {@code {"count": <int64>}} — the recipient's unread-notification count, the value the bell badge
 * (an MUI {@code Chip}, rendered only when {@code count > 0}) displays.
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class UnreadCountResponse {
    private long count;
}
