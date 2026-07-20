package io.example.qa.factory.model;

import lombok.Value;

/**
 * An immutable test dialer status provisioned in Example for a single test run.
 * Carries the {@code id} (string) used for cleanup / the API oracle, the {@code name} shown in the
 * table and the {@code color} (hex).
 */
@Value
public class TestStatus {
    String id;
    String name;
    String color;
}
