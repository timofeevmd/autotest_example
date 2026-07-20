package io.example.qa.api.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.Map;

/**
 * Response from {@code POST /integration/import-leads}.
 *
 * <p>Verified contract — {@code api/internal/application/dto/integration.go},
 * struct {@code ImportLeadsResponse} (lines 132-137):
 * <pre>
 *   created       int
 *   updated       int
 *   failed        int
 *   details       map[int64]*LeadStat  (omitempty — absent when all succeeded)
 * </pre>
 *
 * Note: the field is {@code "created"} + {@code "updated"} + {@code "failed"} (NOT "imported").
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class ImportLeadsResponse {

    @JsonProperty("created")
    private int created;

    @JsonProperty("updated")
    private int updated;

    @JsonProperty("failed")
    private int failed;

    /** Per-lead error details; present only when {@code failed > 0}. */
    @JsonProperty("details")
    private Map<Long, LeadStat> details;

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class LeadStat {
        private String result;
        private String error;
    }
}
