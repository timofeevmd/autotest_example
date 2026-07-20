package io.example.qa.gen;

import io.example.qa.api.client.AuthApiClient;
import io.example.qa.api.client.UsersApiClient;
import io.example.qa.config.Config;
import io.example.qa.factory.BrandFactory;
import io.example.qa.factory.BrandUserFactory;
import io.example.qa.factory.CustomerFactory;
import io.example.qa.factory.LeadFactory;
import io.example.qa.factory.LeadQueueFactory;
import io.example.qa.factory.SipTrunkFactory;
import io.example.qa.factory.StatusFactory;
import io.example.qa.factory.model.TestBrand;
import io.example.qa.factory.model.TestBrandUser;
import io.example.qa.factory.model.TestCustomer;
import io.example.qa.factory.model.TestLead;
import io.example.qa.factory.model.TestLeadQueue;
import io.example.qa.factory.model.TestSipTrunk;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Executes a {@link GenerationPlan} against a live env in FK-safe order, recording everything created
 * in a {@link GenerationManifest}. It is intentionally thin: it only sequences the data-fabrica
 * factory calls (all entity logic lives in the factories) and {@link DistributionStrategy} owns the
 * spread of customers/leads/trunks across buckets.
 *
 * <p>Per-brand semantics enforced here:
 * <ul>
 *   <li>{@code statuses} are GLOBAL — created ONCE up front via {@link StatusFactory}.</li>
 *   <li>{@code brands} is the top-level loop count.</li>
 *   <li>users, country-trunks, global-trunks, lead-queues, customers and leads are PER BRAND.</li>
 * </ul>
 *
 * <p>FK-safe ordering inside each brand: brand → enable users-integration (+api-key) → import agents
 * (and set their login password) → enable clients-integration → trunks → lead-queues (composed from
 * the brand's user/trunk ids) → customers → leads. The brand is the parent of everything below it.
 *
 * <p>This orchestrator NEVER calls any factory {@code cleanup()} — the generated data is intended to
 * persist. Teardown (where it exists) is a separate concern.
 */
public class GenerationOrchestrator {

    /** Known login password set on every imported agent so the manifest can hand out usable creds. */
    private static final String AGENT_PASSWORD = "Test1234!";

    /**
     * Per-lead phone sequence (nanoTime-seeded so it also varies across runs).
     * <p>
     * Why a dedicated generator instead of {@code SipTrunkFactory.gbPhone()}/{@code dePhone()}:
     * {@code POST /integration/import-leads} normalises every phone through
     * {@code utils.NormalizePhoneE164} → {@code ValidatePhoneE164}, which requires
     * {@code phonenumbers.IsValidNumber(num) == true} (verified in
     * {@code api/internal/application/utils/phone.go}, called from
     * {@code services/integration/service.go:455}). libphonenumber rejects BOTH the Ofcom fictional
     * London "drama" range {@code +44 20 7946 0xxx} produced by {@code gbPhone()} and the Ofcom
     * fictional mobile "drama" range {@code +447700900xxx} (and the customer factory's {@code +4477…}
     * band overlaps that reserved block) — so neither is safe for leads.
     * <p>
     * Format chosen here: {@code +4474} + 8 digits, i.e. the live UK {@code 07400–07499} mobile
     * allocation. It is a real, IsValidNumber-true mobile range that is OUTSIDE the {@code 07700 900xxx}
     * drama block, and the 8 sequence-derived trailing digits make every lead's phone unique.
     */
    private static final AtomicLong LEAD_PHONE_SEQ = new AtomicLong(System.nanoTime());

    private final GenerationPlan plan;
    private final GenerationManifest manifest;

    private final AuthApiClient authApi = new AuthApiClient();
    private final UsersApiClient usersApi = new UsersApiClient();
    private final BrandFactory brandFactory = new BrandFactory();
    private final BrandUserFactory brandUserFactory = new BrandUserFactory();
    private final StatusFactory statusFactory = new StatusFactory();
    private final SipTrunkFactory sipFactory = new SipTrunkFactory();
    private final LeadQueueFactory lqFactory = new LeadQueueFactory();
    private final CustomerFactory customerFactory = new CustomerFactory();
    private final LeadFactory leadFactory = new LeadFactory();

    private String adminToken;

    public GenerationOrchestrator(GenerationPlan plan, GenerationManifest manifest) {
        this.plan = plan;
        this.manifest = manifest;
    }

    private String adminToken() {
        if (adminToken == null) {
            adminToken = authApi.login(Config.adminEmail(), Config.adminPassword()).getToken();
        }
        return adminToken;
    }

    /** Set the known login password on a mapped user so the manifest can hand out usable credentials. */
    private void setLoginPassword(TestBrandUser user) {
        if (user.getDialerUserId() != null) {
            usersApi.changePassword(adminToken(), user.getDialerUserId().longValue(), AGENT_PASSWORD);
        }
    }

    /** The Dialer user id as a long, or 0 when the user is unmapped (has no Dialer user). */
    private static long dialerId(TestBrandUser user) {
        return user.getDialerUserId() == null ? 0L : user.getDialerUserId().longValue();
    }

    public GenerationManifest run() {
        // Human-readable name prefix + a per-run token so generated names are recognisable yet unique
        // across runs (lead-queue names MUST be unique on the BE). runId = last 4 base36 chars of nanoTime.
        String label = (plan.getRunLabel() != null && !plan.getRunLabel().isBlank())
                ? plan.getRunLabel() : "TDG";
        String runId = runToken();

        // Statuses are global → created once, before any brand.
        for (int i = 0; i < plan.getStatuses(); i++) {
            String statusName = label + " " + runId + " Status " + String.format("%02d", i + 1);
            manifest.getStatuses().add(statusFactory.create(statusName).getName());
        }

        for (int b = 0; b < plan.getBrands(); b++) {
            String brandName = label + " " + runId + " Brand " + String.format("%02d", b + 1);
            TestBrand brand = brandFactory.create(brandName);
            GenerationManifest.BrandEntry entry = manifest.addBrand(brand.getId(), brand.getName());

            // --- Users via the integration import (they carry the external_id used downstream). ---
            // enableIntegration() turns the USERS-integration flag on and returns the brand X-Api-Key
            // (cached per brand). We reuse this SAME key for the lead import below.
            String apiKey = brandUserFactory.enableIntegration(brand.getId());

            // Managers first (is_manager=true) so the agents below can link to them by source id.
            List<TestBrandUser> managers = new ArrayList<>();
            for (int m = 0; m < plan.getManagersPerBrand(); m++) {
                TestBrandUser manager = brandUserFactory.importManager(brand.getId());
                setLoginPassword(manager);
                managers.add(manager);
                entry.getManagers().add(new GenerationManifest.ManagerEntry(
                        dialerId(manager), manager.getSourceUserId(), manager.getEmail(), AGENT_PASSWORD));
            }

            // Agents, evenly / conditionally-evenly distributed across the brand's managers.
            // agentsPerManager[i] = agents under managers.get(i); managerOfAgent maps each agent index to
            // its manager index, so the import can set the manager_source_id link (manager_relations row).
            int[] agentsPerManager = managers.isEmpty()
                    ? new int[0]
                    : plan.getAgentDistribution().split(plan.getUsersPerBrand(), managers.size());
            int[] managerOfAgent = new int[plan.getUsersPerBrand()];
            if (!managers.isEmpty()) {
                int ai = 0;
                for (int mi = 0; mi < managers.size(); mi++) {
                    for (int k = 0; k < agentsPerManager[mi] && ai < managerOfAgent.length; k++) {
                        managerOfAgent[ai++] = mi;
                    }
                }
            }

            List<TestBrandUser> agents = new ArrayList<>();
            for (int u = 0; u < plan.getUsersPerBrand(); u++) {
                Long managerSourceId = managers.isEmpty()
                        ? null : managers.get(managerOfAgent[u]).getSourceUserId();
                TestBrandUser agent = (managerSourceId == null)
                        ? brandUserFactory.importMapped(brand.getId())
                        : brandUserFactory.importAgentUnderManager(brand.getId(), managerSourceId);
                setLoginPassword(agent);
                agents.add(agent);
                GenerationManifest.AgentEntry agentEntry = new GenerationManifest.AgentEntry(
                        dialerId(agent), agent.getSourceUserId(), agent.getEmail(), AGENT_PASSWORD);
                agentEntry.setManagerExternalId(managerSourceId);
                entry.getAgents().add(agentEntry);
            }

            // Record how many agents ended up under each manager (relationship count for the report).
            for (int mi = 0; mi < managers.size(); mi++) {
                entry.getManagers().get(mi).setAgentCount(agentsPerManager[mi]);
            }

            // --- Enable clients-integration BEFORE importing any leads. ---
            // The import-leads handler returns 403 unless the brand's ClientsIntegrationEnabled flag is
            // on. enableLeadsIntegration() is idempotent per brand and keeps users-integration on, so
            // the api key from enableIntegration() stays valid for both user and lead imports.
            if (plan.getLeads() > 0) {
                leadFactory.enableLeadsIntegration(brand.getId());
            }

            // --- Trunks: country-specific first, then global. ---
            // SIP-trunk names are ≤16-char, pure-alnum (BE: ≤16, Latin+digits+space/-/_ , no consecutive
            // specials → alnum is safest). Country: "<CC><runId><nn>" (e.g. GBa1b201); global:
            // "GL<runId><nn>" (e.g. GLa1b201). Both are 2+4+2 = 8 chars, comfortably under 16.
            List<TestSipTrunk> trunks = new ArrayList<>();
            int trunkSeq = 0;
            Map<String, Integer> countryTrunks = plan.getCountryTrunks();
            if (countryTrunks != null) {
                for (Map.Entry<String, Integer> ct : countryTrunks.entrySet()) {
                    for (int t = 0; t < ct.getValue(); t++) {
                        String trunkName = ct.getKey() + runId + String.format("%02d", ++trunkSeq);
                        TestSipTrunk trunk = sipFactory.createForCountry(brand.getId(), ct.getKey(), true, trunkName);
                        trunks.add(trunk);
                        entry.getTrunks().add(trunk.getName() + " (" + ct.getKey() + ")");
                    }
                }
            }
            for (int g = 0; g < plan.getGlobalTrunks(); g++) {
                String trunkName = "GL" + runId + String.format("%02d", ++trunkSeq);
                TestSipTrunk trunk = sipFactory.createGlobal(brand.getId(), true, trunkName);
                trunks.add(trunk);
                entry.getTrunks().add(trunk.getName() + " (global)");
            }

            // --- Lead queues: distribute trunks across the queues; assign all brand USERS to each. ---
            // LeadQueue.usersIDs takes the DIALER internal user ids (not external_id); only mapped users
            // have one. Members are BOTH agents and managers. Trunk ids come back as Strings (api
            // shape) → parsed to long for the LQ.
            List<TestBrandUser> brandUsers = new ArrayList<>(agents);
            brandUsers.addAll(managers);
            List<Long> lqUserDialerIds = new ArrayList<>();
            List<String> lqUserEmails = new ArrayList<>();
            for (TestBrandUser u : brandUsers) {
                if (u.getDialerUserId() != null) {
                    lqUserDialerIds.add(u.getDialerUserId().longValue());
                    lqUserEmails.add(u.getEmail());
                }
            }
            int[] trunkSplit = plan.getLqTrunkDistribution().split(trunks.size(), plan.getLeadQueues());
            int cursor = 0;
            for (int q = 0; q < plan.getLeadQueues(); q++) {
                String lqName = label + " " + runId + " LQ "
                        + String.format("%02d", b + 1) + "-" + String.format("%02d", q + 1);
                List<Long> trunkIds = new ArrayList<>();
                List<String> trunkNames = new ArrayList<>();
                for (int k = 0; k < trunkSplit[q]; k++) {
                    TestSipTrunk t = trunks.get(cursor++);
                    trunkIds.add(parseTrunkId(t.getId()));
                    trunkNames.add(t.getName());
                }
                TestLeadQueue lq = lqFactory.createForBrand(
                        brand.getId(), brand.getName(), lqName, lqUserDialerIds, trunkIds);
                GenerationManifest.LqEntry lqEntry = entry.addLeadQueue(lq.getId(), lq.getName());
                lqEntry.getTrunks().addAll(trunkNames);
                lqEntry.getAgents().addAll(lqUserEmails);
            }

            // --- Customers + leads distributed across the COMBINED pool (agents + managers). ---
            // Both are assigned by external_id (source_user_id), NOT the Dialer user id; the backend does
            // not role-check the assignee, so a manager can own customers/leads (test data only). Order is
            // agents-then-managers, matching assigneeEntries, so the EVEN remainder lands on agents first.
            List<TestBrandUser> assignees = new ArrayList<>(agents);
            assignees.addAll(managers);
            List<GenerationManifest.AssignableEntry> assigneeEntries = new ArrayList<>();
            assigneeEntries.addAll(entry.getAgents());
            assigneeEntries.addAll(entry.getManagers());

            if (!assignees.isEmpty()) {
                String country = (countryTrunks == null ? null : countryTrunks.keySet().stream().findFirst().orElse(null));
                if (country == null) {
                    country = "GB";
                }
                int[] custSplit = plan.getCustomerDistribution().split(plan.getCustomers(), assignees.size());
                int[] leadSplit = plan.getLeadDistribution().split(plan.getLeads(), assignees.size());
                for (int i = 0; i < assignees.size(); i++) {
                    TestBrandUser u = assignees.get(i);
                    long extId = u.getSourceUserId();
                    String role = u.getRole();
                    for (int c = 0; c < custSplit[i]; c++) {
                        // CustomerFactory generates the customer phone internally — only the country is passed.
                        TestCustomer c0 = customerFactory.createForAgent(brand.getId(), extId, country);
                        entry.addCustomer(new GenerationManifest.CustomerRec(
                                String.valueOf(c0.getId()),
                                c0.getFirstName() + " " + c0.getLastName(),
                                c0.getEmail(),
                                c0.getCountry(),
                                extId,
                                role));
                    }
                    for (int l = 0; l < leadSplit[i]; l++) {
                        // TestLead exposes the source-system id as getLeadId() (no getClientId()); recorded as clientId.
                        TestLead l0 = leadFactory.importForAgent(apiKey, extId, country, leadPhone());
                        entry.addLead(new GenerationManifest.LeadRec(
                                l0.getLeadId(),
                                l0.getFirstName() + " " + l0.getLastName(),
                                l0.getPhoneNumber(),
                                l0.getCountry(),
                                extId,
                                role));
                    }
                    // Per-assignee relationship counts (assigneeEntries is in the same order as assignees).
                    assigneeEntries.get(i).setCustomerCount(custSplit[i]);
                    assigneeEntries.get(i).setLeadCount(leadSplit[i]);
                }
                entry.setCustomers(plan.getCustomers());
                entry.setLeads(plan.getLeads());
            }
        }
        return manifest;
    }

    /**
     * A 4-char lowercase alphanumeric run token (last 4 base36 chars of {@code System.nanoTime()}),
     * embedded in every generated name so readable names stay unique across runs — the BE enforces
     * unique lead-queue names, so two runs with the same {@code runLabel} must not collide.
     */
    private static String runToken() {
        String s = Long.toString(System.nanoTime(), 36).toLowerCase();
        return s.length() <= 4 ? s : s.substring(s.length() - 4);
    }

    /** api returns SIP-trunk ids as Strings; the LeadQueue create wants longs. */
    private static long parseTrunkId(String id) {
        try {
            return Long.parseLong(id);
        } catch (NumberFormatException e) {
            return 0L;
        }
    }

    /**
     * A unique, import-leads-accepted E164 UK mobile in the live {@code 07400–07499} block
     * ({@code +4474} + 8 digits) — see {@link #LEAD_PHONE_SEQ} for why the trunk-phone helpers and the
     * reserved {@code +447700900xxx} drama range are unusable for leads.
     */
    private static String leadPhone() {
        long suffix = Math.abs(LEAD_PHONE_SEQ.incrementAndGet()) % 100_000_000L;
        return String.format("+4474%08d", suffix);
    }
}
