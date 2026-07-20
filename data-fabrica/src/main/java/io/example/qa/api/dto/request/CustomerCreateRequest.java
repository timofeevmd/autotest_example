package io.example.qa.api.dto.request;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Value;

/**
 * Request payload for {@code POST /customers}.
 *
 * <p><b>Verified contract (api {@code dto.CreateCustomerRequest}):</b>
 * <ul>
 *   <li>{@code firstName}   — required, 1..255 chars</li>
 *   <li>{@code lastName}    — required, 1..255 chars</li>
 *   <li>{@code email}       — required, valid email, top-level (NOT nested under {@code contacts})</li>
 *   <li>{@code phoneNumber} — required, 1..20 chars</li>
 *   <li>{@code country}     — required, ISO alpha-2 code (2..100 chars)</li>
 *   <li>{@code agentId}     — optional; holds the agent's <b>external_id</b> (source-system id),
 *                             NOT the Dialer internal user id</li>
 *   <li>{@code brandId}     — optional; uint (mapped to Long here)</li>
 *   <li>{@code statusId}    — optional; string UUID of a Dialer status</li>
 * </ul>
 *
 * <p>Success response: HTTP {@code 201 Created} with body {@code dto.CreateCustomerResponse}.
 */
@Value
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CustomerCreateRequest {
    String firstName;
    String lastName;
    /** Top-level field — NOT nested in a contacts object. Required by the backend. */
    String email;
    /** Required by the backend (min=1, max=20). E.g. "+447700900001". */
    String phoneNumber;
    String country;
    /** Agent external_id (source-system id), not the Dialer internal user id. */
    Long agentId;
    Long brandId;
    /** Optional Dialer status UUID. */
    String statusId;
}
