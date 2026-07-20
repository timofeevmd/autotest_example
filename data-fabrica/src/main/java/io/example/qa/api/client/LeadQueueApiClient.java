package io.example.qa.api.client;

import io.example.qa.api.dto.request.LeadQueueCreateRequest;
import io.example.qa.api.dto.response.LeadQueueListResponse;
import io.example.qa.api.dto.response.LeadQueueResponse;
import io.example.qa.config.Config;
import io.qameta.allure.Step;
import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;

import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.anyOf;
import static org.hamcrest.Matchers.is;

/**
 * RestAssured client for the Lead-Queue endpoints of api (Admin Bearer token). Endpoints verified
 * live on pre-prod (2026-06-24):
 * <ul>
 *   <li>{@code POST /leads-queues} → <b>200</b> with the created queue ({@code id} + {@code leadName} +
 *       {@code brands} + {@code totalLeads}); a queue may be created on a bare brand (empty
 *       {@code usersIDs}/{@code sipTrunkIDs}).</li>
 *   <li>{@code GET /leads-queues} → 200, envelope {@code {items, pageInfo}}.</li>
 *   <li>{@code GET /leads-queues/{id}} → 200, or 404 for an unknown id.</li>
 *   <li>{@code PUT /leads-queues/{id}} → 200 with the updated queue.</li>
 *   <li>{@code DELETE /leads-queues/{id}} → 204.</li>
 *   <li>negative: duplicate name → 400 "name already exists"; no brands → 400 "at least one brand is
 *       required"; name &gt; 64 → 400 "The field 'name' must be at most 64".</li>
 * </ul>
 */
public class LeadQueueApiClient {

    private io.restassured.specification.RequestSpecification base(String token) {
        return given()
                .baseUri(Config.apiBaseUrl())
                .filter(new AllureRestAssured())
                .header("Authorization", "Bearer " + token)
                .contentType(ContentType.JSON);
    }

    @Step("API: create lead queue {req.name}")
    public LeadQueueResponse create(String bearerToken, LeadQueueCreateRequest req) {
        return base(bearerToken).body(req)
                .when().post("/leads-queues")
                .then().statusCode(200)
                .extract().as(LeadQueueResponse.class);
    }

    /** Raw create for negative tests — no status assertion, so the caller can inspect status + error. */
    @Step("API: create lead queue {req.name} (raw, expecting error)")
    public Response createRaw(String bearerToken, LeadQueueCreateRequest req) {
        return base(bearerToken).body(req).when().post("/leads-queues");
    }

    @Step("API: list lead queues {params}")
    public LeadQueueListResponse list(String bearerToken, Map<String, Object> params) {
        var spec = base(bearerToken);
        if (params != null) {
            params.forEach(spec::queryParam);
        }
        return spec.when().get("/leads-queues")
                .then().statusCode(200)
                .extract().as(LeadQueueListResponse.class);
    }

    @Step("API: get lead queue {id}")
    public LeadQueueResponse get(String bearerToken, long id) {
        return base(bearerToken).when().get("/leads-queues/" + id)
                .then().statusCode(200)
                .extract().as(LeadQueueResponse.class);
    }

    /** Status code only — used to assert 404 on an unknown / deleted id. */
    @Step("API: GET lead queue {id} (status only)")
    public int getStatus(String bearerToken, long id) {
        return base(bearerToken).when().get("/leads-queues/" + id).then().extract().statusCode();
    }

    @Step("API: update lead queue {id} -> {req.name}")
    public LeadQueueResponse update(String bearerToken, long id, LeadQueueCreateRequest req) {
        return base(bearerToken).body(req)
                .when().put("/leads-queues/" + id)
                .then().statusCode(200)
                .extract().as(LeadQueueResponse.class);
    }

    @Step("API: delete lead queue {leadQueueId}")
    public void delete(String bearerToken, long leadQueueId) {
        base(bearerToken)
                .when().delete("/leads-queues/" + leadQueueId)
                .then()
                // best-effort cleanup: 200/204 OK, or 404 if it was already removed
                .statusCode(anyOf(is(200), is(204), is(404)));
    }
}
