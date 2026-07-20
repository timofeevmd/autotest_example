package io.example.qa.factory.model;

import lombok.Builder;
import lombok.Value;

/**
 * An immutable source-system (external) user provisioned on a brand for a single test run via
 * {@code POST /integration/import-users}. Carries the {@code sourceUserId} / {@code sourceFullName}
 * shown in the Brand Users table and, when {@code mapped}, the resulting Dialer {@code dialerUserId}
 * and {@code mappingId} (the API oracle anchors for map/unmap assertions).
 */
@Value
@Builder
public class TestBrandUser {
    long brandId;
    long sourceUserId;
    String sourceFullName;
    String firstName;
    String lastName;
    String email;
    /** True when imported with create_internal_user=true (external user + Dialer user + mapping). */
    boolean mapped;
    /** The mapped Dialer user id (null when unmapped). */
    Integer dialerUserId;
    /** The user_mapping id (null when unmapped). */
    Long mappingId;
    /** The application role this user was imported with ({@code Role.apiValue()}: "Agent" / "Manager"). */
    String role;
    /** Source-system id of the manager this user reports to, or null if it is not linked to a manager. */
    Long managerSourceId;
}
