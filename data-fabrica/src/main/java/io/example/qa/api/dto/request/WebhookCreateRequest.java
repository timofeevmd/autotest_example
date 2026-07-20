package io.example.qa.api.dto.request;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Body of {@code POST /brands/{brandId}/integrations/webhooks} (create) and the PATCH update of a
 * webhook. Mirrors the swagger {@code WebhookCreateRequest} / {@code WebhookUpdateRequest}. Wrapper
 * types + {@code NON_NULL} let one DTO serve both: a full create sets every field, while a partial
 * PATCH (e.g. just {@code enabled} to toggle on/off) leaves the rest null and they are omitted from
 * the JSON. {@code eventType} must be one of {@code message|comment|client_status} (the backend
 * rejects the other two the FE offers — a known FE↔BE divergence).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class WebhookCreateRequest {
    private String name;
    private String url;
    private String token;
    private Integer retries;
    private String eventType;
    private Boolean enabled;
}
