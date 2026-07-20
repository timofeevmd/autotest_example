package io.example.qa.factory.model;

import lombok.Value;

/**
 * An immutable test webhook provisioned in Example for a single test run. Carries the {@code id}
 * (a String, as api returns it) and its {@code brandId} — both needed for the brand-scoped
 * cleanup / API oracle — plus the {@code name}, {@code url}, {@code eventType} and {@code enabled}
 * state shown in the Webhooks table.
 */
@Value
public class TestWebhook {
    String id;
    long brandId;
    String name;
    String url;
    String eventType;
    boolean enabled;
}
