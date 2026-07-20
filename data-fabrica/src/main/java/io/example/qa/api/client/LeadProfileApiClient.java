package io.example.qa.api.client;

import io.example.qa.api.dto.response.LeadInfo;
import io.example.qa.config.Config;
import io.qameta.allure.Step;
import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.response.Response;

import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;

/**
 * RestAssured client for the Lead-Profile endpoints of api (EXAMPLE-2037/2044/2045/2046/2047/2075/
 * 2078/2083). All calls take an explicit Bearer token so a test can act as the Admin, a specific
 * Agent or a Manager — the permission outcome (canAssign / canCall / 403 / 409) is the whole point.
 *
 * <p>Verified routes (api lead.go):
 * <ul>
 *   <li>{@code GET  /leads/{leadId}} — full profile (LeadInfo). 403 cross-brand, 404 unknown.</li>
 *   <li>{@code GET  /leads/callable} — leads the caller may call (agent/manager scoped, Admin 403);
 *       used to resolve a seeded lead's INTERNAL id from its phone.</li>
 *   <li>{@code POST /leads/{leadId}/assign-to-me} — 200 success; 403 brand/role; 409 already assigned.</li>
 *   <li>{@code POST /leads/{leadId}/unassign} — 200 success; 409 already unassigned; 403 brand.</li>
 * </ul>
 */
public class LeadProfileApiClient {

    private io.restassured.specification.RequestSpecification base(String bearerToken) {
        return given()
                .baseUri(Config.apiBaseUrl())
                .filter(new AllureRestAssured())
                .header("Authorization", "Bearer " + bearerToken);
    }

    /** GET /leads/{id} as {@code bearerToken} — typed profile (expects 200). */
    @Step("API: GET lead {leadId} profile")
    public LeadInfo getLead(String bearerToken, long leadId) {
        return base(bearerToken)
                .when().get("/leads/" + leadId)
                .then().statusCode(200)
                .extract().as(LeadInfo.class);
    }

    /** GET /leads/{id} as {@code bearerToken} — raw response (for status/error-body assertions). */
    @Step("API: GET lead {leadId} (raw)")
    public Response getLeadRaw(String bearerToken, long leadId) {
        return base(bearerToken).when().get("/leads/" + leadId).then().extract().response();
    }

    /** POST /leads/{id}/assign-to-me as {@code bearerToken} — raw response. */
    @Step("API: assign-to-me lead {leadId}")
    public Response assignToMe(String bearerToken, long leadId) {
        return base(bearerToken).when().post("/leads/" + leadId + "/assign-to-me").then().extract().response();
    }

    /** POST /leads/{id}/unassign as {@code bearerToken} — raw response. */
    @Step("API: unassign lead {leadId}")
    public Response unassign(String bearerToken, long leadId) {
        return base(bearerToken).when().post("/leads/" + leadId + "/unassign").then().extract().response();
    }

    /** GET /leads/callable as {@code bearerToken} — list of lead maps (ViewLead shape); empty if none. */
    @Step("API: GET callable leads")
    public List<Map<String, Object>> callable(String bearerToken) {
        List<Map<String, Object>> list = base(bearerToken)
                .when().get("/leads/callable")
                .then().statusCode(200)
                .extract().jsonPath().getList("$");
        return list == null ? java.util.Collections.emptyList() : list;
    }

    /**
     * Resolves a seeded lead's INTERNAL customer id from its external {@code clientId} (the
     * {@code lead_id} sent at import), via {@code GET /leads/callable} as the caller — who must be
     * able to call it (i.e. shares its lead queue). {@code ViewLead.clientId} carries the external id;
     * {@code ViewLead.id} is the internal customer id. Returns {@code null} if the lead is not callable.
     */
    @Step("API: resolve internal lead id by clientId {clientId}")
    public Long resolveInternalIdByClientId(String bearerToken, String clientId) {
        for (Map<String, Object> row : callable(bearerToken)) {
            if (clientId.equals(String.valueOf(row.get("clientId")))) {
                Object id = row.get("id");
                return id == null ? null : Long.valueOf(String.valueOf(id));
            }
        }
        return null;
    }
}
