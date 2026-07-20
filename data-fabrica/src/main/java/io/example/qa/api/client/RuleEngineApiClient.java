package io.example.qa.api.client;

import io.example.qa.api.dto.request.RuleSetCreateRequest;
import io.example.qa.api.dto.response.RuleSetResponse;
import io.example.qa.config.Config;
import io.qameta.allure.Step;
import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.http.ContentType;

import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.anyOf;
import static org.hamcrest.Matchers.is;

/**
 * RestAssured client for the brand-scoped Rule Engine endpoints of api (EXAMPLE-1426 / EXAMPLE-1562 /
 * EXAMPLE-1563). All endpoints are nested under {@code /brands/{brandId}/rule-engine} and require an Admin
 * Bearer token. The reads are the API oracle a Rule Engine UI assertion is cross-checked against.
 * <p>
 * Verified quirks the client encodes: {@code POST .../ruleset} returns <b>200</b> (not 201);
 * {@code GET .../ruleset-list} returns a <b>bare JSON array</b> (not an {@code items} envelope) and is
 * pre-sorted by {@code priority ASC}, filtered by the {@code type} query param
 * ({@code status|ranking|lead_queue}); delete returns 204.
 */
public class RuleEngineApiClient {

    private String basePath(long brandId) {
        return "/brands/" + brandId + "/rule-engine";
    }

    @Step("API: create {req.ruleType} rule set {req.name} on brand {brandId}")
    public RuleSetResponse create(String bearerToken, long brandId, RuleSetCreateRequest req) {
        return given()
                .baseUri(Config.apiBaseUrl())
                .filter(new AllureRestAssured())
                .header("Authorization", "Bearer " + bearerToken)
                .contentType(ContentType.JSON)
                .body(req)
                .when()
                .post(basePath(brandId) + "/ruleset")
                .then()
                .statusCode(200)
                .extract()
                .as(RuleSetResponse.class);
    }

    /** GET .../ruleset-list?type= — all rule sets of {@code type} on the brand, priority-ASC (oracle). */
    @Step("API: list {type} rule sets on brand {brandId}")
    public List<RuleSetResponse> list(String bearerToken, long brandId, String type) {
        return given()
                .baseUri(Config.apiBaseUrl())
                .filter(new AllureRestAssured())
                .header("Authorization", "Bearer " + bearerToken)
                .queryParam("type", type)
                .when()
                .get(basePath(brandId) + "/ruleset-list")
                .then()
                .statusCode(200)
                .extract()
                .jsonPath()
                .getList("", RuleSetResponse.class);
    }

    /** First rule set of {@code type} whose name exactly equals {@code name}, or {@code null} (oracle). */
    @Step("API: find {type} rule set by name {name} on brand {brandId}")
    public RuleSetResponse findByName(String bearerToken, long brandId, String type, String name) {
        return list(bearerToken, brandId, type).stream()
                .filter(rs -> name.equals(rs.getName()))
                .findFirst()
                .orElse(null);
    }

    @Step("API: delete rule set {ruleSetId} on brand {brandId}")
    public void delete(String bearerToken, long brandId, long ruleSetId) {
        given()
                .baseUri(Config.apiBaseUrl())
                .filter(new AllureRestAssured())
                .header("Authorization", "Bearer " + bearerToken)
                .when()
                .delete(basePath(brandId) + "/ruleset/" + ruleSetId)
                .then()
                // best-effort cleanup: 200/204 OK, or 404 if it was already removed
                .statusCode(anyOf(is(200), is(204), is(404)));
    }

    /** PATCH .../ruleset/{id}/priority {priority} — drag-drop persistence; re-normalizes the type's order. */
    @Step("API: set rule set {ruleSetId} priority={priority} on brand {brandId}")
    public void setPriority(String bearerToken, long brandId, long ruleSetId, int priority) {
        given()
                .baseUri(Config.apiBaseUrl())
                .filter(new AllureRestAssured())
                .header("Authorization", "Bearer " + bearerToken)
                .contentType(ContentType.JSON)
                .body(Map.of("priority", priority))
                .when()
                .patch(basePath(brandId) + "/ruleset/" + ruleSetId + "/priority")
                .then()
                .statusCode(anyOf(is(200), is(204)));
    }

    /** PATCH .../ruleset/{id}/activation {isActive} — flips Active/Inactive (oracle for the toggle test). */
    @Step("API: set rule set {ruleSetId} isActive={isActive} on brand {brandId}")
    public void setActivation(String bearerToken, long brandId, long ruleSetId, boolean isActive) {
        given()
                .baseUri(Config.apiBaseUrl())
                .filter(new AllureRestAssured())
                .header("Authorization", "Bearer " + bearerToken)
                .contentType(ContentType.JSON)
                .body(Map.of("isActive", isActive))
                .when()
                .patch(basePath(brandId) + "/ruleset/" + ruleSetId + "/activation")
                .then()
                .statusCode(anyOf(is(200), is(204)));
    }
}
