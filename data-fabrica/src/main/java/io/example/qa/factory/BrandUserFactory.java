package io.example.qa.factory;

import io.example.qa.api.client.AuthApiClient;
import io.example.qa.api.client.BrandUsersApiClient;
import io.example.qa.api.dto.request.ImportUserRequest;
import io.example.qa.api.dto.request.ImportUsersRequest;
import io.example.qa.api.dto.response.BrandUserResponse;
import io.example.qa.api.dto.response.ImportResponse;
import io.example.qa.api.dto.response.UnmappedAgentResponse;
import io.example.qa.config.Config;
import io.example.qa.data.Role;
import io.example.qa.factory.model.TestBrandUser;
import io.example.qa.util.Fake;
import io.qameta.allure.Step;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Fabrica that provisions source-system (external) users on a brand for the Brand Users autotests
 * (EXAMPLE-198 … EXAMPLE-242), via the api integration flow:
 * <ol>
 *   <li>{@link #enableIntegration(long)} — generate the brand's {@code X-Api-Key} and turn the
 *       users-integration flag on (lazily cached per brand);</li>
 *   <li>{@link #importMapped(long)} / {@link #importUnmapped(long)} — import a source user with
 *       {@code create_internal_user} true (external + Dialer user + mapping) or false (external only).</li>
 * </ol>
 * The reads ({@link #listUsers}, {@link #findBySourceUserId}, {@link #searchUnmapped}) are the API
 * oracle a UI assertion is cross-checked against. No explicit cleanup is needed: external users and
 * mappings are removed when the host brand is deleted by {@code BrandFactory}; unmapped Agents are
 * provisioned via {@code UserFactory} and cleaned up there.
 */
public class BrandUserFactory {

    /** Process-wide unique sequence (nanoTime-seeded) → collision-proof source ids across parallel classes. */
    private static final AtomicLong SEQ = new AtomicLong(System.nanoTime());

    private final AuthApiClient authApi = new AuthApiClient();
    private final BrandUsersApiClient brandUsersApi = new BrandUsersApiClient();
    private final List<TestBrandUser> created = new ArrayList<>();
    /** brandId → integration X-Api-Key (generated + enabled once per brand). */
    private final Map<Long, String> apiKeyByBrand = new ConcurrentHashMap<>();

    private String adminToken;

    public String adminToken() {
        if (adminToken == null) {
            adminToken = authApi.login(Config.adminEmail(), Config.adminPassword()).getToken();
        }
        return adminToken;
    }

    /** A positive, collision-proof source-system user id (bounded so it stays a plausible external id). */
    private static long uniqueSourceId() {
        return 100_000_000L + (Math.abs(SEQ.incrementAndGet()) % 900_000_000L);
    }

    /** Enable users-integration on the brand and return its X-Api-Key (generated + cached once). */
    @Step("Enable users-integration + generate X-Api-Key for brand {brandId}")
    public String enableIntegration(long brandId) {
        return apiKeyByBrand.computeIfAbsent(brandId, id -> {
            String key = brandUsersApi.generateApiKey(adminToken(), id).getApiKey();
            brandUsersApi.enableUsersIntegration(adminToken(), id);
            return key;
        });
    }

    /** Import a MAPPED Agent (external + Dialer user + mapping) and resolve its ids. */
    @Step("Provision a MAPPED source-system user (Agent) on brand {brandId}")
    public TestBrandUser importMapped(long brandId) {
        return importExternal(brandId, true, Role.AGENT, null);
    }

    /** Import an UNMAPPED Agent (external only — empty Dialer columns in the table). */
    @Step("Provision an UNMAPPED source-system user (Agent) on brand {brandId}")
    public TestBrandUser importUnmapped(long brandId) {
        return importExternal(brandId, false, Role.AGENT, null);
    }

    /** Import a MAPPED Manager ({@code is_manager=true} → external + Dialer user + mapping, role Manager). */
    @Step("Provision a MAPPED Manager on brand {brandId}")
    public TestBrandUser importManager(long brandId) {
        return importExternal(brandId, true, Role.MANAGER, null);
    }

    /**
     * Import a MAPPED Agent linked to the manager whose source id is {@code managerSourceId} (the import
     * writes the {@code manager_relations} row). The manager must already be imported on this brand.
     */
    @Step("Provision a MAPPED Agent under manager {managerSourceId} on brand {brandId}")
    public TestBrandUser importAgentUnderManager(long brandId, Long managerSourceId) {
        return importExternal(brandId, true, Role.AGENT, managerSourceId);
    }

    private TestBrandUser importExternal(long brandId, boolean mapped, Role role, Long managerSourceId) {
        String apiKey = enableIntegration(brandId);
        long sourceUserId = uniqueSourceId();
        String firstName = Fake.get().name().firstName();
        String lastName = Fake.get().name().lastName();
        String sourceFullName = firstName + " " + lastName;
        String email = String.format("qa-src-%d-%d@example.test",
                System.currentTimeMillis(), Math.abs(Fake.get().number().randomNumber()));

        ImportResponse response = brandUsersApi.importUsers(apiKey, ImportUsersRequest.builder()
                .user(ImportUserRequest.builder()
                        .sourceUserId(sourceUserId)
                        .sourceFullName(sourceFullName)
                        .firstName(firstName)
                        .lastName(lastName)
                        .email(email)
                        .createInternalUser(mapped)
                        .isManager(role == Role.MANAGER)
                        .managerSourceId(managerSourceId)
                        .build())
                .build());
        if (response.getFailed() > 0) {
            throw new IllegalStateException("import-users failed for sourceUserId " + sourceUserId
                    + ": " + response.getErrors());
        }

        TestBrandUser.TestBrandUserBuilder builder = TestBrandUser.builder()
                .brandId(brandId)
                .sourceUserId(sourceUserId)
                .sourceFullName(sourceFullName)
                .firstName(firstName)
                .lastName(lastName)
                .email(email)
                .mapped(mapped)
                .role(role.apiValue())
                .managerSourceId(managerSourceId);

        if (mapped) {
            // Resolve the Dialer userId + mappingId the import created (the oracle anchors).
            BrandUserResponse row = findBySourceUserId(brandId, sourceUserId);
            if (row != null) {
                builder.dialerUserId(row.getUserId()).mappingId(row.getMappingId());
            }
        }
        TestBrandUser user = builder.build();
        created.add(user);
        return user;
    }

    // --- API oracles ---

    /** GET /brands/{id}/users — all rows (the oracle for the rendered table). */
    public List<BrandUserResponse> listUsers(long brandId) {
        return brandUsersApi.listUsers(adminToken(), brandId);
    }

    /** GET /brands/{id}/users with sort/filter params — the oracle for a sorted/filtered table. */
    public List<BrandUserResponse> listUsers(long brandId, Map<String, Object> params) {
        return brandUsersApi.listUsers(adminToken(), brandId, params);
    }

    /** GET /brands/{id}/users — the single row for {@code sourceUserId}, or null. */
    public BrandUserResponse findBySourceUserId(long brandId, long sourceUserId) {
        return brandUsersApi.findBySourceUserId(adminToken(), brandId, sourceUserId);
    }

    /** GET /brands/{id}/users/search-unmapped?search= — the oracle for the Map-User search list. */
    public List<UnmappedAgentResponse> searchUnmapped(long brandId, String search) {
        return brandUsersApi.searchUnmapped(adminToken(), brandId, search);
    }

    /** All source-system users provisioned so far — surfaced as reproduction data on failure. */
    public List<TestBrandUser> provisioned() {
        return java.util.Collections.unmodifiableList(created);
    }
}
