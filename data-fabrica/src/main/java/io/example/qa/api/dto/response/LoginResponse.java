package io.example.qa.api.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 200 response of POST /auth (swagger: LoginResponse). The backend returns snake_case "expires_at",
 * mapped here explicitly so the rest of the codebase stays camelCase.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class LoginResponse {
    private String token;

    @JsonProperty("expires_at")
    private long expiresAt;

    private UserInfo user;
}
