package io.example.qa.api.client;

import io.example.qa.api.dto.request.LoginRequest;
import io.example.qa.api.dto.response.LoginResponse;
import io.example.qa.config.Config;
import io.qameta.allure.Step;
import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.http.ContentType;

import static io.restassured.RestAssured.given;

/**
 * Thin RestAssured client for the Authentication endpoint of api.
 * Foundation for API-level tests and for fast (UI-bypass) authentication used as a precondition
 * in UI/E2E scenarios. Every call is attached to the Allure report via {@link AllureRestAssured}.
 */
public class AuthApiClient {

    @Step("API: authenticate {email}")
    public LoginResponse login(String email, String password) {
        return given()
                .baseUri(Config.apiBaseUrl())
                .filter(new AllureRestAssured())
                .contentType(ContentType.JSON)
                .body(LoginRequest.builder().email(email).password(password).build())
                .when()
                .post("/auth")
                .then()
                .statusCode(200)
                .extract()
                .as(LoginResponse.class);
    }
}
