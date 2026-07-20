package io.example.qa;

import io.example.qa.factory.BrandFactory;
import io.example.qa.factory.BrandUserFactory;
import io.example.qa.factory.UserFactory;
import io.example.qa.factory.model.TestBrand;
import io.example.qa.factory.model.TestBrandUser;
import io.example.qa.factory.model.TestUser;

/**
 * Base for the Feature: Brand → Brand Users test classes (EXAMPLE-198 … EXAMPLE-242). Inherits all session
 * isolation (one Chrome + one UNIQUE session Admin per class), retain-on-bug and reproduction-data
 * behaviour from the SHARED {@link BaseFeatureUiTest} — not from another feature base — and adds:
 * <ul>
 *   <li>{@link #brandFactory} — the HOST brand each class seeds (brand-users are brand-scoped);</li>
 *   <li>{@link #brandUserFactory} — imports source-system users (mapped/unmapped) on the brand and
 *       provides the {@code GET /brands/{id}/users} / {@code search-unmapped} oracles;</li>
 *   <li>{@link #agentFactory} — provisions unmapped Dialer Agents available for mapping.</li>
 * </ul>
 * Deleting the host brand cascades its external users + mappings, so cleanup is brand + agents.
 */
public abstract class BaseBrandUsersUiTest extends BaseFeatureUiTest {

    protected final BrandFactory brandFactory = new BrandFactory();
    protected final BrandUserFactory brandUserFactory = new BrandUserFactory();
    /** Unmapped Dialer Agents available for mapping (brand-agnostic users). */
    protected final UserFactory agentFactory = new UserFactory();

    /** Green-run cleanup: delete provisioned Agents, then the host brands (which cascade their mappings). */
    @Override
    protected void cleanupFeatureData() {
        agentFactory.cleanup();
        brandFactory.cleanup();
    }

    /** Appends the host brands, imported source-system users and unmapped Agents to the failure report. */
    @Override
    public String reproductionData() {
        StringBuilder sb = new StringBuilder(super.reproductionData());
        sb.append("Provisioned host brands (search the DB by id / name):\n");
        for (TestBrand b : brandFactory.provisioned()) {
            sb.append("  - brandId=").append(b.getId()).append(" | name=").append(b.getName()).append('\n');
        }
        sb.append("Provisioned source-system users (search external_users by source_user_id):\n");
        for (TestBrandUser u : brandUserFactory.provisioned()) {
            sb.append("  - brandId=").append(u.getBrandId())
                    .append(" | sourceUserId=").append(u.getSourceUserId())
                    .append(" | sourceFullName=").append(u.getSourceFullName())
                    .append(" | mapped=").append(u.isMapped())
                    .append(" | dialerUserId=").append(u.getDialerUserId())
                    .append(" | mappingId=").append(u.getMappingId()).append('\n');
        }
        sb.append("Provisioned unmapped Agents (search the DB by userId):\n");
        for (TestUser a : agentFactory.provisioned()) {
            sb.append(formatUser(a));
        }
        return sb.toString();
    }
}
