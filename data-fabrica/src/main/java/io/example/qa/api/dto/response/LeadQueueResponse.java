package io.example.qa.api.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * A Lead Queue as returned by {@code POST/GET/PUT /leads-queues} (and each item of the list endpoint):
 * {@code id} plus {@code leadName} (the queue's display name — the API names the field {@code leadName},
 * not {@code name}), the {@code brands} it spans (each with its assigned {@code sipTrunks} + {@code users})
 * and {@code totalLeads}. The {@code id} is what a Lead-Queue rule set references as its
 * {@code assignToQueue} result and what the brand-scoped cleanup deletes.
 * <p>
 * Verified live (pre-prod): the create/get/put body is exactly this shape; bare-brand create (empty
 * {@code sipTrunks}/{@code users}) is accepted and returns them as {@code null}.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class LeadQueueResponse {
    private Long id;

    /** The queue's display name — the API field is {@code leadName}. */
    @JsonProperty("leadName")
    private String leadName;

    private List<Brand> brands;

    private Integer totalLeads;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Brand {
        private Long id;
        private String name;
        private List<TrunkRef> sipTrunks;
        private List<UserRef> users;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class TrunkRef {
        private Long id;
        private String name;
        private List<CountryRef> countries;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class CountryRef {
        private Long id;
        private String name;
        private String code;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class UserRef {
        private Long id;
        @JsonProperty("first_name")
        private String firstName;
        @JsonProperty("last_name")
        private String lastName;
        @JsonProperty("full_name")
        private String fullName;
    }
}
