package io.example.qa.api.client;

import io.example.qa.api.dto.request.CustomerCreateRequest;
import io.example.qa.api.dto.response.CustomerResponse;
import io.example.qa.config.Config;
import io.qameta.allure.Step;
import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.http.ContentType;

import static io.restassured.RestAssured.given;

/**
 * RestAssured client for the {@code /customers} endpoint of api.
 *
 * <p>Verified contract: {@code POST /customers} returns {@code 201 Created} with
 * {@code dto.CreateCustomerResponse} body. Required fields: firstName, lastName, email,
 * phoneNumber, country. Optional: agentId (agent external_id), brandId, statusId.
 */
public class CustomersApiClient {

    /**
     * Creates a CRM customer.
     *
     * @param bearerToken admin (or agent) Bearer token
     * @param req         the create request; email and phoneNumber are required
     * @return the API response (id, dialerId, firstName, lastName, email, phoneNumber, country, agentId, brandId)
     */
    @Step("API: create customer {req.firstName} {req.lastName} (brand {req.brandId})")
    public CustomerResponse create(String bearerToken, CustomerCreateRequest req) {
        return given()
                .baseUri(Config.apiBaseUrl())
                .filter(new AllureRestAssured())
                .header("Authorization", "Bearer " + bearerToken)
                .contentType(ContentType.JSON)
                .body(req)
                .when()
                .post("/customers")
                .then()
                .statusCode(201)
                .extract()
                .as(CustomerResponse.class);
    }

    /**
     * Fetches a single customer by their CRM internal id.
     *
     * @param bearerToken admin Bearer token
     * @param customerId  the customer's internal id (returned as {@code id} from create)
     * @return the customer detail (HTTP 200)
     */
    @Step("API: GET customer {customerId}")
    public CustomerResponse fetchById(String bearerToken, long customerId) {
        return given()
                .baseUri(Config.apiBaseUrl())
                .filter(new AllureRestAssured())
                .header("Authorization", "Bearer " + bearerToken)
                .when()
                .get("/customers/" + customerId)
                .then()
                .statusCode(200)
                .extract()
                .as(CustomerResponse.class);
    }
}
