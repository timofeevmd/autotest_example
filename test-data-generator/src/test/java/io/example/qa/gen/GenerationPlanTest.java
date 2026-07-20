package io.example.qa.gen;

import org.testng.annotations.Test;
import java.util.Map;
import static org.assertj.core.api.Assertions.*;

public class GenerationPlanTest {

    private GenerationPlan.GenerationPlanBuilder valid() {
        return GenerationPlan.builder()
                .env("pre-prod").brands(2).usersPerBrand(3).managersPerBrand(1)
                .countryTrunks(Map.of("GB", 2)).globalTrunks(1)
                .statuses(4).leadQueues(2).customers(10).leads(20)
                .lqTrunkDistribution(DistributionStrategy.EVEN)
                .agentDistribution(DistributionStrategy.EVEN)
                .customerDistribution(DistributionStrategy.EVEN)
                .leadDistribution(DistributionStrategy.REMAINDER)
                .dryRun(false);
    }

    @Test public void validPlanPasses() {
        valid().build().validate(); // no throw
    }
    @Test public void parsesCountryTrunkSpec() {
        assertThat(GenerationPlan.parseCountryTrunks("GB:2, DE:1"))
                .containsEntry("GB", 2).containsEntry("DE", 1);
    }
    @Test public void parsesEmptySpecToEmptyMap() {
        assertThat(GenerationPlan.parseCountryTrunks("")).isEmpty();
    }
    @Test public void negativeBrandsRejected() {
        assertThatThrownBy(() -> valid().brands(-1).build().validate())
                .isInstanceOf(IllegalArgumentException.class);
    }
    @Test public void customersButNoAgentsOrManagersRejected() {
        assertThatThrownBy(() -> valid().usersPerBrand(0).managersPerBrand(0).customers(5).build().validate())
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("agent or manager");
    }
    @Test public void leadsRequireAnAgentOrManager() {
        assertThatThrownBy(() -> valid().usersPerBrand(0).managersPerBrand(0).leads(5).build().validate())
                .isInstanceOf(IllegalArgumentException.class);
    }
    @Test public void customersWithManagersButNoAgentsAllowed() {
        // a manager has an external_id too, so customers/leads can be assigned with 0 agents
        valid().usersPerBrand(0).managersPerBrand(2).customers(5).leads(5).build().validate(); // no throw
    }
    @Test public void negativeManagersRejected() {
        assertThatThrownBy(() -> valid().managersPerBrand(-1).build().validate())
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("managersPerBrand");
    }
    @Test public void badCountryTrunkSpecRejected() {
        assertThatThrownBy(() -> GenerationPlan.parseCountryTrunks("GB:notanumber"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
