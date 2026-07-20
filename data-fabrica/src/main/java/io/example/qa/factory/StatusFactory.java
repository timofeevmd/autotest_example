package io.example.qa.factory;

import io.example.qa.api.client.AuthApiClient;
import io.example.qa.api.client.StatusesApiClient;
import io.example.qa.api.dto.response.StatusResponse;
import io.example.qa.config.Config;
import io.example.qa.factory.model.TestStatus;
import io.qameta.allure.Step;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Fabrica that provisions real Example dialer statuses for autotests via the api (the
 * executable analog of a Postman seed). Status names are generated to satisfy ALL constraints at
 * once: 1–64 characters, Latin letters + digits only (so neither the allowed-charset nor the
 * no-consecutive-special-characters rule is tripped), unique per run, and digit-prefixed so they
 * sort to page 1 of the name-ascending table. Colours are valid hex.
 */
public class StatusFactory {

    /** Default seed colour — a valid hex the backend's {@code hexcolor} validation accepts. */
    public static final String DEFAULT_COLOR = "#0090FF";

    /** The colour the app Create-Status form pre-selects when opened (red). */
    public static final String FE_DEFAULT_NEW_STATUS_COLOR = "#FF2300";

    /** Process-wide unique sequence (seeded from nanoTime) — collision-proof across parallel classes. */
    private static final AtomicLong SEQ = new AtomicLong(System.nanoTime());

    private final AuthApiClient authApi = new AuthApiClient();
    private final StatusesApiClient statusesApi = new StatusesApiClient();
    private final List<TestStatus> created = new ArrayList<>();

    private String adminToken;

    public String adminToken() {
        if (adminToken == null) {
            adminToken = authApi.login(Config.adminEmail(), Config.adminPassword()).getToken();
        }
        return adminToken;
    }

    /**
     * A fresh, always-valid status name (≤64 chars, Latin + digits, unique per call). The leading
     * "0Q" keeps it on page 1 of the name-ascending table even under parallel load.
     */
    public static String uniqueName() {
        return "0Q" + Long.toString(SEQ.incrementAndGet(), 36);
    }

    @Step("Provision a Example test status via API")
    public TestStatus create() {
        return create(uniqueName(), DEFAULT_COLOR);
    }

    @Step("Provision a Example test status {name} via API")
    public TestStatus create(String name) {
        return create(name, DEFAULT_COLOR);
    }

    @Step("Provision a Example test status {name} ({color}) via API")
    public TestStatus create(String name, String color) {
        StatusResponse response = statusesApi.create(adminToken(), name, color);
        TestStatus status = new TestStatus(response.getId(), response.getName(), response.getColor());
        created.add(status);
        return status;
    }

    /** GET /statuses?search= — the API oracle a UI table/create/delete assertion is cross-checked against. */
    @Step("Fetch status by name {name} via API (oracle)")
    public StatusResponse fetchByName(String name) {
        return statusesApi.findByName(adminToken(), name);
    }

    /** GET /statuses/{id} — the API oracle for an edited status's persisted name. */
    @Step("Fetch status {statusId} via API (oracle)")
    public StatusResponse fetch(String statusId) {
        return statusesApi.getById(adminToken(), statusId);
    }

    public List<TestStatus> provisioned() {
        return java.util.Collections.unmodifiableList(created);
    }

    /** Deletes a status found by name — used to clean up statuses created through the UI. */
    @Step("Delete the status with name {name} (cleanup)")
    public void deleteByName(String name) {
        try {
            StatusResponse status = statusesApi.findByName(adminToken(), name);
            if (status != null && status.getId() != null) {
                statusesApi.delete(adminToken(), status.getId());
            }
        } catch (RuntimeException ignored) {
            // best-effort cleanup
        }
    }

    @Step("Clean up provisioned test statuses")
    public void cleanup() {
        for (TestStatus status : created) {
            try {
                statusesApi.delete(adminToken(), status.getId());
            } catch (RuntimeException ignored) {
                // best-effort: never fail a run because cleanup of one status hiccuped
            }
        }
        created.clear();
    }
}
