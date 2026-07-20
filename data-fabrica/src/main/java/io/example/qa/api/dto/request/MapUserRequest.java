package io.example.qa.api.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Body of {@code POST /brands/{brandId}/users/map} (map) and {@code PUT .../map} (remap) — api
 * {@code MapUserRequest}. Both fields are required (min=1). JSON is camelCase.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MapUserRequest {
    private long dialerUserId;
    private long sourceUserId;
}
