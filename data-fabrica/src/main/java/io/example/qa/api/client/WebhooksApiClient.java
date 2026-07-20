package io.example.qa.api.client;

import io.example.qa.api.dto.request.WebhookCreateRequest;
import io.example.qa.api.dto.response.WebhookResponse;
import io.example.qa.config.Config;
import io.qameta.allure.Step;
import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.http.ContentType;

import java.util.List;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.anyOf;
import static org.hamcrest.Matchers.is;

/**
 * RestAssured client for the brand-scoped Webhook endpoints of api (EXAMPLE-346 … EXAMPLE-582). All
 * endpoints are nested under a brand: {@code /brands/{brandId}/integrations/webhooks}. Create / PATCH /
 * delete require an Admin Bearer token; the reads are the API oracle a Webhooks-page UI assertion is
 * cross-checked against.
 * <p>
 * {@code GET .../webhooks} accepts a {@code name} substring filter (the same one the UI filter uses),
 * making {@link #findByName} a reliable, pagination-proof oracle. Note (verified live): a duplicate
 * NAME on {@code POST} returns 500 "Failed to create webhook" — a backend defect — so the UI never
 * POSTs a duplicate; it pre-checks via {@code GET .../webhooks/validate} and shows the inline
 * "Webhook name already exists" / "Webhook url already exists" conflict instead.
 */
public class WebhooksApiClient {

    private String webhooksPath(long brandId) {
        return "/brands/" + brandId + "/integrations/webhooks";
    }

    @Step("API: create webhook {req.name} on brand {brandId}")
    public WebhookResponse create(String bearerToken, long brandId, WebhookCreateRequest req) {
        return given()
                .baseUri(Config.apiBaseUrl())
                .filter(new AllureRestAssured())
                .header("Authorization", "Bearer " + bearerToken)
                .contentType(ContentType.JSON)
                .body(req)
                .when()
                .post(webhooksPath(brandId))
                .then()
                .statusCode(201)
                .extract()
                .as(WebhookResponse.class);
    }

    /** GET .../webhooks/{id} — full webhook entity; the oracle for an edited/toggled webhook's state. */
    @Step("API: GET webhook {webhookId} on brand {brandId}")
    public WebhookResponse getById(String bearerToken, long brandId, String webhookId) {
        return given()
                .baseUri(Config.apiBaseUrl())
                .filter(new AllureRestAssured())
                .header("Authorization", "Bearer " + bearerToken)
                .when()
                .get(webhooksPath(brandId) + "/" + webhookId)
                .then()
                .statusCode(200)
                .extract()
                .as(WebhookResponse.class);
    }

    /**
     * GET .../webhooks?name= — first webhook whose name exactly equals {@code name}, or {@code null}.
     * The oracle a create/delete UI assertion is cross-checked against, independent of pagination.
     */
    @Step("API: GET webhook by name {name} on brand {brandId}")
    public WebhookResponse findByName(String bearerToken, long brandId, String name) {
        List<WebhookResponse> items = given()
                .baseUri(Config.apiBaseUrl())
                .filter(new AllureRestAssured())
                .header("Authorization", "Bearer " + bearerToken)
                .queryParam("page", 1)
                .queryParam("perPage", 100)
                .queryParam("name", name)
                .when()
                .get(webhooksPath(brandId))
                .then()
                .statusCode(200)
                .extract()
                .jsonPath()
                .getList("items", WebhookResponse.class);
        return items.stream().filter(w -> name.equals(w.getName())).findFirst().orElse(null);
    }

    /** PATCH .../webhooks/{id} {enabled} — flips the on/off state (oracle for the toggle test). */
    @Step("API: set webhook {webhookId} enabled={enabled} on brand {brandId}")
    public WebhookResponse setEnabled(String bearerToken, long brandId, String webhookId, boolean enabled) {
        return given()
                .baseUri(Config.apiBaseUrl())
                .filter(new AllureRestAssured())
                .header("Authorization", "Bearer " + bearerToken)
                .contentType(ContentType.JSON)
                .body(WebhookCreateRequest.builder().enabled(enabled).build())
                .when()
                .patch(webhooksPath(brandId) + "/" + webhookId)
                .then()
                .statusCode(200)
                .extract()
                .as(WebhookResponse.class);
    }

    @Step("API: delete webhook {webhookId} on brand {brandId}")
    public void delete(String bearerToken, long brandId, String webhookId) {
        given()
                .baseUri(Config.apiBaseUrl())
                .filter(new AllureRestAssured())
                .header("Authorization", "Bearer " + bearerToken)
                .when()
                .delete(webhooksPath(brandId) + "/" + webhookId)
                .then()
                // best-effort cleanup: 200/204 OK, or 404 if it was already removed
                .statusCode(anyOf(is(200), is(204), is(404)));
    }
}
