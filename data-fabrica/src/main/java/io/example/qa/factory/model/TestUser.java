package io.example.qa.factory.model;

import io.example.qa.data.Role;
import lombok.Builder;
import lombok.Value;

/**
 * An immutable test user provisioned in Example for a single test run.
 * Carries the credentials the UI test logs in with and the {@code userId} used for cleanup.
 */
@Value
@Builder
public class TestUser {
    Role role;
    int userId;
    String email;
    String password;
    String firstName;
    String lastName;
}
