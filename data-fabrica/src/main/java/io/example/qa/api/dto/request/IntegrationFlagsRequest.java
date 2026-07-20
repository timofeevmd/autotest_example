package io.example.qa.api.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Body of {@code POST /brands/{brandId}/integrations/enable} (api
 * {@code UpdateIntegrationFlagsRequest}). Toggles the brand's source-system integrations. The Brand
 * Users page requires the users-integration flag {@code true} before {@code POST /integration/import-users}
 * will accept imported source-system users.
 * <p>
 * No {@code @JsonProperty} names: the {@code /integration/*} contract differs by env — snake_case
 * ({@code users_integration_enabled}) on pre-prod / release, camelCase ({@code usersIntegrationEnabled})
 * on the stage develop build — so the property naming is chosen at call time by
 * {@code io.example.qa.api.IntegrationJson}.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IntegrationFlagsRequest {
    private boolean clientsIntegrationEnabled;
    private boolean usersIntegrationEnabled;
}
