package io.example.qa.api.client;

import io.example.qa.api.dto.request.BrandCreateRequest;
import io.example.qa.api.dto.response.BrandResponse;
import io.example.qa.config.Config;
import io.qameta.allure.Step;
import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.http.ContentType;

import java.util.List;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.anyOf;
import static org.hamcrest.Matchers.is;

/**
 * RestAssured client for the Brand endpoints of api (all require an Admin Bearer token). The
 * reads serve as the API oracle a Brands-page UI assertion is cross-checked against.
 * <p>
 * Note: {@code GET /brands} accepts a {@code search} query param at the backend even though the
 * Brands list UI exposes no search box — that makes {@link #findByName} a reliable, pagination-proof
 * oracle (the list itself is ordered by {@code name ASC}). Backend rejects names shorter than 3
 * characters with 400 and a duplicate name with 409 Conflict.
 */
public class BrandsApiClient {

    @Step("API: create brand {name}")
    public BrandResponse create(String bearerToken, String name) {
        return given()
                .baseUri(Config.apiBaseUrl())
                .filter(new AllureRestAssured())
                .header("Authorization", "Bearer " + bearerToken)
                .contentType(ContentType.JSON)
                .body(BrandCreateRequest.builder().brand(name).build())
                .when()
                .post("/brands")
                .then()
                .statusCode(201)
                .extract()
                .as(BrandResponse.class);
    }

    /** GET /brands/{id} — full brand entity; the oracle for an edited brand's persisted name. */
    @Step("API: GET brand {brandId}")
    public BrandResponse getById(String bearerToken, long brandId) {
        return given()
                .baseUri(Config.apiBaseUrl())
                .filter(new AllureRestAssured())
                .header("Authorization", "Bearer " + bearerToken)
                .when()
                .get("/brands/" + brandId)
                .then()
                .statusCode(200)
                .extract()
                .as(BrandResponse.class);
    }

    /**
     * GET /brands?search= — first brand whose name exactly equals {@code name}, or {@code null}.
     * The oracle a create/delete UI assertion is cross-checked against, independent of list pagination.
     */
    @Step("API: GET brand by name {name}")
    public BrandResponse findByName(String bearerToken, String name) {
        List<BrandResponse> items = given()
                .baseUri(Config.apiBaseUrl())
                .filter(new AllureRestAssured())
                .header("Authorization", "Bearer " + bearerToken)
                .queryParam("page", 1)
                .queryParam("limit", 100)
                .queryParam("search", name)
                .when()
                .get("/brands")
                .then()
                .statusCode(200)
                .extract()
                .jsonPath()
                .getList("items", BrandResponse.class);
        return items.stream().filter(b -> name.equals(b.getName())).findFirst().orElse(null);
    }

    /** GET /brands (first page, name-ascending) — items[0]; the oracle for the first list card. */
    @Step("API: GET first brand in the list")
    public BrandResponse firstBrand(String bearerToken) {
        return given()
                .baseUri(Config.apiBaseUrl())
                .filter(new AllureRestAssured())
                .header("Authorization", "Bearer " + bearerToken)
                .queryParam("page", 1)
                .queryParam("limit", 50)
                .when()
                .get("/brands")
                .then()
                .statusCode(200)
                .extract()
                .jsonPath()
                .getObject("items[0]", BrandResponse.class);
    }

    @Step("API: delete brand {brandId}")
    public void delete(String bearerToken, long brandId) {
        given()
                .baseUri(Config.apiBaseUrl())
                .filter(new AllureRestAssured())
                .header("Authorization", "Bearer " + bearerToken)
                .when()
                .delete("/brands/" + brandId)
                .then()
                // best-effort cleanup: 200/204 OK, or 404 if it was already removed
                .statusCode(anyOf(is(200), is(204), is(404)));
    }
}
