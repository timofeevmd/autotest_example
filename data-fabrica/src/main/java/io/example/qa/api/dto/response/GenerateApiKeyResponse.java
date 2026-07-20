package io.example.qa.api.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Body of {@code POST /brands/{brandId}/generate-key} (api {@code GenerateAPIKeyResponse}) — the
 * brand integration API key an autotest then sends as {@code X-Api-Key} to import source-system users.
 * Unknown fields ignored.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class GenerateApiKeyResponse {
    private String apiKey;
    private String message;
}
