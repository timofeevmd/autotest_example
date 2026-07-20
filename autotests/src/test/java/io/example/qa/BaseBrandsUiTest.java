package io.example.qa;

import io.example.qa.factory.BrandFactory;
import io.example.qa.factory.model.TestBrand;

/**
 * Base for the Feature: Brand test classes. Inherits all session isolation (one Chrome + one UNIQUE
 * session Admin per class), retain-on-bug and reproduction-data behaviour from the SHARED
 * {@link BaseFeatureUiTest} — not from an unrelated feature base — and adds only a {@link #brandFactory}
 * for seeding brands via the API plus the two feature-specific overrides. The session login user is
 * the default Admin from {@code createSessionUser()}; subclasses seed brands in their own
 * {@code @BeforeClass}.
 */
public abstract class BaseBrandsUiTest extends BaseFeatureUiTest {

    /** Provisions (and, on green runs, cleans up) the brands a Brand test class needs. */
    protected final BrandFactory brandFactory = new BrandFactory();

    /** Runs only on a green class (skipped when a bug was found) — delete the seeded brands. */
    @Override
    protected void cleanupFeatureData() {
        brandFactory.cleanup();
    }

    /** Appends the provisioned brands to the session reproduction data attached on failure. */
    @Override
    public String reproductionData() {
        StringBuilder sb = new StringBuilder(super.reproductionData());
        sb.append("Provisioned brands (search the DB by id / name):\n");
        for (TestBrand b : brandFactory.provisioned()) {
            sb.append("  - brandId=").append(b.getId()).append(" | name=").append(b.getName()).append('\n');
        }
        return sb.toString();
    }
}
