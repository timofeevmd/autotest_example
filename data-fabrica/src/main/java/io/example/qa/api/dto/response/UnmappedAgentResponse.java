package io.example.qa.api.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * One item of {@code GET /brands/{brandId}/users/search-unmapped} (api
 * {@code UnmappedAgentResponse}) — a Dialer Agent that is NOT yet mapped within the brand and is
 * therefore offered in the Map User form. The backend restricts this list to role {@code Agent}.
 * The API oracle the Map-User search list is cross-checked against. Unknown fields are ignored.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class UnmappedAgentResponse {
    private Long id;
    private String name;
    private String email;
    private String role;
}
