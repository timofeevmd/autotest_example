package io.example.qa.factory.model;

import lombok.Value;

/**
 * An immutable rule set provisioned in Example for a single test run. Carries the {@code id} and its
 * {@code brandId} (both needed for the brand-scoped cleanup / API oracle), the {@code ruleType}
 * ({@code status|ranking|lead_queue} — also the {@code ?type=} the list oracle is filtered by), the
 * {@code name} and {@code active} state shown in the Rule Engine list.
 */
@Value
public class TestRuleSet {
    long id;
    long brandId;
    String ruleType;
    String name;
    boolean active;
}
