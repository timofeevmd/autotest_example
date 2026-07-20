package io.example.qa.data;

/**
 * Application roles. {@link #apiValue()} is the exact string accepted by the api
 * {@code UserCreateRequest.role} enum (Admin / Manager / Agent).
 */
public enum Role {
    ADMIN("Admin"),
    MANAGER("Manager"),
    AGENT("Agent");

    private final String apiValue;

    Role(String apiValue) {
        this.apiValue = apiValue;
    }

    public String apiValue() {
        return apiValue;
    }
}
