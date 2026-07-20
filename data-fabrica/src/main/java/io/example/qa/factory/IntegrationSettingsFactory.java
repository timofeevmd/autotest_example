package io.example.qa.factory;

import io.example.qa.api.client.AuthApiClient;
import io.example.qa.api.client.IntegrationApiClient;
import io.example.qa.config.Config;
import io.qameta.allure.Step;

/**
 * Fabrica for the Integration Settings of a brand (EXAMPLE-127 / EXAMPLE-128). It owns no entity of its own —
 * the integration is part of the host brand, so the {@code BrandFactory} provisions and cleans up the
 * brand — this factory only exposes the {@code api_key} oracle a UI assertion is cross-checked
 * against: {@link #fetchApiKey(long)} → {@code GET /brands/{id}/integration.api_key}. (Generating a
 * key is exercised through the browser by the autotests, so no API-level generate helper is needed.)
 */
public class IntegrationSettingsFactory {

    private final AuthApiClient authApi = new AuthApiClient();
    private final IntegrationApiClient integrationApi = new IntegrationApiClient();

    private String adminToken;

    public String adminToken() {
        if (adminToken == null) {
            adminToken = authApi.login(Config.adminEmail(), Config.adminPassword()).getToken();
        }
        return adminToken;
    }

    /** GET /brands/{id}/integration.api_key — the oracle a UI "API Key" assertion is checked against. */
    @Step("Fetch brand {brandId} API key via API (oracle)")
    public String fetchApiKey(long brandId) {
        return integrationApi.getIntegration(adminToken(), brandId).getApiKey();
    }
}
