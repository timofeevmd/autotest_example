package io.example.qa.api.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Body of {@code GET /brands/{brandId}/integration} (api {@code IntegrationStatusResponse}) — the
 * brand's current integration settings. {@link #apiKey} is the deterministic oracle a UI assertion on
 * the Integration Settings "API Key" field is cross-checked against (empty string when no key is set).
 * The {@code endpoint} field is hardcoded by the backend and never rendered, so it is ignored here.
 * Unknown fields ignored.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class IntegrationResponse {
    @JsonProperty("api_key")
    private String apiKey;
}
