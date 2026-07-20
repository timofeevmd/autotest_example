package io.example.qa.factory;

import io.example.qa.api.client.AuthApiClient;
import io.example.qa.api.client.UsersApiClient;
import io.example.qa.api.dto.request.UserCreateRequest;
import io.example.qa.api.dto.response.UserResponse;
import io.example.qa.config.Config;
import io.example.qa.data.Role;
import io.example.qa.factory.model.TestUser;
import io.example.qa.util.Fake;
import io.qameta.allure.Step;

import java.util.ArrayList;
import java.util.List;

/**
 * Fabrica that provisions real Example users (Admin / Manager / Agent) for autotests via the
 * api, combining {@link Fake} for human-readable data with the REST clients.
 * <p>
 * Every created user is tracked so {@link #cleanup()} can delete them after the run. Emails are
 * made unique per run because the backend keeps soft-deleted emails locked in a unique index.
 */
public class UserFactory {

    /** Standard test password (satisfies the API minLength of 8). */
    private static final String PASSWORD = "Test1234!";

    /** Process-wide sequence for collision-proof, identifiable first names (search-unmapped matches by name). */
    private static final java.util.concurrent.atomic.AtomicLong NAME_SEQ =
            new java.util.concurrent.atomic.AtomicLong(System.nanoTime());

    /** A unique, Latin-only first name ("Zqa" + base36) so a name search returns exactly this user. */
    public static String uniqueFirstName() {
        return "Zqa" + Long.toString(NAME_SEQ.incrementAndGet(), 36);
    }

    private final AuthApiClient authApi = new AuthApiClient();
    private final UsersApiClient usersApi = new UsersApiClient();
    private final List<TestUser> created = new ArrayList<>();

    private String adminToken;

    private String adminToken() {
        if (adminToken == null) {
            adminToken = authApi.login(Config.adminEmail(), Config.adminPassword()).getToken();
        }
        return adminToken;
    }

    @Step("Provision a Example test user with role {role}")
    public TestUser create(Role role) {
        String firstName = Fake.get().name().firstName();
        String lastName = Fake.get().name().lastName();
        // Unique per run: a soft-deleted email stays locked in the backend's unique index.
        String email = String.format("qa-auto-%s-%d-%d@example.test",
                role.name().toLowerCase(),
                System.currentTimeMillis(),
                Math.abs(Fake.get().number().randomNumber()));

        UserResponse response = usersApi.create(adminToken(), UserCreateRequest.builder()
                .email(email)
                .firstName(firstName)
                .lastName(lastName)
                .password(PASSWORD)
                .role(role.apiValue())
                .build());

        TestUser user = TestUser.builder()
                .role(role)
                .userId(response.getUserId())
                .email(email)
                .password(PASSWORD)
                .firstName(firstName)
                .lastName(lastName)
                .build();
        created.add(user);
        return user;
    }

    /** Provision a user with EXPLICIT first/last names (e.g. a unique name for a name-search test). */
    @Step("Provision a Example test user [{role}] named {firstName} {lastName}")
    public TestUser create(Role role, String firstName, String lastName) {
        String email = String.format("qa-auto-%s-%d-%d@example.test",
                role.name().toLowerCase(),
                System.currentTimeMillis(),
                Math.abs(Fake.get().number().randomNumber()));

        UserResponse response = usersApi.create(adminToken(), UserCreateRequest.builder()
                .email(email)
                .firstName(firstName)
                .lastName(lastName)
                .password(PASSWORD)
                .role(role.apiValue())
                .build());

        TestUser user = TestUser.builder()
                .role(role)
                .userId(response.getUserId())
                .email(email)
                .password(PASSWORD)
                .firstName(firstName)
                .lastName(lastName)
                .build();
        created.add(user);
        return user;
    }

    public List<TestUser> createAll(Role... roles) {
        List<TestUser> users = new ArrayList<>();
        for (Role role : roles) {
            users.add(create(role));
        }
        return users;
    }

    /** Reads the current first name of a user via API (oracle for edit persistence). */
    public String firstNameOf(int userId) {
        return usersApi.firstNameOf(adminToken(), userId);
    }

    /** GET /users/{id} — the API oracle a UI profile/edit assertion is cross-checked against. */
    @Step("Fetch user {userId} via API (oracle)")
    public UserResponse fetch(int userId) {
        return usersApi.getById(adminToken(), userId);
    }

    /** GET /users?email= — the API oracle a UI table row is cross-checked against. */
    @Step("Fetch user by email {email} via API (oracle)")
    public UserResponse fetchByEmail(String email) {
        return usersApi.findByEmail(adminToken(), email);
    }

    /** Deletes a user found by email — used to clean up users created through the UI. */
    @Step("Delete the user with email {email} (cleanup)")
    public void deleteByEmail(String email) {
        try {
            Integer id = usersApi.findIdByEmail(adminToken(), email);
            if (id != null) {
                usersApi.delete(adminToken(), id);
            }
        } catch (RuntimeException ignored) {
            // best-effort cleanup
        }
    }

    /** All users provisioned by this factory so far — used to report reproduction data on failure. */
    public java.util.List<TestUser> provisioned() {
        return java.util.Collections.unmodifiableList(created);
    }

    @Step("Clean up provisioned test users")
    public void cleanup() {
        for (TestUser user : created) {
            try {
                usersApi.delete(adminToken(), user.getUserId());
            } catch (RuntimeException ignored) {
                // best-effort: never fail a run because cleanup of one user hiccuped
            }
        }
        created.clear();
    }
}
