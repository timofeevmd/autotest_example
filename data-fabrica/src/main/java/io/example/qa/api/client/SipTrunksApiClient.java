package io.example.qa.api.client;

import io.example.qa.api.dto.request.SipTrunkCreateRequest;
import io.example.qa.api.dto.response.SipTrunkResponse;
import io.example.qa.config.Config;
import io.qameta.allure.Step;
import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.http.ContentType;

import java.util.List;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.anyOf;
import static org.hamcrest.Matchers.is;

/**
 * RestAssured client for the brand-scoped SIP-trunk (VoIP Settings) endpoints of api
 * (EXAMPLE-930 / EXAMPLE-285 / EXAMPLE-280). All endpoints are nested under a brand: {@code /brands/{brandId}/sip}.
 * Create / PATCH / delete require an Admin Bearer token; the reads are the API oracle a SIP-trunks
 * UI assertion is cross-checked against.
 * <p>
 * Notes (verified live on pre-prod): a trunk name &gt; 16 chars returns HTTP 500 (the EXAMPLE-280 backend
 * bug — the FE blocks it client-side, so UI tests never submit one); a duplicate name returns 400
 * "SIP trunk name already exists for this brand"; phone numbers are validated by libphonenumber, so
 * only real-format E.164 numbers are accepted.
 */
public class SipTrunksApiClient {

    private String sipPath(long brandId) {
        return "/brands/" + brandId + "/sip";
    }

    @Step("API: create SIP trunk {req.name} on brand {brandId}")
    public SipTrunkResponse create(String bearerToken, long brandId, SipTrunkCreateRequest req) {
        return given()
                .baseUri(Config.apiBaseUrl())
                .filter(new AllureRestAssured())
                .header("Authorization", "Bearer " + bearerToken)
                .contentType(ContentType.JSON)
                .body(req)
                .when()
                .post(sipPath(brandId))
                .then()
                .statusCode(201)
                .extract()
                .as(SipTrunkResponse.class);
    }

    // NOTE: a single-trunk GET .../sip/{id} is NOT routed on the backend (returns 404, verified live) —
    // use {@link #findByName} (the list endpoint, filtered by the stable trunk name) as the read oracle.

    /**
     * GET .../sip?name= — first trunk whose name exactly equals {@code name}, or {@code null}.
     * The oracle a create/delete UI assertion is cross-checked against, independent of pagination.
     */
    @Step("API: GET SIP trunk by name {name} on brand {brandId}")
    public SipTrunkResponse findByName(String bearerToken, long brandId, String name) {
        List<SipTrunkResponse> items = given()
                .baseUri(Config.apiBaseUrl())
                .filter(new AllureRestAssured())
                .header("Authorization", "Bearer " + bearerToken)
                .queryParam("page", 1)
                .queryParam("perPage", 100)
                .queryParam("name", name)
                .when()
                .get(sipPath(brandId))
                .then()
                .statusCode(200)
                .extract()
                .jsonPath()
                .getList("items", SipTrunkResponse.class);
        return items.stream().filter(t -> name.equals(t.getName())).findFirst().orElse(null);
    }

    /**
     * GET .../sip?name= — the country NAMES of the trunk whose name equals {@code name} (the list
     * endpoint returns {@code countries: [{id,name,code}]}). The oracle for the multi-country create
     * assertion. Returns an empty list for a global trunk or an unknown name.
     */
    @Step("API: GET country names of SIP trunk {name} on brand {brandId}")
    public List<String> findCountryNames(String bearerToken, long brandId, String name) {
        return given()
                .baseUri(Config.apiBaseUrl())
                .filter(new AllureRestAssured())
                .header("Authorization", "Bearer " + bearerToken)
                .queryParam("page", 1)
                .queryParam("perPage", 100)
                .queryParam("name", name)
                .when()
                .get(sipPath(brandId))
                .then()
                .statusCode(200)
                .extract()
                .jsonPath()
                .getList("items.find { it.name == '" + name + "' }.countries.name", String.class);
    }

    @Step("API: delete SIP trunk {trunkId} on brand {brandId}")
    public void delete(String bearerToken, long brandId, String trunkId) {
        given()
                .baseUri(Config.apiBaseUrl())
                .filter(new AllureRestAssured())
                .header("Authorization", "Bearer " + bearerToken)
                .when()
                .delete(sipPath(brandId) + "/" + trunkId)
                .then()
                // best-effort cleanup: 200/204 OK, or 404 if it was already removed
                .statusCode(anyOf(is(200), is(204), is(404)));
    }
}
