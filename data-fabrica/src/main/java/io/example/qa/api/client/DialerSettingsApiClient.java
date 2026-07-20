package io.example.qa.api.client;

import io.example.qa.api.dto.request.DialerSettingsUpdateRequest;
import io.example.qa.api.dto.response.DialerSettingsResponse;
import io.example.qa.config.Config;
import io.qameta.allure.Step;
import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.http.ContentType;

import static io.restassured.RestAssured.given;

/**
 * RestAssured client for the GLOBAL Progressive Dialer settings endpoint of api (EXAMPLE-2054):
 * {@code GET/PUT /admin/dialer-settings}. NOT brand-scoped — a single singleton row. Gated behind the
 * {@code FeatureProgressiveEnabled} feature toggle on the backend: returns HTTP 403
 * {@code {"error":"Feature disabled"}} where the flag is off (pre-prod / release), HTTP 200 where it is
 * on (stage). The reads are the API oracle a Progressive Dialer UI assertion is cross-checked against.
 */
public class DialerSettingsApiClient {

    private static final String PATH = "/admin/dialer-settings";

    @Step("API: GET Progressive Dialer settings")
    public DialerSettingsResponse get(String bearerToken) {
        return given()
                .baseUri(Config.apiBaseUrl())
                .filter(new AllureRestAssured())
                .header("Authorization", "Bearer " + bearerToken)
                .when()
                .get(PATH)
                .then()
                .statusCode(200)
                .extract()
                .as(DialerSettingsResponse.class);
    }

    @Step("API: PUT Progressive Dialer settings")
    public DialerSettingsResponse update(String bearerToken, DialerSettingsUpdateRequest req) {
        return given()
                .baseUri(Config.apiBaseUrl())
                .filter(new AllureRestAssured())
                .header("Authorization", "Bearer " + bearerToken)
                .contentType(ContentType.JSON)
                .body(req)
                .when()
                .put(PATH)
                .then()
                .statusCode(200)
                .extract()
                .as(DialerSettingsResponse.class);
    }
}
