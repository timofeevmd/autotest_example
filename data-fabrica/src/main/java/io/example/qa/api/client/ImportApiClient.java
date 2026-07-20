package io.example.qa.api.client;

import io.example.qa.api.IntegrationJson;
import io.example.qa.api.dto.request.ImportLeadRequest;
import io.example.qa.api.dto.request.ImportLeadsRequestBody;
import io.example.qa.api.dto.response.ImportLeadsResponse;
import io.example.qa.config.Config;
import io.qameta.allure.Step;
import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.http.ContentType;

import java.util.List;

import static io.restassured.RestAssured.given;

/**
 * RestAssured client for the lead-import integration endpoint of api.
 *
 * <p>Verified contract (2026-06-25):
 * <ul>
 *   <li>Path: {@code POST /integration/import-leads}</li>
 *   <li>Auth: {@code X-Api-Key} header (brand-scoped integration key) — same header used by
 *       {@code BrandUsersApiClient.importUsers}.</li>
 *   <li>Body: {@code {"leads":[...]}} envelope (NOT a bare JSON array) — see
 *       {@link ImportLeadsRequestBody}.</li>
 *   <li>Success status: {@code 200 OK}.</li>
 *   <li>Response: {@link ImportLeadsResponse} with {@code created} / {@code updated} / {@code failed}
 *       (NOT "imported") — see {@code dto.ImportLeadsResponse} in integration.go.</li>
 * </ul>
 *
 * Sources verified against:
 * <ul>
 *   <li>{@code api/internal/application/dto/integration.go} — {@code ImportLeadRequest} /
 *       {@code ImportLeadsRequest} / {@code ImportLeadsResponse} structs</li>
 *   <li>{@code api/internal/application/controllers/base.go} — route registration
 *       {@code integration.POST("/import-leads", ...)} on the {@code integrationAuth} group
 *       (brand-scoped X-Api-Key middleware)</li>
 *   <li>{@code api/internal/application/controllers/integration.go} — handler returns
 *       {@code c.JSON(http.StatusOK, response)}</li>
 *   <li>{@code data-fabrica/.../api/client/BrandUsersApiClient.java} — header name {@code "X-Api-Key"}</li>
 * </ul>
 */
public class ImportApiClient {

    /**
     * POST /integration/import-leads — import one or more leads for the brand owning {@code apiKey}.
     *
     * @param apiKey brand-scoped integration {@code X-Api-Key}
     * @param leads  one or more lead records; at least one required
     * @return the server response with {@code created} / {@code updated} / {@code failed} counts
     */
    @Step("API: import leads via integration (X-Api-Key)")
    public ImportLeadsResponse importLeads(String apiKey, List<ImportLeadRequest> leads) {
        ImportLeadsRequestBody body = ImportLeadsRequestBody.builder()
                .leads(leads)
                .build();

        return given()
                .baseUri(Config.apiBaseUrl())
                .filter(new AllureRestAssured())
                .header("X-Api-Key", apiKey)
                .config(IntegrationJson.restConfig())
                .contentType(ContentType.JSON)
                .body(body)
                .when()
                .post("/integration/import-leads")
                .then()
                .statusCode(200)
                .extract()
                .as(ImportLeadsResponse.class);
    }
}
