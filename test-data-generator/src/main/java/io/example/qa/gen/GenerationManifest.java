package io.example.qa.gen;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import lombok.Data;
import lombok.Getter;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Accumulates everything the generator created; serialises to JSON (artifact) + pretty text (log). */
@Getter
public class GenerationManifest {

    private static final ObjectMapper MAPPER =
            new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT)
                              .setSerializationInclusion(JsonInclude.Include.NON_NULL);

    private final String env;
    private final String runLabel;
    private final List<String> statuses = new ArrayList<>();
    private final List<BrandEntry> brands = new ArrayList<>();

    public GenerationManifest(String env, String runLabel) {
        this.env = env;
        this.runLabel = runLabel;
    }

    public BrandEntry addBrand(long id, String name) {
        BrandEntry b = new BrandEntry(id, name);
        brands.add(b);
        return b;
    }

    public String toJson() {
        try {
            return MAPPER.writeValueAsString(this);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("manifest serialise failed", e);
        }
    }

    public void writeJson(Path p) {
        try {
            Files.writeString(p, toJson());
        } catch (IOException e) {
            throw new IllegalStateException("manifest write failed: " + p, e);
        }
    }

    /**
     * Render a GitHub-flavored-Markdown report of the enriched model:
     * a totals summary, the global statuses, and per-brand the agent / SIP-trunk / lead-queue
     * relationships (agent↔customers/leads via customerCount/leadCount; LQ↔trunks/agents via LqEntry).
     * Values are alnum/emails/phones, so no escaping is applied.
     */
    public String toMarkdown() {
        int totalManagers = 0, totalAgents = 0, totalTrunks = 0, totalLeadQueues = 0, totalCustomers = 0, totalLeads = 0;
        for (BrandEntry b : brands) {
            totalManagers += b.getManagers().size();
            totalAgents += b.getAgents().size();
            totalTrunks += b.getTrunks().size();
            totalLeadQueues += b.getLeadQueues().size();
            totalCustomers += b.getCustomers();
            totalLeads += b.getLeads();
        }

        StringBuilder sb = new StringBuilder();
        sb.append("# Test-data generation report\n\n");
        sb.append("**env:** `").append(env).append("`")
          .append(" · **label:** `").append(runLabel == null ? "-" : runLabel).append("`")
          .append(" · **brands:** ").append(brands.size())
          .append(" · **managers:** ").append(totalManagers)
          .append(" · **agents:** ").append(totalAgents)
          .append(" · **trunks:** ").append(totalTrunks)
          .append(" · **lead-queues:** ").append(totalLeadQueues)
          .append(" · **statuses:** ").append(statuses.size())
          .append(" · **customers:** ").append(totalCustomers)
          .append(" · **leads:** ").append(totalLeads)
          .append("\n\n");

        sb.append("## Global statuses\n\n");
        if (statuses.isEmpty()) {
            sb.append("_none_\n");
        } else {
            for (String s : statuses) {
                sb.append("- ").append(s).append('\n');
            }
        }
        sb.append('\n');

        for (BrandEntry b : brands) {
            sb.append("## Brand ").append(b.getId()).append(" — ").append(b.getName()).append("\n\n");

            sb.append("### Managers\n\n");
            sb.append("| Manager (userId) | external_id | login | password | agents | customers | leads |\n");
            sb.append("|---|---|---|---|---|---|---|\n");
            if (b.getManagers().isEmpty()) {
                sb.append("| _none_ |  |  |  |  |  |  |\n");
            } else {
                for (ManagerEntry mgr : b.getManagers()) {
                    sb.append("| ").append(mgr.getDialerUserId())
                      .append(" | ").append(mgr.getExternalId())
                      .append(" | ").append(mgr.getEmail())
                      .append(" | ").append(mgr.getPassword())
                      .append(" | ").append(mgr.getAgentCount())
                      .append(" | ").append(mgr.getCustomerCount())
                      .append(" | ").append(mgr.getLeadCount())
                      .append(" |\n");
                }
            }
            sb.append('\n');

            sb.append("### Agents\n\n");
            sb.append("| Agent (userId) | external_id | login | password | manager (ext-id) | customers | leads |\n");
            sb.append("|---|---|---|---|---|---|---|\n");
            if (b.getAgents().isEmpty()) {
                sb.append("| _none_ |  |  |  |  |  |  |\n");
            } else {
                for (AgentEntry a : b.getAgents()) {
                    sb.append("| ").append(a.getDialerUserId())
                      .append(" | ").append(a.getExternalId())
                      .append(" | ").append(a.getEmail())
                      .append(" | ").append(a.getPassword())
                      .append(" | ").append(a.getManagerExternalId() == null ? "-" : a.getManagerExternalId())
                      .append(" | ").append(a.getCustomerCount())
                      .append(" | ").append(a.getLeadCount())
                      .append(" |\n");
                }
            }
            sb.append('\n');

            sb.append("### SIP trunks\n\n");
            if (b.getTrunks().isEmpty()) {
                sb.append("_none_\n");
            } else {
                for (String t : b.getTrunks()) {
                    sb.append("- ").append(t).append('\n');
                }
            }
            sb.append('\n');

            sb.append("### Lead queues\n\n");
            sb.append("| Lead queue (id) | name | trunks | users (agents + managers) |\n");
            sb.append("|---|---|---|---|\n");
            if (b.getLeadQueues().isEmpty()) {
                sb.append("| _none_ |  |  |  |\n");
            } else {
                for (LqEntry q : b.getLeadQueues()) {
                    sb.append("| ").append(q.getId())
                      .append(" | ").append(q.getName())
                      .append(" | ").append(String.join(", ", q.getTrunks()))
                      .append(" | ").append(String.join(", ", q.getAgents()))
                      .append(" |\n");
                }
            }
            sb.append('\n');

            sb.append("### Customers\n\n");
            sb.append("| id | name | email | country | assignee (ext-id) | role |\n");
            sb.append("|---|---|---|---|---|---|\n");
            if (b.getCustomerRecs().isEmpty()) {
                sb.append("| _none_ |  |  |  |  |  |\n");
            } else {
                for (CustomerRec c : b.getCustomerRecs()) {
                    sb.append("| ").append(c.getId())
                      .append(" | ").append(c.getName())
                      .append(" | ").append(c.getEmail())
                      .append(" | ").append(c.getCountry())
                      .append(" | ").append(c.getAgentExternalId())
                      .append(" | ").append(c.getAssigneeRole())
                      .append(" |\n");
                }
            }
            sb.append('\n');

            sb.append("### Leads\n\n");
            sb.append("| client_id | name | phone | country | assignee (ext-id) | role |\n");
            sb.append("|---|---|---|---|---|---|\n");
            if (b.getLeadRecs().isEmpty()) {
                sb.append("| _none_ |  |  |  |  |  |\n");
            } else {
                for (LeadRec l : b.getLeadRecs()) {
                    sb.append("| ").append(l.getClientId())
                      .append(" | ").append(l.getName())
                      .append(" | ").append(l.getPhone())
                      .append(" | ").append(l.getCountry())
                      .append(" | ").append(l.getAgentExternalId())
                      .append(" | ").append(l.getAssigneeRole())
                      .append(" |\n");
                }
            }
            sb.append('\n');
        }
        return sb.toString();
    }

    public String toPrettyText() {
        StringBuilder sb = new StringBuilder();
        sb.append("=== Test-data generation manifest ===\n");
        sb.append("env: ").append(env);
        if (runLabel != null) sb.append("  label: ").append(runLabel);
        sb.append('\n').append("global statuses: ").append(statuses.size()).append('\n');
        for (BrandEntry b : brands) {
            sb.append("\nbrand ").append(b.getId()).append(" \"").append(b.getName()).append("\"\n");
            sb.append("  managers: ").append(b.getManagers().size())
              .append("  agents: ").append(b.getAgents().size())
              .append("  trunks: ").append(b.getTrunks().size())
              .append("  lead-queues: ").append(b.getLeadQueues().size())
              .append("  customers: ").append(b.getCustomers())
              .append("  leads: ").append(b.getLeads()).append('\n');
            for (ManagerEntry mgr : b.getManagers()) {
                sb.append("    manager ext-id=").append(mgr.getExternalId())
                  .append(" login=").append(mgr.getEmail())
                  .append(" pass=").append(mgr.getPassword())
                  .append(" agents=").append(mgr.getAgentCount())
                  .append(" customers=").append(mgr.getCustomerCount())
                  .append(" leads=").append(mgr.getLeadCount()).append('\n');
            }
            for (AgentEntry a : b.getAgents()) {
                sb.append("    agent ext-id=").append(a.getExternalId())
                  .append(" login=").append(a.getEmail())
                  .append(" pass=").append(a.getPassword())
                  .append(" manager=").append(a.getManagerExternalId() == null ? "-" : a.getManagerExternalId())
                  .append(" customers=").append(a.getCustomerCount())
                  .append(" leads=").append(a.getLeadCount()).append('\n');
            }
            for (LqEntry q : b.getLeadQueues()) {
                sb.append("    lead-queue ").append(q.getId()).append(" \"").append(q.getName()).append("\"\n");
                sb.append("      trunks: ").append(q.getTrunks()).append('\n');
                sb.append("      agents: ").append(q.getAgents()).append('\n');
            }
        }
        return sb.toString();
    }

    @Data
    public static class BrandEntry {
        private final long id;
        private final String name;
        private final List<ManagerEntry> managers = new ArrayList<>();
        private final List<AgentEntry> agents = new ArrayList<>();
        private final List<String> trunks = new ArrayList<>();
        private final List<LqEntry> leadQueues = new ArrayList<>();
        /** Every customer provisioned on this brand, recorded per-item (the {@code customers} int is the total). */
        private final List<CustomerRec> customerRecs = new ArrayList<>();
        /** Every lead provisioned on this brand, recorded per-item (the {@code leads} int is the total). */
        private final List<LeadRec> leadRecs = new ArrayList<>();
        private int customers;
        private int leads;

        /** Append a lead-queue to this brand and return it so the caller can fill trunks/agents. */
        public LqEntry addLeadQueue(long id, String name) {
            LqEntry q = new LqEntry(id, name);
            leadQueues.add(q);
            return q;
        }

        /** Record one provisioned customer for this brand (mirrors {@link #addLeadQueue}). */
        public void addCustomer(CustomerRec rec) {
            customerRecs.add(rec);
        }

        /** Record one provisioned lead for this brand (mirrors {@link #addLeadQueue}). */
        public void addLead(LeadRec rec) {
            leadRecs.add(rec);
        }
    }

    /** A single CRM customer provisioned by the run (parents the per-brand customer list). */
    @Data
    public static class CustomerRec {
        private final String id;
        private final String name;
        private final String email;
        private final String country;
        /** external_id of the user (agent OR manager) this customer is assigned to. */
        private final long agentExternalId;
        /** Role of the assignee — "Agent" or "Manager". */
        private final String assigneeRole;
    }

    /** A single lead provisioned by the run (parents the per-brand lead list). */
    @Data
    public static class LeadRec {
        private final long clientId;
        private final String name;
        private final String phone;
        private final String country;
        /** external_id of the user (agent OR manager) this lead is assigned to. */
        private final long agentExternalId;
        /** Role of the assignee — "Agent" or "Manager". */
        private final String assigneeRole;
    }

    /**
     * Common surface for the entities customers/leads can be distributed to. Both {@link AgentEntry}
     * and {@link ManagerEntry} implement it so the orchestrator can record per-assignee counts uniformly.
     */
    public interface AssignableEntry {
        long getExternalId();
        String roleLabel();
        void setCustomerCount(int customerCount);
        void setLeadCount(int leadCount);
    }

    @Data
    public static class AgentEntry implements AssignableEntry {
        private final long dialerUserId;
        private final long externalId;
        private final String email;
        private final String password;
        /** external_id of the manager this agent reports to, or null if unlinked. */
        private Long managerExternalId;
        /** How many customers were assigned to this agent (default 0, settable). */
        private int customerCount;
        /** How many leads were assigned to this agent (default 0, settable). */
        private int leadCount;

        /** Identity constructor kept for existing callers/tests (dropped {@code @AllArgsConstructor}). */
        public AgentEntry(long dialerUserId, long externalId, String email, String password) {
            this.dialerUserId = dialerUserId;
            this.externalId = externalId;
            this.email = email;
            this.password = password;
        }

        @Override public String roleLabel() { return "Agent"; }
    }

    /** A manager provisioned on the brand (parents its agents; can also own customers/leads). */
    @Data
    public static class ManagerEntry implements AssignableEntry {
        private final long dialerUserId;
        private final long externalId;
        private final String email;
        private final String password;
        /** How many agents report to this manager (default 0, settable). */
        private int agentCount;
        /** How many customers were assigned to this manager (default 0, settable). */
        private int customerCount;
        /** How many leads were assigned to this manager (default 0, settable). */
        private int leadCount;

        public ManagerEntry(long dialerUserId, long externalId, String email, String password) {
            this.dialerUserId = dialerUserId;
            this.externalId = externalId;
            this.email = email;
            this.password = password;
        }

        @Override public String roleLabel() { return "Manager"; }
    }

    /** A lead-queue and the brand entities (trunks + agents) wired into it, for relationship reporting. */
    @Data
    public static class LqEntry {
        private final long id;
        private final String name;
        /** Trunk names assigned to this lead-queue. */
        private final List<String> trunks = new ArrayList<>();
        /** Agent emails assigned to this lead-queue (emails chosen over external-ids for readability). */
        private final List<String> agents = new ArrayList<>();
    }
}
