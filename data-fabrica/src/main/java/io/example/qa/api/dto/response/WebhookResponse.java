package io.example.qa.api.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Webhook entity as returned by api (swagger: WebhookResponse) — items of
 * {@code GET /brands/{brandId}/integrations/webhooks}, {@code GET .../{webhookId}} and the 201 body of
 * {@code POST .../webhooks}. The backend returns {@code id} and {@code brandId} as STRINGS
 * (strconv.FormatUint), so they are modelled as {@link String} here. {@code integrationStatus} is one
 * of {@code up|down|error} and is recomputed by a live health-check on every read — so a UI assertion
 * keys on {@code enabled} (deterministic), not on {@code integrationStatus}. Unknown fields ignored.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class WebhookResponse {
    private String id;
    private String brandId;
    private String name;
    private String url;
    private int retries;
    private String eventType;
    private String integrationStatus;
    private boolean enabled;
    private String createdAt;
    private String updatedAt;
}
