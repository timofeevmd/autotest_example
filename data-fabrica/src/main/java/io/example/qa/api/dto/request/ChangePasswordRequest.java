package io.example.qa.api.dto.request;

import lombok.Builder;
import lombok.Value;

/** POST /users/{userId}/change-password body. Field name is camelCase {@code newPassword}. */
@Value
@Builder
public class ChangePasswordRequest {
    String newPassword;
}
