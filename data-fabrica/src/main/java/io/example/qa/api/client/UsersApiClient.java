package io.example.qa.api.client;

import io.example.qa.api.dto.request.ChangePasswordRequest;
import io.example.qa.api.dto.request.UserCreateRequest;
import io.example.qa.api.dto.response.UserResponse;
import io.example.qa.config.Config;
import io.qameta.allure.Step;
import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.http.ContentType;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.anyOf;
import static org.hamcrest.Matchers.is;

/**
 * RestAssured client for the Users endpoints of api. All calls require an admin Bearer token
 * and are attached to the Allure report. The {@code getById} / {@code findByEmail} reads serve as
 * the API oracle that UI assertions are cross-checked against.
 */
public class UsersApiClient {

    @Step("API: create user [{request.role}] {request.email}")
    public UserResponse create(String bearerToken, UserCreateRequest request) {
        return given()
                .baseUri(Config.apiBaseUrl())
                .filter(new AllureRestAssured())
                .header("Authorization", "Bearer " + bearerToken)
                .contentType(ContentType.JSON)
                .body(request)
                .when()
                .post("/users")
                .then()
                .statusCode(201)
                .extract()
                .as(UserResponse.class);
    }

    /** GET /users/{id} — full user entity; the oracle for profile/edit UI assertions. */
    @Step("API: GET user {userId}")
    public UserResponse getById(String bearerToken, int userId) {
        return given()
                .baseUri(Config.apiBaseUrl())
                .filter(new AllureRestAssured())
                .header("Authorization", "Bearer " + bearerToken)
                .when()
                .get("/users/" + userId)
                .then()
                .statusCode(200)
                .extract()
                .as(UserResponse.class);
    }

    /**
     * GET /users?email= — first matching user, or {@code null} if none; the oracle for table rows.
     * Pre-prod enforces mandatory pagination ({@code page}/{@code perPage} ≥ 1), so they are always sent.
     */
    @Step("API: GET user by email {email}")
    public UserResponse findByEmail(String bearerToken, String email) {
        return given()
                .baseUri(Config.apiBaseUrl())
                .filter(new AllureRestAssured())
                .header("Authorization", "Bearer " + bearerToken)
                .queryParam("page", 1)
                .queryParam("perPage", 50)
                .queryParam("email", email)
                .when()
                .get("/users")
                .then()
                .statusCode(200)
                .extract()
                .jsonPath()
                .getObject("items[0]", UserResponse.class);
    }

    @Step("API: find user id by email {email}")
    public Integer findIdByEmail(String bearerToken, String email) {
        UserResponse user = findByEmail(bearerToken, email);
        return user == null ? null : user.getUserId();
    }

    /** Reads the current first name of a user via API (oracle for edit persistence). */
    @Step("API: read first name of user {userId}")
    public String firstNameOf(String bearerToken, int userId) {
        return getById(bearerToken, userId).getFirstName();
    }

    @Step("API: delete user {userId}")
    public void delete(String bearerToken, int userId) {
        given()
                .baseUri(Config.apiBaseUrl())
                .filter(new AllureRestAssured())
                .header("Authorization", "Bearer " + bearerToken)
                .when()
                .delete("/users/" + userId)
                .then()
                // best-effort cleanup: 200 OK, or 404 if it was already removed
                .statusCode(anyOf(is(200), is(204), is(404)));
    }

    @Step("API: change password for user {userId}")
    public void changePassword(String bearerToken, long userId, String newPassword) {
        given()
                .baseUri(Config.apiBaseUrl())
                .filter(new AllureRestAssured())
                .header("Authorization", "Bearer " + bearerToken)
                .contentType(ContentType.JSON)
                .body(ChangePasswordRequest.builder().newPassword(newPassword).build())
                .when()
                .post("/users/" + userId + "/change-password")
                .then()
                .statusCode(anyOf(is(200), is(204)));
    }
}
