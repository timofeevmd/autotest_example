package io.example.qa.api.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Body of {@code POST /integration/import-users} (api {@code ImportResponse}) — the per-batch
 * outcome of importing source-system users. A green seed expects {@code failed == 0}. Unknown fields
 * ignored.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class ImportResponse {
    private int created;
    private int updated;
    private int failed;
    private List<String> errors;
}
