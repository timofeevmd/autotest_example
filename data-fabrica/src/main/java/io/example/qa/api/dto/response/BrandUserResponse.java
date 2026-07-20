package io.example.qa.api.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * One row of {@code GET /brands/{brandId}/users} (api {@code BrandUserResponse} item) — a
 * source-system user joined with its Dialer-user mapping. The API oracle a Brand Users table row is
 * cross-checked against. For an UNMAPPED source user the Dialer columns ({@code userId},
 * {@code firstName}, {@code lastName}, {@code email}, {@code role}) are empty/zero and
 * {@code mappingId} is 0/absent. Unknown fields are ignored.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class BrandUserResponse {
    private Long sourceUserId;
    private String sourceFullName;
    private Integer userId;
    private String firstName;
    private String lastName;
    private String email;
    private String role;
    private Boolean isActive;
    private Long mappingId;

    /** True when this source-system user is mapped to a Dialer user (has a Dialer userId + mappingId). */
    public boolean isMapped() {
        return userId != null && userId != 0;
    }
}
