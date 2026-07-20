package io.example.qa.api.client;

import io.example.qa.api.IntegrationJson;
import io.example.qa.api.dto.request.IntegrationFlagsRequest;
import io.example.qa.api.dto.request.ImportUsersRequest;
import io.example.qa.api.dto.request.MapUserRequest;
import io.example.qa.api.dto.response.BrandUserResponse;
import io.example.qa.api.dto.response.GenerateApiKeyResponse;
import io.example.qa.api.dto.response.ImportResponse;
import io.example.qa.api.dto.response.UnmappedAgentResponse;
import io.example.qa.config.Config;
import io.qameta.allure.Step;
import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.http.ContentType;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.anyOf;
import static org.hamcrest.Matchers.is;

/**
 * RestAssured client for the Brand Users endpoints of api (EXAMPLE-198 … EXAMPLE-242):
 * <ul>
 *   <li>seeding helpers: enable users-integration on a brand + generate its {@code X-Api-Key}, then
 *       import source-system users ({@code POST /integration/import-users});</li>
 *   <li>the reads ({@code GET /brands/{id}/users}, {@code .../search-unmapped}) used as the API oracle
 *       a Brand Users UI assertion is cross-checked against;</li>
 *   <li>{@code POST .../users/map} for setting up a mapped state directly.</li>
 * </ul>
 * The list/search reads accept the brand's Admin Bearer token; {@link #importUsers} uses the brand's
 * integration {@code X-Api-Key} (NOT Bearer).
 */
public class BrandUsersApiClient {

    /** POST /brands/{id}/generate-key — (re)generate and return the brand's integration API key. */
    @Step("API: generate integration API key for brand {brandId}")
    public GenerateApiKeyResponse generateApiKey(String bearerToken, long brandId) {
        return given()
                .baseUri(Config.apiBaseUrl())
                .filter(new AllureRestAssured())
                .header("Authorization", "Bearer " + bearerToken)
                .when()
                .post("/brands/" + brandId + "/generate-key")
                .then()
                .statusCode(anyOf(is(200), is(201)))
                .extract()
                .as(GenerateApiKeyResponse.class);
    }

    /** POST /brands/{id}/integrations/enable — turn the users-integration flag on for the brand. */
    @Step("API: enable users-integration on brand {brandId}")
    public void enableUsersIntegration(String bearerToken, long brandId) {
        given()
                .baseUri(Config.apiBaseUrl())
                .filter(new AllureRestAssured())
                .header("Authorization", "Bearer " + bearerToken)
                .config(IntegrationJson.restConfig())
                .contentType(ContentType.JSON)
                .body(IntegrationFlagsRequest.builder()
                        .clientsIntegrationEnabled(false)
                        .usersIntegrationEnabled(true)
                        .build())
                .when()
                .post("/brands/" + brandId + "/integrations/enable")
                .then()
                .statusCode(anyOf(is(200), is(201)));
    }

    /**
     * POST /brands/{id}/integrations/enable — turn clients-integration on for the brand.
     * Required before {@code POST /integration/import-leads} will accept requests
     * (the ImportLeads handler checks {@code brand.ClientsIntegrationEnabled}).
     *
     * <p>Note: the endpoint replaces both flags atomically. This method sets
     * {@code clients_integration_enabled=true} while preserving
     * {@code users_integration_enabled=true} so that leads AND users can be imported
     * on the same brand without one call overwriting the other.
     */
    @Step("API: enable clients-integration (and users) on brand {brandId}")
    public void enableClientsIntegration(String bearerToken, long brandId) {
        given()
                .baseUri(Config.apiBaseUrl())
                .filter(new AllureRestAssured())
                .header("Authorization", "Bearer " + bearerToken)
                .config(IntegrationJson.restConfig())
                .contentType(ContentType.JSON)
                .body(IntegrationFlagsRequest.builder()
                        .clientsIntegrationEnabled(true)
                        .usersIntegrationEnabled(true)
                        .build())
                .when()
                .post("/brands/" + brandId + "/integrations/enable")
                .then()
                .statusCode(anyOf(is(200), is(201)));
    }

    /** POST /integration/import-users — import source-system users with the brand's X-Api-Key. */
    @Step("API: import source-system users (X-Api-Key)")
    public ImportResponse importUsers(String apiKey, ImportUsersRequest request) {
        return given()
                .baseUri(Config.apiBaseUrl())
                .filter(new AllureRestAssured())
                .header("X-Api-Key", apiKey)
                .config(IntegrationJson.restConfig())
                .contentType(ContentType.JSON)
                .body(request)
                .when()
                .post("/integration/import-users")
                .then()
                .statusCode(anyOf(is(200), is(201)))
                .extract()
                .as(ImportResponse.class);
    }

    /** GET /brands/{id}/users — full first page (the oracle for the rendered table rows). */
    @Step("API: GET brand users of brand {brandId}")
    public List<BrandUserResponse> listUsers(String bearerToken, long brandId) {
        return listUsers(bearerToken, brandId, Collections.emptyMap());
    }

    /**
     * GET /brands/{id}/users with arbitrary query params (sort / filter) — the oracle for a sorted or
     * filtered table. Pagination is always sent so the call is robust on every env.
     */
    @Step("API: GET brand users of brand {brandId} with params {params}")
    public List<BrandUserResponse> listUsers(String bearerToken, long brandId, Map<String, Object> params) {
        return given()
                .baseUri(Config.apiBaseUrl())
                .filter(new AllureRestAssured())
                .header("Authorization", "Bearer " + bearerToken)
                .queryParam("page", 1)
                .queryParam("perPage", 100)
                .queryParams(params)
                .when()
                .get("/brands/" + brandId + "/users")
                .then()
                .statusCode(200)
                .extract()
                .jsonPath()
                .getList("items", BrandUserResponse.class);
    }

    /** GET /brands/{id}/users — the single row whose sourceUserId matches, or {@code null}. */
    @Step("API: GET brand user by sourceUserId {sourceUserId} (oracle)")
    public BrandUserResponse findBySourceUserId(String bearerToken, long brandId, long sourceUserId) {
        return listUsers(bearerToken, brandId).stream()
                .filter(u -> u.getSourceUserId() != null && u.getSourceUserId() == sourceUserId)
                .findFirst()
                .orElse(null);
    }

    /** GET /brands/{id}/users/search-unmapped?search= — the oracle for the Map-User search list. */
    @Step("API: search unmapped dialer users of brand {brandId} (search={search})")
    public List<UnmappedAgentResponse> searchUnmapped(String bearerToken, long brandId, String search) {
        return given()
                .baseUri(Config.apiBaseUrl())
                .filter(new AllureRestAssured())
                .header("Authorization", "Bearer " + bearerToken)
                .queryParam("page", 1)
                .queryParam("limit", 100)
                .queryParam("search", search == null ? "" : search)
                .when()
                .get("/brands/" + brandId + "/users/search-unmapped")
                .then()
                .statusCode(200)
                .extract()
                .jsonPath()
                .getList("items", UnmappedAgentResponse.class);
    }

    /** POST /brands/{id}/users/map — map a Dialer user to a source-system user (state setup). */
    @Step("API: map dialerUserId {dialerUserId} to sourceUserId {sourceUserId} on brand {brandId}")
    public void map(String bearerToken, long brandId, long dialerUserId, long sourceUserId) {
        given()
                .baseUri(Config.apiBaseUrl())
                .filter(new AllureRestAssured())
                .header("Authorization", "Bearer " + bearerToken)
                .contentType(ContentType.JSON)
                .body(MapUserRequest.builder().dialerUserId(dialerUserId).sourceUserId(sourceUserId).build())
                .when()
                .post("/brands/" + brandId + "/users/map")
                .then()
                .statusCode(anyOf(is(200), is(201)));
    }
}
