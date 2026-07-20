package io.example.qa;

import io.example.qa.factory.StatusFactory;
import io.example.qa.factory.model.TestStatus;

/**
 * Base for the Feature: Statuses test classes. Inherits all session isolation (one Chrome + one
 * UNIQUE session Admin per class), retain-on-bug and reproduction-data behaviour from the SHARED
 * {@link BaseFeatureUiTest} — not from an unrelated feature base — and adds only a {@link #statusFactory}
 * for seeding statuses via the API plus the two feature-specific overrides. The session login user is
 * the default Admin; subclasses seed their statuses in their own {@code @BeforeClass seed()}.
 */
public abstract class BaseStatusesUiTest extends BaseFeatureUiTest {

    /** Provisions (and, on green runs, cleans up) the statuses a Status test class needs. */
    protected final StatusFactory statusFactory = new StatusFactory();

    @Override
    protected void cleanupFeatureData() {
        statusFactory.cleanup();
    }

    @Override
    public String reproductionData() {
        StringBuilder sb = new StringBuilder(super.reproductionData());
        sb.append("Provisioned statuses (search the DB by id / name):\n");
        for (TestStatus s : statusFactory.provisioned()) {
            sb.append("  - statusId=").append(s.getId())
                    .append(" | name=").append(s.getName())
                    .append(" | color=").append(s.getColor()).append('\n');
        }
        return sb.toString();
    }
}
