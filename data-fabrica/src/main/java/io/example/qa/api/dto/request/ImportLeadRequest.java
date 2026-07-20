package io.example.qa.api.dto.request;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Value;

/**
 * Single-lead record for {@code POST /integration/import-leads}.
 *
 * <p>Maps to api {@code integration.go} struct {@code ImportLeadRequest}:
 * <ul>
 *   <li>{@code leadId} (required) — external/source clientId</li>
 *   <li>{@code assignedAgentId} (optional) — agent's source user id (NOT {@code agentId})</li>
 *   <li>{@code firstName}, {@code lastName}, {@code phoneNumber}, {@code country} — optional</li>
 * </ul>
 *
 * <p>No {@code @JsonProperty} names: the {@code /integration/*} contract differs by env — snake_case
 * ({@code lead_id}, {@code assigned_agent_id}) on pre-prod / release, camelCase ({@code leadId},
 * {@code assignedAgentId}) on the stage develop build — so the property naming is chosen at call time
 * by {@code io.example.qa.api.IntegrationJson}. The {@code "leads":[...]} envelope is
 * {@link ImportLeadsRequestBody}; auth is the brand-scoped {@code X-Api-Key} header.
 */
@Value
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ImportLeadRequest {

    /** Required. External/source-system lead id (maps to {@code lead_id} / {@code leadId} in Go). */
    long leadId;

    String firstName;

    String lastName;

    String phoneNumber;

    /**
     * External (source-system) user id of the assigned agent.
     * Maps to {@code assigned_agent_id} / {@code assignedAgentId} in Go (NOT {@code agentId}).
     */
    Long assignedAgentId;

    String country;

    /** Lead rank — set so a {@code rank > N} Rule-Engine queue rule routes the lead into a queue. */
    Integer rank;

    String brandName;

    String status;

    String telegramUsername;

    String marketingSource;

    /**
     * Target lead-queue name (resolved by name + brand). Mutually exclusive with
     * {@code assignedAgentId}: a row carrying both is rejected by the import mutex
     * ({@code integration/service.go:465}).
     */
    String leadQueueName;
}
