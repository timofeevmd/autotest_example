package io.example.qa.api.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * User entity as returned by api (swagger: UserResponse) — the full model: identity, role,
 * the brand mapping ({@code {brandId: brandName}}) and audit timestamps. Returned by
 * {@code POST /users} (201), {@code GET /users/{id}} and the {@code GET /users} list items.
 * Unknown fields are ignored so the DTO tolerates backend additions.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class UserResponse {
    private Integer userId;
    private String firstName;
    private String lastName;
    private String email;
    private String role;
    /** Brands this user is mapped to: {@code {brandId: brandName}} (omitted by the backend when empty). */
    private Map<Long, String> brand;
    private String createdAt;
    private String updatedAt;
    private Boolean isActive;
}
