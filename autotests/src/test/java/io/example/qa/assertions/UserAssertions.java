package io.example.qa.assertions;

import io.example.qa.api.dto.response.UserResponse;
import io.example.qa.factory.model.TestUser;
import org.testng.asserts.SoftAssert;

import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Reusable assertions over the {@code GET /users} DTO ({@link UserResponse}) — the UI↔API oracle for
 * a freshly created/seeded user. Extracted from the per-test copies in UsersList / UsersFilter /
 * UserCreate so the full-state check lives in ONE place and grows consistently.
 */
public final class UserAssertions {

    private UserAssertions() {
    }

    /** The DTO equals the seeded {@link TestUser} (known userId), field by field. */
    public static void assertFreshUserMatches(UserResponse api, TestUser expected) {
        SoftAssert softly = new SoftAssert();
        softly.assertNotNull(api, "user from GET /users");
        softly.assertEquals(api.getUserId(), (Integer) expected.getUserId(), "userId");
        assertFreshUserFields(api, expected.getFirstName(), expected.getLastName(),
                expected.getEmail(), expected.getRole().apiValue());
        softly.assertAll();
    }

    /** The DTO has the expected mutable state (userId only asserted present — created through the UI). */
    public static void assertFreshUserMatches(UserResponse api, String firstName, String lastName,
                                              String email, String role) {
        SoftAssert softly = new SoftAssert();
        softly.assertNotNull(api, "user from GET /users");
        softly.assertNotNull(api.getUserId(), "userId");
        assertFreshUserFields(api, firstName, lastName, email, role);
        softly.assertAll();
    }

    private static void assertFreshUserFields(UserResponse api, String firstName, String lastName,
                                              String email, String role) {
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(api.getFirstName(), firstName, "firstName");
        softly.assertEquals(api.getLastName(), lastName, "lastName");
        softly.assertEquals(api.getEmail(), email, "email");
        softly.assertEquals(api.getRole(), role, "role");
        softly.assertTrue(api.getIsActive(), "isActive");
        softly.assertNull(api.getBrand(), "brand (none assigned at creation)");
        assertTimestamps(api.getCreatedAt(), api.getUpdatedAt());
        softly.assertAll();
    }

    /**
     * createdAt/updatedAt are real ISO-8601 timestamps and ordered — createdAt no later than updatedAt
     * (a stronger oracle than "not blank": catches a malformed or swapped audit field).
     */
    public static void assertTimestamps(String createdAt, String updatedAt) {
        OffsetDateTime created = parseTimestamp(createdAt, "createdAt");
        OffsetDateTime updated = parseTimestamp(updatedAt, "updatedAt");
        assertThat(created).as("createdAt must be <= updatedAt").isBeforeOrEqualTo(updated);
    }

    private static OffsetDateTime parseTimestamp(String value, String field) {
        assertThat(value).as(field).isNotBlank();
        try {
            return OffsetDateTime.parse(value);
        } catch (RuntimeException e) {
            throw new AssertionError(field + " is not an ISO-8601 timestamp: '" + value + "'", e);
        }
    }
}
