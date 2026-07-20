package io.example.qa;

import io.example.qa.factory.BrandFactory;
import io.example.qa.factory.IntegrationSettingsFactory;
import io.example.qa.factory.model.TestBrand;

/**
 * Base for the Feature: Brand → Integration Settings test classes (EXAMPLE-127 Get integration settings,
 * EXAMPLE-128 Generate a new API Key). Inherits all session isolation (one Chrome + one UNIQUE session
 * Admin per class), retain-on-bug and reproduction-data behaviour from the SHARED
 * {@link BaseFeatureUiTest} — not from another feature base — and adds:
 * <ul>
 *   <li>{@link #brandFactory} — the HOST brand each class seeds (integration settings are
 *       brand-scoped); deleting the brand removes its integration, so cleanup is just the brand;</li>
 *   <li>{@link #integrationFactory} — drives the brand's API key via the api and provides the
 *       {@code GET /brands/{id}/integration.api_key} oracle.</li>
 * </ul>
 * Subclasses create their host brand (and optionally generate its key) in their own
 * {@code @BeforeClass seed()}.
 */
public abstract class BaseIntegrationSettingsUiTest extends BaseFeatureUiTest {

    protected final BrandFactory brandFactory = new BrandFactory();
    protected final IntegrationSettingsFactory integrationFactory = new IntegrationSettingsFactory();

    /** Green-run cleanup: delete the host brands (their integration settings cascade with the brand). */
    @Override
    protected void cleanupFeatureData() {
        brandFactory.cleanup();
    }

    /** Appends the provisioned host brands + their current API key to the failure report. */
    @Override
    public String reproductionData() {
        StringBuilder sb = new StringBuilder(super.reproductionData());
        sb.append("Provisioned host brands (search the DB by id / name):\n");
        for (TestBrand b : brandFactory.provisioned()) {
            String apiKey;
            try {
                apiKey = integrationFactory.fetchApiKey(b.getId());
            } catch (RuntimeException e) {
                apiKey = "<unavailable: " + e.getMessage() + ">";
            }
            sb.append("  - brandId=").append(b.getId())
                    .append(" | name=").append(b.getName())
                    .append(" | apiKey=").append(apiKey).append('\n');
        }
        return sb.toString();
    }
}
