package io.example.qa.api.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Lead profile as returned by {@code GET /leads/{leadId}} — the API oracle a Lead-Profile UI
 * assertion is cross-checked against. Verified against {@code api dto.LeadInfo}
 * (internal/application/dto/lead.go).
 *
 * <p>Key ownership/permission fields:
 * <ul>
 *   <li>{@code agentId} — the EXTERNAL (source-system) id of the assigned agent, {@code null} when
 *       the lead is unassigned. This is what {@code customers.agent_id} stores.</li>
 *   <li>{@code internalAgentId} — the Dialer {@code users.id} of the assignee (FE keys
 *       assigned/unassigned off this); omitted when unassigned.</li>
 *   <li>{@code canAssign} — BE-computed: caller is not Admin, is mapped to the lead's brand, the
 *       lead is unassigned AND the lead is in one of the caller's lead queues.</li>
 *   <li>{@code canCall} — BE-computed call permission.</li>
 * </ul>
 * {@code id} is the INTERNAL customer id (the path id for the profile / assign / unassign calls);
 * {@code clientId} is the external/source lead id sent at import time.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class LeadInfo {

    /** Internal customer id — the path id for GET/assign/unassign. */
    private Long id;

    private String dialerId;

    /** External/source-system lead id (the {@code lead_id} sent at import). */
    private String clientId;

    private String firstName;
    private String lastName;
    private String name;
    private String country;

    private Long brandId;
    private String brandName;

    /** External id of the assignee; {@code null} when unassigned. */
    private Long agentId;

    /** Dialer users.id of the assignee; {@code null}/omitted when unassigned. */
    private Long internalAgentId;

    private String agentName;

    /** Persisted account status ({@code api LeadInfo.Status *StatusResponse}); {@code null} when unset. */
    private StatusInfo status;

    private String marketingSource;
    private Integer rank;

    private Long leadQueueId;
    private String leadQueueName;

    private Long createdAt;

    private boolean canCall;
    private boolean canAssign;

    private boolean telegramAvailable;
    private boolean whatsappAvailable;

    /** Nested account status ({@code api dto.StatusResponse}: id / name / color). */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class StatusInfo {
        private String id;
        private String name;
        private String color;
    }
}
