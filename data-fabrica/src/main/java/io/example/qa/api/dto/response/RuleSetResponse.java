package io.example.qa.api.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * A rule set as returned by {@code GET /brands/{brandId}/rule-engine/ruleset-list?type=...} (the list
 * is a bare JSON array, NOT wrapped in {@code items}). This is the API oracle a Rule Engine UI
 * assertion is cross-checked against: {@code name} / {@code active} / {@code priority} prove the row,
 * {@code result} (a free map: {@code archiveLead} / {@code delta} / {@code assignToQueue} / …) proves
 * the action persisted. {@code id} is the rule-set id used for delete / priority / activation calls.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class RuleSetResponse {
    private Long id;
    private Long brandId;
    private String ruleType;
    private String name;
    private boolean active;
    private int priority;
    private List<Map<String, Object>> rules;
    private Map<String, Object> result;
}
