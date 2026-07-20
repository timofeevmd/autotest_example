package io.example.qa.api.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.Singular;

import java.util.List;

/**
 * Body wrapper of {@code POST /integration/import-users} (api {@code ImportUsersRequest}) — a
 * {@code users} array of {@link ImportUserRequest}. Sent with the brand's {@code X-Api-Key} header
 * (NOT Bearer auth).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ImportUsersRequest {
    @Singular
    private List<ImportUserRequest> users;
}
