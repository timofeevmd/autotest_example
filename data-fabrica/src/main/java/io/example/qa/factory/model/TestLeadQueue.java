package io.example.qa.factory.model;

import lombok.Value;

/**
 * An immutable Lead Queue provisioned in Example for a single test run. A Lead Queue is the target a
 * Lead-Queue rule set assigns matching leads to ("Assign lead to lead queue"), so a Queue Rule-Engine
 * test seeds one of these first and then references its {@code id} (the {@code assignToQueue} result)
 * and {@code name} (the option shown in the result dropdown). Carries the {@code brandId} it was
 * attached to so cleanup is brand-scoped.
 */
@Value
public class TestLeadQueue {
    long id;
    long brandId;
    String name;
}
