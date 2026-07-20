package io.example.qa;

import io.example.qa.factory.BrandFactory;
import io.example.qa.factory.SipTrunkFactory;
import io.example.qa.factory.model.TestBrand;
import io.example.qa.factory.model.TestSipTrunk;

/**
 * Base for the Feature: Brand → VoIP Settings (SIP trunk) test classes (EXAMPLE-930 / EXAMPLE-285 / EXAMPLE-280).
 * Inherits all session isolation (one Chrome + one UNIQUE session Admin per class), retain-on-bug and
 * reproduction-data behaviour from the SHARED {@link BaseFeatureUiTest} — and adds a {@link #brandFactory}
 * (trunks are brand-scoped, so each class seeds a HOST brand) and a {@link #sipTrunkFactory} for
 * seeding trunks via the API, plus the two feature overrides. Subclasses create their host brand +
 * trunks in their own {@code @BeforeClass seed()}.
 */
public abstract class BaseSipTrunkUiTest extends BaseFeatureUiTest {

    protected final BrandFactory brandFactory = new BrandFactory();
    protected final SipTrunkFactory sipTrunkFactory = new SipTrunkFactory();

    /** Runs only on a green class — delete the seeded trunks first, then the host brands. */
    @Override
    protected void cleanupFeatureData() {
        sipTrunkFactory.cleanup();
        brandFactory.cleanup();
    }

    /** Appends the provisioned host brands + SIP trunks to the session reproduction data on failure. */
    @Override
    public String reproductionData() {
        StringBuilder sb = new StringBuilder(super.reproductionData());
        sb.append("Provisioned host brands (search the DB by id / name):\n");
        for (TestBrand b : brandFactory.provisioned()) {
            sb.append("  - brandId=").append(b.getId()).append(" | name=").append(b.getName()).append('\n');
        }
        sb.append("Provisioned SIP trunks (search the DB by id / name):\n");
        for (TestSipTrunk t : sipTrunkFactory.provisioned()) {
            sb.append("  - trunkId=").append(t.getId())
                    .append(" | brandId=").append(t.getBrandId())
                    .append(" | name=").append(t.getName())
                    .append(" | uri=").append(t.getUri())
                    .append(" | isGlobal=").append(t.isGlobal())
                    .append(" | enabled=").append(t.isEnabled()).append('\n');
        }
        return sb.toString();
    }
}
