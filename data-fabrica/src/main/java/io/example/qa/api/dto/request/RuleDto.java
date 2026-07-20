package io.example.qa.api.dto.request;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * A single condition inside a rule set's {@code Rules} array, mirroring the api
 * {@code rule_engine.Rule} struct (lowercase json keys). For seeding the SIMPLEST valid rule set via
 * API the autotests only set {@code type} + {@code operator} + {@code value} (e.g.
 * {@code total_calls gt 1}); the richer criteria fields ({@code statusID}, {@code stringCriteria},
 * {@code intCriteria}) exist so the same DTO can express status / marketing-source rules when needed.
 * {@code NON_NULL} omits the unset fields so the backend validator sees a clean, type-appropriate rule.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class RuleDto {
    /** BE rule-type token, snake_case (e.g. {@code total_calls}, {@code rank}, {@code previous_status}). */
    private String type;
    /** Relational operator: {@code eq|ne|gt|lt|gte|lte}. */
    private String operator;
    /** Integer operand for relational rules. */
    private Integer value;
    private Integer statusID;
    private List<String> stringCriteria;
    private List<Integer> intCriteria;
}
