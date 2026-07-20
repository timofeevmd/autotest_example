package io.example.qa.api.client;

import io.example.qa.api.dto.request.StatusCreateRequest;
import io.example.qa.api.dto.response.StatusResponse;
import io.example.qa.config.Config;
import io.qameta.allure.Step;
import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.http.ContentType;

import java.util.List;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.anyOf;
import static org.hamcrest.Matchers.is;

/**
 * RestAssured client for the Dialer-status endpoints of api. Create/update/delete require an
 * Admin Bearer token; the reads are the API oracle a Statuses-page UI assertion is cross-checked
 * against. {@code GET /statuses} accepts a {@code search} substring param (the same one the UI search
 * box uses), making {@link #findByName} a reliable, pagination-proof oracle. A duplicate name is
 * rejected with 409 and a status assigned to customers cannot be deleted (409).
 */
public class StatusesApiClient {

    @Step("API: create status {name} ({color})")
    public StatusResponse create(String bearerToken, String name, String color) {
        return given()
                .baseUri(Config.apiBaseUrl())
                .filter(new AllureRestAssured())
                .header("Authorization", "Bearer " + bearerToken)
                .contentType(ContentType.JSON)
                .body(StatusCreateRequest.builder().name(name).color(color).build())
                .when()
                .post("/statuses")
                .then()
                .statusCode(201)
                .extract()
                .as(StatusResponse.class);
    }

    /** GET /statuses/{id} — the oracle for an edited status's persisted name/color. */
    @Step("API: GET status {statusId}")
    public StatusResponse getById(String bearerToken, String statusId) {
        return given()
                .baseUri(Config.apiBaseUrl())
                .filter(new AllureRestAssured())
                .header("Authorization", "Bearer " + bearerToken)
                .when()
                .get("/statuses/" + statusId)
                .then()
                .statusCode(200)
                .extract()
                .as(StatusResponse.class);
    }

    /** GET /statuses?search= — first status whose name exactly equals {@code name}, or {@code null}. */
    @Step("API: GET status by name {name}")
    public StatusResponse findByName(String bearerToken, String name) {
        List<StatusResponse> items = given()
                .baseUri(Config.apiBaseUrl())
                .filter(new AllureRestAssured())
                .header("Authorization", "Bearer " + bearerToken)
                .queryParam("page", 1)
                .queryParam("perPage", 100)
                .queryParam("search", name)
                .when()
                .get("/statuses")
                .then()
                .statusCode(200)
                .extract()
                .jsonPath()
                .getList("items", StatusResponse.class);
        return items.stream().filter(s -> name.equals(s.getName())).findFirst().orElse(null);
    }

    @Step("API: delete status {statusId}")
    public void delete(String bearerToken, String statusId) {
        given()
                .baseUri(Config.apiBaseUrl())
                .filter(new AllureRestAssured())
                .header("Authorization", "Bearer " + bearerToken)
                .when()
                .delete("/statuses/" + statusId)
                .then()
                // best-effort cleanup: 200 OK, or 404 if it was already removed
                .statusCode(anyOf(is(200), is(204), is(404)));
    }
}
