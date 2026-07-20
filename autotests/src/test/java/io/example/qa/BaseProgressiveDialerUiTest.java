package io.example.qa;

import io.example.qa.api.dto.response.DialerSettingsResponse;
import io.example.qa.factory.DialerSettingsFactory;

/**
 * Base for the Feature: Progressive Dialer → Settings test classes (EXAMPLE-2054). Inherits session
 * isolation (one Chrome + one unique session Admin per class), retain-on-bug and reproduction-data
 * behaviour from {@link BaseFeatureUiTest}, and adds a {@link #dialerFactory} for reading/seeding the
 * GLOBAL Progressive Dialer settings singleton via the API.
 * <p>
 * IMPORTANT — the settings are a single environment-wide row ({@code /admin/dialer-settings},
 * {@code CHECK id=1}), so there is NO per-class data isolation: the Progressive Dialer profile
 * ({@code testng-progressivedialer.xml}) runs SERIALLY ({@code parallel="none"}). The feature is gated
 * behind a backend feature toggle that is ON only on STAGE — run with the stage URLs
 * ({@code -DbaseUrl=https://app.stage.example.com
 * -DapiBaseUrl=https://api.stage.example.com}). Each class seeds the baseline it needs in
 * its own {@code @BeforeClass seed()}; on a green class the original settings are restored.
 */
public abstract class BaseProgressiveDialerUiTest extends BaseFeatureUiTest {

    protected final DialerSettingsFactory dialerFactory = new DialerSettingsFactory();

    /** Runs only on a green class — restore the Progressive Dialer settings to how they were found. */
    @Override
    protected void cleanupFeatureData() {
        dialerFactory.cleanup();
    }

    /** Appends the captured original settings snapshot to the session reproduction data on failure. */
    @Override
    public String reproductionData() {
        StringBuilder sb = new StringBuilder(super.reproductionData());
        DialerSettingsResponse o = dialerFactory.capturedOriginal();
        sb.append("Progressive Dialer settings (GLOBAL singleton /admin/dialer-settings):\n");
        if (o != null) {
            sb.append("  original (restore target): ").append(o).append('\n');
        } else {
            sb.append("  original not captured (no mutation by this class)\n");
        }
        return sb.toString();
    }
}
