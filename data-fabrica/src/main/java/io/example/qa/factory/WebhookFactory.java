package io.example.qa.factory;

import io.example.qa.api.client.AuthApiClient;
import io.example.qa.api.client.WebhooksApiClient;
import io.example.qa.api.dto.request.WebhookCreateRequest;
import io.example.qa.api.dto.response.WebhookResponse;
import io.example.qa.config.Config;
import io.example.qa.factory.model.TestWebhook;
import io.qameta.allure.Step;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Fabrica that provisions real Example webhooks for autotests via the brand-scoped api (the
 * executable analog of a Postman seed). Webhooks are nested under a brand, so every {@code create}
 * takes the {@code brandId} the host test seeded via {@link BrandFactory}.
 * <p>
 * Names are generated to satisfy ALL webhook-name constraints at once: 1–16 characters, Latin letters
 * + digits only (so neither the allowed-charset nor the no-consecutive-special-characters rule is
 * tripped) and unique per run; URLs are valid {@code https://} URLs, unique per call. The default
 * event type is {@code message} — one of the three the backend accepts ({@code message|comment|
 * client_status}; the FE also offers {@code client_call|client_assignee}, which the backend rejects).
 */
public class WebhookFactory {

    /** Default event type — one the backend accepts; FE label "Message". */
    public static final String DEFAULT_EVENT_TYPE = "message";

    /** Default retries — the FE slider minimum (3); the backend accepts 0–50. */
    public static final int DEFAULT_RETRIES = 3;

    /** Process-wide unique sequence (seeded from nanoTime) — collision-proof across parallel classes. */
    private static final AtomicLong SEQ = new AtomicLong(System.nanoTime());

    private final AuthApiClient authApi = new AuthApiClient();
    private final WebhooksApiClient webhooksApi = new WebhooksApiClient();
    private final List<TestWebhook> created = new ArrayList<>();

    private String adminToken;

    public String adminToken() {
        if (adminToken == null) {
            adminToken = authApi.login(Config.adminEmail(), Config.adminPassword()).getToken();
        }
        return adminToken;
    }

    /** A fresh, always-valid webhook name (≤16 chars, Latin + digits, unique per call). */
    public static String uniqueName() {
        String s = Long.toString(SEQ.incrementAndGet(), 36);
        if (s.length() > 14) {
            s = s.substring(s.length() - 14);   // keep the low-order (varying) digits, total ≤ 16
        }
        return "0Q" + s;
    }

    /** A fresh, always-valid {@code https://} URL, unique per call (passes the FE URL regex). */
    public static String uniqueUrl() {
        return "https://hook-" + Long.toString(SEQ.incrementAndGet(), 36) + ".example.com/webhook";
    }

    @Step("Provision a Example test webhook on brand {brandId} via API")
    public TestWebhook create(long brandId) {
        return create(brandId, uniqueName(), uniqueUrl(), DEFAULT_EVENT_TYPE, true);
    }

    @Step("Provision a Example test webhook {name} on brand {brandId} via API")
    public TestWebhook create(long brandId, String name, String url, String eventType, boolean enabled) {
        WebhookResponse response = webhooksApi.create(adminToken(), brandId,
                WebhookCreateRequest.builder()
                        .name(name)
                        .url(url)
                        .token("")
                        .retries(DEFAULT_RETRIES)
                        .eventType(eventType)
                        .enabled(enabled)
                        .build());
        TestWebhook webhook = new TestWebhook(response.getId(), brandId, response.getName(),
                response.getUrl(), response.getEventType(), response.isEnabled());
        created.add(webhook);
        return webhook;
    }

    /** GET .../webhooks?name= — the API oracle a UI table/create/delete assertion is cross-checked against. */
    @Step("Fetch webhook by name {name} on brand {brandId} via API (oracle)")
    public WebhookResponse fetchByName(long brandId, String name) {
        return webhooksApi.findByName(adminToken(), brandId, name);
    }

    /** GET .../webhooks/{id} — the API oracle for an edited/toggled webhook's persisted state. */
    @Step("Fetch webhook {webhookId} on brand {brandId} via API (oracle)")
    public WebhookResponse fetch(long brandId, String webhookId) {
        return webhooksApi.getById(adminToken(), brandId, webhookId);
    }

    public List<TestWebhook> provisioned() {
        return java.util.Collections.unmodifiableList(created);
    }

    /** Deletes a webhook found by name — used to clean up webhooks created through the UI. */
    @Step("Delete the webhook with name {name} on brand {brandId} (cleanup)")
    public void deleteByName(long brandId, String name) {
        try {
            WebhookResponse webhook = webhooksApi.findByName(adminToken(), brandId, name);
            if (webhook != null && webhook.getId() != null) {
                webhooksApi.delete(adminToken(), brandId, webhook.getId());
            }
        } catch (RuntimeException ignored) {
            // best-effort cleanup
        }
    }

    @Step("Clean up provisioned test webhooks")
    public void cleanup() {
        for (TestWebhook webhook : created) {
            try {
                webhooksApi.delete(adminToken(), webhook.getBrandId(), webhook.getId());
            } catch (RuntimeException ignored) {
                // best-effort: never fail a run because cleanup of one webhook hiccuped
            }
        }
        created.clear();
    }
}
