package io.example.qa.api.client;

import io.example.qa.api.dto.response.IntegrationResponse;
import io.example.qa.config.Config;
import io.qameta.allure.Step;
import io.qameta.allure.restassured.AllureRestAssured;

import static io.restassured.RestAssured.given;

/**
 * RestAssured client for a brand's Integration Settings endpoint of api (EXAMPLE-127 / EXAMPLE-128) —
 * requires an Admin Bearer token. {@code GET /brands/{brandId}/integration} → 200; its {@code api_key}
 * is the deterministic oracle a UI "API Key" assertion is cross-checked against. (Key generation —
 * {@code POST /brands/{id}/generate-key} — is exercised through the browser by the autotests, not at
 * the API level, so no generate helper lives here.)
 */
public class IntegrationApiClient {

    @Step("API: GET integration settings of brand {brandId}")
    public IntegrationResponse getIntegration(String bearerToken, long brandId) {
        return given()
                .baseUri(Config.apiBaseUrl())
                .filter(new AllureRestAssured())
                .header("Authorization", "Bearer " + bearerToken)
                .when()
                .get("/brands/" + brandId + "/integration")
                .then()
                .statusCode(200)
                .extract()
                .as(IntegrationResponse.class);
    }
}
