package io.example.qa;

import io.example.qa.core.DriverOwner;

/**
 * Contract a test class exposes to {@code TestReportListener} so the listener can enrich a failure
 * report and trigger retain-on-bug WITHOUT knowing the concrete base class. Every UI feature base
 * ({@link BaseFeatureUiTest} and its subclasses) implements it.
 * <p>
 * This is what lets the listener depend on a capability ("can be reproduced") instead of an
 * {@code instanceof BaseUsersUiTest} check — so a Brand/Status test is never silently coupled to the
 * Users base, and adding a new feature base needs no listener change.
 */
public interface ReproducibleTest extends DriverOwner {

    /** Tell the test its run found a bug: its {@code @AfterClass} must KEEP the seeded data on the stand. */
    void markBugFound();

    /** Human-readable accounts + entity ids needed to reproduce the failure, attached to the report. */
    String reproductionData();
}
