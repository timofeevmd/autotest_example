package io.example.qa.api.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Envelope of {@code GET /leads-queues}: the page of {@code items} plus {@code pageInfo}. Verified
 * live (pre-prod): {@code {"items":[...],"pageInfo":{page,perPage,total,totalPages,hasNextPage,
 * hasPreviousPage}}}. The oracle a Lead-Queue list / pagination UI assertion is cross-checked against.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class LeadQueueListResponse {
    private List<LeadQueueResponse> items;
    private PageInfo pageInfo;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class PageInfo {
        private Integer page;
        private Integer perPage;
        private Integer total;
        private Integer totalPages;
        private Boolean hasNextPage;
        private Boolean hasPreviousPage;
    }
}
