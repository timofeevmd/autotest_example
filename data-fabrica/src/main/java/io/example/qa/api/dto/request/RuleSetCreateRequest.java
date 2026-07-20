package io.example.qa.api.dto.request;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * Body of {@code POST /brands/{brandId}/rule-engine/ruleset} (and the PUT update), mirroring the
 * api {@code dto.CreateRuleSetRequest}. Note the deliberately ODD capitalised json keys
 * ({@code RuleType}, {@code Name}, {@code Active}, {@code Rules}, {@code Result}) — that is exactly
 * what the Go DTO declares, so {@link JsonProperty} pins each one. {@code Result} is the type-specific
 * action object (Status {@code {archiveLead|changeStatus|lockLeadDuration}}, Ranking {@code {delta}},
 * Queue {@code {assignToQueue}}) modelled as a free map so one DTO serves all three rule types.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class RuleSetCreateRequest {

    @JsonProperty("brandID")
    private Long brandId;

    @JsonProperty("RuleType")
    private String ruleType;

    @JsonProperty("Name")
    private String name;

    @JsonProperty("Active")
    private Boolean active;

    @JsonProperty("Rules")
    private List<RuleDto> rules;

    @JsonProperty("Result")
    private Map<String, Object> result;
}
