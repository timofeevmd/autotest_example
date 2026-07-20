package io.example.qa.api.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

/**
 * Minimal projection of {@code dto.CreateCustomerResponse} returned by
 * {@code POST /customers} (HTTP 201).
 *
 * <p>Full Go struct includes additional fields (DialerId, Status, AgentName, …);
 * {@code @JsonIgnoreProperties(ignoreUnknown = true)} silently drops those.
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class CustomerResponse {
    /** CRM internal id (maps to {@code id int64} in CreateCustomerResponse). */
    private long id;
    /** Source-system (dialer) id. */
    private long dialerId;
    private String firstName;
    private String lastName;
    private String email;
    private String phoneNumber;
    private String country;
    /** Agent external_id assigned to this customer (may be null if unassigned). */
    private Long agentId;
    private Long brandId;
}
