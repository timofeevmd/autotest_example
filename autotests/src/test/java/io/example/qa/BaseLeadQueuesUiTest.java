package io.example.qa;

import io.example.qa.factory.BrandFactory;
import io.example.qa.factory.LeadQueueFactory;
import io.example.qa.factory.SipTrunkFactory;
import io.example.qa.factory.model.TestBrand;
import io.example.qa.factory.model.TestLeadQueue;
import io.example.qa.factory.model.TestSipTrunk;

/**
 * Base for the Feature: Lead Queue UI test classes (EXAMPLE-959 + EXAMPLE-1086/1087/1088/1406). Inherits all
 * session isolation (one Chrome + one UNIQUE session Admin per class), retain-on-bug and
 * reproduction-data behaviour from the SHARED {@link BaseFeatureUiTest}, and adds the factories a Lead
 * Queue test needs: a host {@link #brandFactory}, an optional {@link #sipTrunkFactory} (the BE accepts a
 * bare-brand queue, so a trunk is only seeded where the scenario needs one) and the
 * {@link #leadQueueFactory}. Cleanup runs only on a green class: queues first (they reference brands),
 * then trunks, then brands.
 */
public abstract class BaseLeadQueuesUiTest extends BaseFeatureUiTest {

    protected final BrandFactory brandFactory = new BrandFactory();
    protected final SipTrunkFactory sipTrunkFactory = new SipTrunkFactory();
    protected final LeadQueueFactory leadQueueFactory = new LeadQueueFactory();

    @Override
    protected void cleanupFeatureData() {
        leadQueueFactory.cleanup();
        sipTrunkFactory.cleanup();
        brandFactory.cleanup();
    }

    @Override
    public String reproductionData() {
        StringBuilder sb = new StringBuilder(super.reproductionData());
        sb.append("Provisioned brands (search the DB by id / name):\n");
        for (TestBrand b : brandFactory.provisioned()) {
            sb.append("  - brandId=").append(b.getId()).append(" | name=").append(b.getName()).append('\n');
        }
        sb.append("Provisioned SIP trunks:\n");
        for (TestSipTrunk t : sipTrunkFactory.provisioned()) {
            sb.append("  - trunkId=").append(t.getId()).append(" | brandId=").append(t.getBrandId())
                    .append(" | name=").append(t.getName()).append(" | global=").append(t.isGlobal()).append('\n');
        }
        sb.append("Provisioned lead queues:\n");
        for (TestLeadQueue q : leadQueueFactory.provisioned()) {
            sb.append("  - queueId=").append(q.getId()).append(" | brandId=").append(q.getBrandId())
                    .append(" | name=").append(q.getName()).append('\n');
        }
        return sb.toString();
    }
}
