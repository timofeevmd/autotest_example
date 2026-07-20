package io.example.qa.factory.model;

import lombok.Value;

/**
 * An immutable test SIP trunk provisioned in Example for a single test run. Carries the {@code id}
 * (a String, as api returns it) and its {@code brandId} — both needed for the brand-scoped
 * cleanup / API oracle — plus the {@code name}, {@code uri}, {@code isGlobal} and {@code enabled}
 * state shown in the VoIP Settings table.
 */
@Value
public class TestSipTrunk {
    String id;
    long brandId;
    String name;
    String uri;
    boolean isGlobal;
    boolean enabled;
}
