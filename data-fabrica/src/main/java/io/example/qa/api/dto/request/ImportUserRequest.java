package io.example.qa.api.dto.request;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * One source-system user in the body of {@code POST /integration/import-users} (api
 * {@code ImportUserRequest}). This is how an autotest seeds the source-system (external) users the
 * Brand Users page lists and maps.
 * <p>
 * No {@code @JsonProperty} names: the {@code /integration/*} contract differs by env — snake_case
 * ({@code source_user_id}) on pre-prod / release, camelCase ({@code sourceUserId}) on the stage
 * develop build — so the property naming is chosen at call time by
 * {@code io.example.qa.api.IntegrationJson}.
 * <p>
 * {@code createInternalUser} drives the resulting state: {@code true} (the backend default) creates the
 * external user PLUS a Dialer user PLUS a mapping (so the source user is MAPPED); {@code false} creates
 * only the external user (so it is UNMAPPED and shown with empty Dialer columns).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ImportUserRequest {
    private long sourceUserId;
    private String sourceFullName;
    private String firstName;
    private String lastName;
    private String email;
    private Boolean createInternalUser;
    private Boolean isManager;

    /**
     * Source-system id of the manager this user reports to (api resolves it to an internal user id
     * and writes a {@code manager_relations} row). Use this to link an imported AGENT to a manager that
     * was imported earlier in the same run. Omitted from the JSON when null.
     */
    private Long managerSourceId;

    /** Array variant of {@link #managerSourceId} when a user reports to several managers. Omitted when null. */
    private List<Long> managerSourceIds;
}
