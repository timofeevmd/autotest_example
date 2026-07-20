package io.example.qa.api.dto.request;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Body of POST /users (swagger: UserCreateRequest).
 * Required: email, firstName, password (minLength 8). Optional: lastName (≤64), role
 * (Admin|Manager|Agent), brandId (≥1). Null fields are omitted from the JSON.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class UserCreateRequest {
    private String email;
    private String firstName;
    private String lastName;
    private String password;
    private String role;
    private Integer brandId;
}
