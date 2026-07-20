package io.example.qa.api.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Dialer status as returned by api (swagger: StatusResponse) — {@code GET /statuses} items,
 * {@code GET /statuses/{id}} and the 201 body of {@code POST /statuses}. The {@code id} is a string.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class StatusResponse {
    private String id;
    private String name;
    private String color;
}
