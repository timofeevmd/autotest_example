package io.example.qa;

import io.example.qa.factory.BrandFactory;
import io.example.qa.factory.WebhookFactory;
import io.example.qa.factory.model.TestBrand;
import io.example.qa.factory.model.TestWebhook;

/**
 * Base for the Feature: Brand → Webhooks test classes (EXAMPLE-346 … EXAMPLE-582). Inherits all session
 * isolation (one Chrome + one UNIQUE session Admin per class), retain-on-bug and reproduction-data
 * behaviour from the SHARED {@link BaseFeatureUiTest} — not from another feature base — and adds a
 * {@link #brandFactory} (webhooks are brand-scoped, so each class seeds a HOST brand) and a
 * {@link #webhookFactory} for seeding webhooks on it via the API, plus the two feature overrides.
 * Subclasses create their host brand + webhooks in their own {@code @BeforeClass seed()}.
 */
public abstract class BaseWebhooksUiTest extends BaseFeatureUiTest {

    /** Provisions (and, on green runs, cleans up) the host brand a Webhooks test class needs. */
    protected final BrandFactory brandFactory = new BrandFactory();

    /** Provisions (and, on green runs, cleans up) the webhooks a Webhooks test class needs. */
    protected final WebhookFactory webhookFactory = new WebhookFactory();

    /**
     * Runs only on a green class (skipped when a bug was found) — delete the seeded webhooks first,
     * then the host brands.
     */
    @Override
    protected void cleanupFeatureData() {
        webhookFactory.cleanup();
        brandFactory.cleanup();
    }

    /** Appends the provisioned host brands + webhooks to the session reproduction data on failure. */
    @Override
    public String reproductionData() {
        StringBuilder sb = new StringBuilder(super.reproductionData());
        sb.append("Provisioned host brands (search the DB by id / name):\n");
        for (TestBrand b : brandFactory.provisioned()) {
            sb.append("  - brandId=").append(b.getId()).append(" | name=").append(b.getName()).append('\n');
        }
        sb.append("Provisioned webhooks (search the DB by id / name):\n");
        for (TestWebhook w : webhookFactory.provisioned()) {
            sb.append("  - webhookId=").append(w.getId())
                    .append(" | brandId=").append(w.getBrandId())
                    .append(" | name=").append(w.getName())
                    .append(" | url=").append(w.getUrl())
                    .append(" | eventType=").append(w.getEventType())
                    .append(" | enabled=").append(w.isEnabled()).append('\n');
        }
        return sb.toString();
    }
}
