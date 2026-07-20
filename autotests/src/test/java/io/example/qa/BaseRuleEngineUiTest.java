package io.example.qa;

import io.example.qa.factory.BrandFactory;
import io.example.qa.factory.LeadQueueFactory;
import io.example.qa.factory.RuleEngineFactory;
import io.example.qa.factory.model.TestBrand;
import io.example.qa.factory.model.TestLeadQueue;
import io.example.qa.factory.model.TestRuleSet;

/**
 * Base for the Feature: Brand → Rule Engine test classes (EXAMPLE-1426 / EXAMPLE-1562 / EXAMPLE-1563). Inherits
 * all session isolation (one Chrome + one UNIQUE session Admin per class), retain-on-bug and
 * reproduction-data behaviour from the SHARED {@link BaseFeatureUiTest}, and adds a
 * {@link #brandFactory} (rule sets are brand-scoped, so each class seeds a HOST brand) and a
 * {@link #ruleEngineFactory} for seeding rule sets on it via the API. Subclasses create their host
 * brand + rule sets in their own {@code @BeforeClass seed()}.
 * <p>
 * Cleanup order on a green class: delete the API-seeded rule sets first, then the host brands (which
 * also cascades any rule sets created through the UI). On a failed class the data is retained.
 */
public abstract class BaseRuleEngineUiTest extends BaseFeatureUiTest {

    /** Provisions (and, on green runs, cleans up) the host brand a Rule Engine test class needs. */
    protected final BrandFactory brandFactory = new BrandFactory();

    /** Provisions (and, on green runs, cleans up) the rule sets a Rule Engine test class needs. */
    protected final RuleEngineFactory ruleEngineFactory = new RuleEngineFactory();

    /** Provisions (and cleans up) the Lead Queues a Queue rule-set test assigns leads to. */
    protected final LeadQueueFactory leadQueueFactory = new LeadQueueFactory();

    @Override
    protected void cleanupFeatureData() {
        // Order matters: rule sets reference lead queues, lead queues reference brands.
        ruleEngineFactory.cleanup();
        leadQueueFactory.cleanup();
        brandFactory.cleanup();
    }

    @Override
    public String reproductionData() {
        StringBuilder sb = new StringBuilder(super.reproductionData());
        sb.append("Provisioned host brands (search the DB by id / name):\n");
        for (TestBrand b : brandFactory.provisioned()) {
            sb.append("  - brandId=").append(b.getId()).append(" | name=").append(b.getName()).append('\n');
        }
        sb.append("Provisioned rule sets (search the DB by id / name):\n");
        for (TestRuleSet rs : ruleEngineFactory.provisioned()) {
            sb.append("  - ruleSetId=").append(rs.getId())
                    .append(" | brandId=").append(rs.getBrandId())
                    .append(" | type=").append(rs.getRuleType())
                    .append(" | name=").append(rs.getName())
                    .append(" | active=").append(rs.isActive()).append('\n');
        }
        sb.append("Provisioned lead queues (search the DB by id / name):\n");
        for (TestLeadQueue q : leadQueueFactory.provisioned()) {
            sb.append("  - leadQueueId=").append(q.getId())
                    .append(" | brandId=").append(q.getBrandId())
                    .append(" | name=").append(q.getName()).append('\n');
        }
        return sb.toString();
    }
}
