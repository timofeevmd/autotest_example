package io.example.qa.api.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Brand entity as returned by api (swagger: BrandResponse) — {@code GET /brands} items,
 * {@code GET /brands/{id}} and the 201 body of {@code POST /brands}. Unknown fields ignored.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class BrandResponse {
    private Long id;
    private String name;
}
