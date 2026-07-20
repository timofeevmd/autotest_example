package io.example.qa.factory.model;

import lombok.Value;

/**
 * An immutable test brand provisioned in Example for a single test run.
 * Carries the {@code id} used for cleanup / the API oracle and the {@code name} shown in the UI.
 */
@Value
public class TestBrand {
    long id;
    String name;
}
