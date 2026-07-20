package io.example.qa.api.dto.request;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Body of {@code POST /statuses} and {@code PATCH /statuses/{id}} (swagger: CreateStatusRequest /
 * UpdateStatusRequest). {@code name} is required (min 1, max 64); {@code color} is required and must
 * be a hex colour (e.g. {@code #0090FF}). Null fields are omitted from the JSON.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class StatusCreateRequest {
    private String name;
    private String color;
}
