package io.example.qa.factory;

import io.example.qa.api.client.AuthApiClient;
import io.example.qa.api.client.BrandUsersApiClient;
import io.example.qa.api.client.ImportApiClient;
import io.example.qa.api.dto.request.ImportLeadRequest;
import io.example.qa.api.dto.response.ImportLeadsResponse;
import io.example.qa.config.Config;
import io.example.qa.factory.model.TestLead;
import io.example.qa.util.Fake;
import io.qameta.allure.Step;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Provisions leads (customers with {@code is_lead=true}) via
 * {@code POST /integration/import-leads}, authenticated by the brand's {@code X-Api-Key}.
 *
 * <p>The brand's X-Api-Key is obtained from {@link BrandUserFactory#enableIntegration(long)}.
 * The generator passes it here together with the agent's {@code source_user_id} returned by
 * {@link BrandUserFactory#importMapped(long)} → {@code getSourceUserId()}.
 *
 * <p>Key verified contract differences from the brief:
 * <ul>
 *   <li>Request body: {@code {"leads":[...]}} envelope (not a bare JSON array).</li>
 *   <li>Required field is {@code lead_id} (not {@code client_id}).</li>
 *   <li>Agent field is {@code assigned_agent_id} (not {@code agent_id}).</li>
 *   <li>Response fields are {@code created} / {@code updated} / {@code failed}
 *       (not "imported").</li>
 * </ul>
 *
 * <p>There is no DELETE-lead endpoint; cleanup requires the DB purge script in
 * {@code reference_pool_cleanup}.
 *
 * <p>Usage:
 * <pre>{@code
 * LeadFactory leadFactory = new LeadFactory();
 * TestLead lead = leadFactory.importForAgent(apiKey, agent.getSourceUserId(), "GB", "+447700900001");
 * assertThat(lead.getLeadId()).isPositive();
 * }</pre>
 */
public class LeadFactory {

    /** Process-wide sequence seeded from nanoTime — collision-proof lead ids across parallel classes. */
    private static final AtomicLong SEQ = new AtomicLong(System.nanoTime());

    private final AuthApiClient authApi = new AuthApiClient();
    private final BrandUsersApiClient brandUsersApi = new BrandUsersApiClient();
    private final ImportApiClient importApi = new ImportApiClient();
    private final List<TestLead> created = new ArrayList<>();
    /** brandId → clients-integration enabled (flag, set once per brand). */
    private final java.util.Set<Long> clientsEnabledBrands =
            java.util.Collections.newSetFromMap(new ConcurrentHashMap<>());

    private String adminToken;

    /** Lazily-obtained admin Bearer token (cached for the lifetime of this factory instance). */
    private String adminToken() {
        if (adminToken == null) {
            adminToken = authApi.login(Config.adminEmail(), Config.adminPassword()).getToken();
        }
        return adminToken;
    }

    /**
     * Enables clients-integration on the brand (required before {@code POST /integration/import-leads}).
     * The ImportLeads handler checks {@code brand.ClientsIntegrationEnabled} and returns 403 if false.
     * Idempotent: the enable call is only sent once per brand per factory instance.
     *
     * @param brandId internal brand id
     */
    @Step("Enable clients-integration for brand {brandId} (required by import-leads)")
    public void enableLeadsIntegration(long brandId) {
        if (clientsEnabledBrands.add(brandId)) {
            brandUsersApi.enableClientsIntegration(adminToken(), brandId);
        }
    }

    /**
     * Generates a unique source-system lead id (bounded to a plausible external-id range).
     * Range 700_000_000 – 989_999_999 — distinct from the customer-factory range and the
     * source-user range used by {@code BrandUserFactory} (100M–999M).
     */
    private static long uniqueLeadId() {
        return 700_000_000L + (Math.abs(SEQ.incrementAndGet()) % 290_000_000L);
    }

    /**
     * Imports one lead assigned to the given agent, via the brand's integration API key.
     *
     * @param apiKey          brand-scoped {@code X-Api-Key} (from {@link BrandUserFactory#enableIntegration})
     * @param agentExternalId the agent's {@code source_user_id} (external id) — NOT the Dialer internal id
     * @param country         ISO alpha-2 country code, e.g. {@code "GB"}
     * @param phone           E.164 phone number, e.g. {@code "+447700900001"}
     * @return an immutable {@link TestLead} snapshot
     * @throws IllegalStateException if the server reports {@code failed > 0}
     */
    @Step("Import a lead for agent ext-id {agentExternalId} via integration (X-Api-Key)")
    public TestLead importForAgent(String apiKey, long agentExternalId, String country, String phone) {
        long leadId = uniqueLeadId();
        String first = Fake.get().name().firstName();
        String last  = Fake.get().name().lastName();

        ImportLeadsResponse r = importApi.importLeads(apiKey, List.of(
                ImportLeadRequest.builder()
                        .leadId(leadId)
                        .firstName(first)
                        .lastName(last)
                        .phoneNumber(phone)
                        .assignedAgentId(agentExternalId)
                        .country(country)
                        .build()
        ));

        if (r.getFailed() > 0) {
            throw new IllegalStateException(
                    "import-leads failed for leadId " + leadId
                    + (r.getDetails() != null ? ": " + r.getDetails() : ""));
        }

        TestLead lead = new TestLead(leadId, agentExternalId, first, last, phone, country);
        created.add(lead);
        return lead;
    }

    /**
     * Imports one UNASSIGNED lead into a lead queue, via the brand's integration API key. The lead
     * carries no {@code assigned_agent_id} (so it is not a personal lead) and a {@code lead_queue_name}
     * (so it joins {@code lead_queue_customers} for that queue) — the precondition for an agent who is
     * a member of that queue to have {@code canAssign=true} on the lead.
     *
     * @param apiKey        brand-scoped {@code X-Api-Key}
     * @param brandName     the lead's brand name (the queue is resolved by name + brand)
     * @param leadQueueName the target queue's name (must already exist on the brand)
     * @param country       ISO alpha-2 country code, e.g. {@code "GB"}
     * @param phone         E.164 phone number (Ofcom test range, e.g. {@code "+447700900001"})
     * @return an immutable {@link TestLead} snapshot ({@code agentExternalId} is 0 — unassigned)
     */
    @Step("Import an UNASSIGNED lead into queue {leadQueueName} via integration (X-Api-Key)")
    public TestLead importUnassignedIntoQueue(String apiKey, String brandName, String leadQueueName,
                                              String country, String phone) {
        long leadId = uniqueLeadId();
        String first = Fake.get().name().firstName();
        String last = Fake.get().name().lastName();

        ImportLeadsResponse r = importApi.importLeads(apiKey, List.of(
                ImportLeadRequest.builder()
                        .leadId(leadId)
                        .firstName(first)
                        .lastName(last)
                        .phoneNumber(phone)
                        .country(country)
                        .brandName(brandName)
                        .leadQueueName(leadQueueName)
                        .rank(2)   // matches a `rank > 1` Rule-Engine queue rule → routed into the queue
                        .build()
        ));

        if (r.getFailed() > 0) {
            throw new IllegalStateException(
                    "import-leads (unassigned-into-queue) failed for leadId " + leadId
                    + (r.getDetails() != null ? ": " + r.getDetails() : ""));
        }

        TestLead lead = new TestLead(leadId, 0L, first, last, phone, country);
        created.add(lead);
        return lead;
    }

    /**
     * Imports a plain UNASSIGNED lead (no agent, no queue) — a lead that simply exists in the brand.
     * Used for cross-brand access tests where only the lead's presence in another brand matters; a
     * brand manager can resolve its internal id via {@code GET /leads/callable} (brand-wide).
     *
     * @param apiKey    brand-scoped {@code X-Api-Key}
     * @param brandName the lead's brand name
     * @param country   ISO alpha-2 country code
     * @param phone     E.164 phone number (real +44 74xx GB mobile)
     * @return an immutable {@link TestLead} snapshot ({@code agentExternalId} is 0 — unassigned)
     */
    @Step("Import a plain UNASSIGNED lead (no agent / no queue) via integration (X-Api-Key)")
    public TestLead importUnassigned(String apiKey, String brandName, String country, String phone) {
        long leadId = uniqueLeadId();
        String first = Fake.get().name().firstName();
        String last = Fake.get().name().lastName();

        ImportLeadsResponse r = importApi.importLeads(apiKey, List.of(
                ImportLeadRequest.builder()
                        .leadId(leadId)
                        .firstName(first)
                        .lastName(last)
                        .phoneNumber(phone)
                        .country(country)
                        .brandName(brandName)
                        .build()
        ));

        if (r.getFailed() > 0) {
            throw new IllegalStateException(
                    "import-leads (plain unassigned) failed for leadId " + leadId
                    + (r.getDetails() != null ? ": " + r.getDetails() : ""));
        }

        TestLead lead = new TestLead(leadId, 0L, first, last, phone, country);
        created.add(lead);
        return lead;
    }

    /** Returns an unmodifiable view of all leads provisioned in this factory instance. */
    public List<TestLead> provisioned() {
        return Collections.unmodifiableList(created);
    }
}
