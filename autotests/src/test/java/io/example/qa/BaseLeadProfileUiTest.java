package io.example.qa;

import io.example.qa.api.client.AuthApiClient;
import io.example.qa.api.client.BrandUsersApiClient;
import io.example.qa.api.client.LeadProfileApiClient;
import io.example.qa.api.dto.response.LeadInfo;
import io.example.qa.data.Role;
import io.example.qa.factory.BrandFactory;
import io.example.qa.factory.BrandUserFactory;
import io.example.qa.factory.LeadFactory;
import io.example.qa.factory.LeadQueueFactory;
import io.example.qa.factory.RuleEngineFactory;
import io.example.qa.factory.UserFactory;
import io.example.qa.factory.model.TestBrand;
import io.example.qa.factory.model.TestBrandUser;
import io.example.qa.factory.model.TestLead;
import io.example.qa.factory.model.TestLeadQueue;
import io.example.qa.factory.model.TestUser;

import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Base for the Lead-Profile UI suites (EXAMPLE-2037/2044/2045/2046/2047/2083). Implements the seeding
 * recipe verified live against pre-prod during bring-up:
 * <ol>
 *   <li>a host {@link TestBrand} with users- and clients-integration enabled;</li>
 *   <li>a loginable {@code Agent} and {@code Manager}, each mapped to the brand (so they have
 *       brand-scoped lead access);</li>
 *   <li>a lead queue with the agent as a member + a Rule-Engine queue ruleset ({@code rank>1 ->
 *       assignToQueue}) so an UNASSIGNED imported lead is routed into the queue → the agent's
 *       {@code canAssign} becomes true.</li>
 * </ol>
 * The browser session logs in as {@link #sessionRole()} (the agent / manager, or a fresh Admin). Tests
 * seed their own lead in the needed state via {@link #seedUnassignedLead()} /
 * {@link #seedLeadAssignedTo(long, boolean)}. Cleanup (green runs only): rule sets → queues → users →
 * brands. Leads have no DELETE endpoint and are left on the stand.
 */
public abstract class BaseLeadProfileUiTest extends BaseFeatureUiTest {

    /** Unique E164 GB mobile (+44 74xx) — the BE rejects the Ofcom 7700-900 test block. */
    private static final AtomicLong PHONE_SEQ = new AtomicLong(System.nanoTime());

    protected final BrandFactory brandFactory = new BrandFactory();
    protected final UserFactory leadUserFactory = new UserFactory();
    protected final BrandUserFactory brandUserFactory = new BrandUserFactory();
    protected final LeadQueueFactory leadQueueFactory = new LeadQueueFactory();
    protected final RuleEngineFactory ruleEngineFactory = new RuleEngineFactory();
    protected final LeadFactory leadFactory = new LeadFactory();
    protected final BrandUsersApiClient brandUsersApi = new BrandUsersApiClient();
    protected final AuthApiClient authApi = new AuthApiClient();
    protected final LeadProfileApiClient leadApi = new LeadProfileApiClient();

    // --- fixture (seeded once per class in createSessionUser) ---
    protected TestBrand brand;
    protected String apiKey;
    protected String lqName;
    protected TestUser agent;
    protected TestUser manager;
    protected long agentExternalId;
    protected long managerExternalId;
    protected String agentToken;
    protected String managerToken;

    /** Which role the browser session is authenticated as for this class. */
    protected abstract Role sessionRole();

    protected static String uniquePhone() {
        return "+44740" + String.format("%07d", Math.abs(PHONE_SEQ.incrementAndGet()) % 10_000_000L);
    }

    @Override
    protected TestUser createSessionUser() {
        brand = brandFactory.create();
        apiKey = brandUserFactory.enableIntegration(brand.getId());   // X-Api-Key + users flag
        leadFactory.enableLeadsIntegration(brand.getId());            // clients flag (import-leads)

        // Agent mapped to the brand.
        TestBrandUser agentSrc = brandUserFactory.importUnmapped(brand.getId());
        agent = leadUserFactory.create(Role.AGENT, UserFactory.uniqueFirstName(), "Agent");
        agentExternalId = agentSrc.getSourceUserId();
        brandUsersApi.map(brandUserFactory.adminToken(), brand.getId(), agent.getUserId(), agentExternalId);

        // Manager mapped to the brand (sees all brand leads → resolves unassigned-lead internal ids).
        TestBrandUser managerSrc = brandUserFactory.importUnmapped(brand.getId());
        manager = leadUserFactory.create(Role.MANAGER, UserFactory.uniqueFirstName(), "Mgr");
        managerExternalId = managerSrc.getSourceUserId();
        brandUsersApi.map(brandUserFactory.adminToken(), brand.getId(), manager.getUserId(), managerExternalId);

        // Lead queue with the agent as a member + RE queue ruleset → imported unassigned leads route in.
        lqName = LeadQueueFactory.uniqueName();
        TestLeadQueue queue = leadQueueFactory.createForBrand(brand.getId(), brand.getName(), lqName,
                List.of((long) agent.getUserId()), List.of());
        ruleEngineFactory.createQueueRuleSet(brand.getId(), queue.getId());

        agentToken = authApi.login(agent.getEmail(), agent.getPassword()).getToken();
        managerToken = authApi.login(manager.getEmail(), manager.getPassword()).getToken();

        switch (sessionRole()) {
            case AGENT:
                return agent;
            case MANAGER:
                return manager;
            default:
                return sessionFactory.create(Role.ADMIN);
        }
    }

    // --- lead seeding helpers ---

    /** Immutable handle to a seeded lead: internal id (profile/assign path id) + external id + full name. */
    public record SeededLead(long internalId, long externalId, String fullName) {
    }

    private String fullName(TestLead lead) {
        return lead.getFirstName() + " " + lead.getLastName();
    }

    private Long pollResolve(String token, long externalId) {
        for (int i = 0; i < 15; i++) {
            Long id = leadApi.resolveInternalIdByClientId(token, String.valueOf(externalId));
            if (id != null) {
                return id;
            }
            sleep(1000);
        }
        return null;
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Imports an UNASSIGNED lead routed into the agent's queue and returns it once the agent's
     * {@code canAssign} has flipped true (Rule-Engine routing is async on import).
     */
    protected SeededLead seedUnassignedLead() {
        String phone = uniquePhone();
        TestLead lead = leadFactory.importUnassignedIntoQueue(apiKey, brand.getName(), lqName, "GB", phone);
        Long id = pollResolve(managerToken, lead.getLeadId());   // manager sees all brand leads
        if (id == null) {
            throw new IllegalStateException("unassigned lead not visible to manager: ext " + lead.getLeadId());
        }
        for (int i = 0; i < 15; i++) {
            if (leadApi.getLead(agentToken, id).isCanAssign()) {
                break;
            }
            sleep(1000);
        }
        return new SeededLead(id, lead.getLeadId(), fullName(lead));
    }

    /**
     * Imports a lead pre-assigned to {@code agentExternalId} (a personal lead).
     *
     * @param resolveViaAgent {@code true} when the lead is assigned to the session AGENT (his callable
     *                        list shows it); {@code false} resolves via the manager (all brand leads).
     */
    protected SeededLead seedLeadAssignedTo(long externalAgentId, boolean resolveViaAgent) {
        String phone = uniquePhone();
        TestLead lead = leadFactory.importForAgent(apiKey, externalAgentId, "GB", phone);
        Long id = pollResolve(resolveViaAgent ? agentToken : managerToken, lead.getLeadId());
        if (id == null) {
            throw new IllegalStateException("assigned lead not resolvable: ext " + lead.getLeadId());
        }
        return new SeededLead(id, lead.getLeadId(), fullName(lead));
    }

    /** GET /leads/{id} as the agent — the API oracle for the UI assertions. */
    protected LeadInfo leadAsAgent(long internalId) {
        return leadApi.getLead(agentToken, internalId);
    }

    /**
     * Imports a PLAIN unassigned lead on the fixture brand — no agent and no queue (rank 0, so the
     * brand's {@code rank>1} RE rule does not route it into any queue). The session agent is mapped to
     * the brand but is NOT in any lead queue containing this lead → {@code LeadInUserLeadQueue} is false
     * → assign yields {@code ErrLeadLQMismatch} (403). Resolved via the manager (sees all brand leads).
     */
    protected SeededLead seedPlainUnassignedLead() {
        TestLead lead = leadFactory.importUnassigned(apiKey, brand.getName(), "GB", uniquePhone());
        Long id = pollResolve(managerToken, lead.getLeadId());
        if (id == null) {
            throw new IllegalStateException("plain unassigned lead not resolvable: ext " + lead.getLeadId());
        }
        return new SeededLead(id, lead.getLeadId(), fullName(lead));
    }

    /**
     * Seeds a lead in a SECOND brand that neither the session agent nor manager is mapped to (so they
     * get a brand-mismatch 403 when opening it). The second brand has its own manager (used only to
     * resolve the lead's internal id — a manager sees all of its brand's leads). All entities go
     * through the same factories and are cleaned up with the rest of the fixture.
     */
    protected SeededLead seedOtherBrandLead() {
        TestBrand otherBrand = brandFactory.create();
        String otherApiKey = brandUserFactory.enableIntegration(otherBrand.getId());
        leadFactory.enableLeadsIntegration(otherBrand.getId());

        TestBrandUser otherManagerSrc = brandUserFactory.importUnmapped(otherBrand.getId());
        TestUser otherManager = leadUserFactory.create(Role.MANAGER, UserFactory.uniqueFirstName(), "Mgr2");
        brandUsersApi.map(brandUserFactory.adminToken(), otherBrand.getId(),
                otherManager.getUserId(), otherManagerSrc.getSourceUserId());
        String otherManagerToken = authApi.login(otherManager.getEmail(), otherManager.getPassword()).getToken();

        TestLead lead = leadFactory.importUnassigned(otherApiKey, otherBrand.getName(), "GB", uniquePhone());
        Long id = pollResolve(otherManagerToken, lead.getLeadId());
        if (id == null) {
            throw new IllegalStateException("other-brand lead not resolvable: ext " + lead.getLeadId());
        }
        return new SeededLead(id, lead.getLeadId(), fullName(lead));
    }

    @Override
    protected void cleanupFeatureData() {
        ruleEngineFactory.cleanup();
        leadQueueFactory.cleanup();
        leadUserFactory.cleanup();
        brandFactory.cleanup();
    }

    @Override
    public String reproductionData() {
        StringBuilder sb = new StringBuilder(super.reproductionData());
        sb.append("Lead-profile fixture:\n")
                .append("  brandId=").append(brand != null ? brand.getId() : null)
                .append(" | lq=").append(lqName).append('\n');
        if (agent != null) {
            sb.append("  agent: userId=").append(agent.getUserId()).append(" ext=").append(agentExternalId)
                    .append(" | ").append(agent.getEmail()).append(" / ").append(agent.getPassword()).append('\n');
        }
        if (manager != null) {
            sb.append("  manager: userId=").append(manager.getUserId()).append(" ext=").append(managerExternalId)
                    .append(" | ").append(manager.getEmail()).append(" / ").append(manager.getPassword()).append('\n');
        }
        sb.append("Provisioned leads (no DELETE endpoint — left on stand):\n");
        for (TestLead l : leadFactory.provisioned()) {
            sb.append("  - extId=").append(l.getLeadId()).append(" phone=").append(l.getPhoneNumber()).append('\n');
        }
        return sb.toString();
    }
}
