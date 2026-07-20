package io.example.qa.api.dto.request;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Body of {@code POST /brands} and {@code PATCH /brands/{id}} (swagger: CreateBrandRequest /
 * UpdateBrandRequest). The single field is named {@code brand} (not {@code name}); the backend
 * validates {@code min=3} on it. Null fields are omitted from the JSON.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class BrandCreateRequest {
    private String brand;
}
