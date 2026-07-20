package io.example.qa.api.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Subset of the UserInfo object embedded in the /auth response. Unknown fields are ignored
 * so the DTO does not break when the backend adds attributes.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class UserInfo {
    private Integer userId;
    private String email;
    private String firstName;
    private String lastName;
    private String role;
}
