package io.example.qa.api.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.Singular;

import java.util.List;

/**
 * Body of {@code POST /leads-queues}, mirroring the app {@code CreateLeadQueueData}: a
 * {@code name} plus the {@code brands} the queue spans. Each brand entry pins the brand id + name and
 * the (here empty) user / SIP-trunk id lists — the autotests attach a queue to a single freshly-seeded
 * brand with no users or trunks, which the backend accepts (verified on pre-prod). The odd-cased keys
 * {@code usersIDs} / {@code sipTrunkIDs} are exactly what the API expects, pinned via {@link JsonProperty}.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LeadQueueCreateRequest {

    @JsonProperty("name")
    private String name;

    @Singular
    @JsonProperty("brands")
    private List<Brand> brands;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Brand {
        @JsonProperty("id")
        private Long id;

        @JsonProperty("name")
        private String name;

        @Singular("userId")
        @JsonProperty("usersIDs")
        private List<Long> usersIDs;

        @Singular("sipTrunkId")
        @JsonProperty("sipTrunkIDs")
        private List<Long> sipTrunkIDs;
    }
}
