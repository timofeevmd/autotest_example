package io.example.qa.api.client;

import io.example.qa.config.Config;
import io.qameta.allure.Step;
import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.path.json.JsonPath;

import static io.restassured.RestAssured.given;

/**
 * Thin RestAssured client for {@code GET /countries} (paginated: {@code items[].id/code/countryName},
 * {@code pageInfo}). Country-specific SIP trunks reference countries by their integer id, so a test
 * resolves an ISO-3166 alpha-2 code (e.g. {@code GB}) to its id here rather than hardcoding it
 * (ids differ per environment).
 */
public class CountriesApiClient {

    /** Resolve a country id by its ISO alpha-2 code, scanning the paginated list; -1 if not found. */
    @Step("API: resolve country id for code {code}")
    public long findIdByCode(String bearerToken, String code) {
        int page = 1;
        while (true) {
            JsonPath jp = given()
                    .baseUri(Config.apiBaseUrl())
                    .filter(new AllureRestAssured())
                    .header("Authorization", "Bearer " + bearerToken)
                    .queryParam("page", page)
                    .queryParam("perPage", 100)
                    .when()
                    .get("/countries")
                    .then()
                    .statusCode(200)
                    .extract()
                    .jsonPath();

            for (int i = 0; i < jp.getList("items").size(); i++) {
                if (code.equalsIgnoreCase(jp.getString("items[" + i + "].code"))) {
                    return jp.getLong("items[" + i + "].id");
                }
            }
            int totalPages = jp.getInt("pageInfo.totalPages");
            if (page >= totalPages) {
                return -1;
            }
            page++;
        }
    }
}
