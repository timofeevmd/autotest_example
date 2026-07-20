package io.example.qa.gen;

import org.testng.annotations.Test;
import static org.assertj.core.api.Assertions.assertThat;

public class GenerationManifestTest {

    @Test public void serialisesBrandManagerAgentToJson() {
        GenerationManifest m = new GenerationManifest("pre-prod", "demo24");
        GenerationManifest.BrandEntry b = m.addBrand(44, "TDG a1b2 Brand 01");
        GenerationManifest.ManagerEntry mgr =
                new GenerationManifest.ManagerEntry(201, 999L, "m@example.test", "Test1234!");
        mgr.setAgentCount(1);
        mgr.setCustomerCount(3);
        mgr.setLeadCount(1);
        b.getManagers().add(mgr);
        GenerationManifest.AgentEntry agent =
                new GenerationManifest.AgentEntry(101, 100200300L, "a@example.test", "Test1234!");
        agent.setManagerExternalId(999L);
        agent.setCustomerCount(7);
        agent.setLeadCount(3);
        b.getAgents().add(agent);
        b.setCustomers(10);
        GenerationManifest.LqEntry lq = b.addLeadQueue(900L, "TDG a1b2 LQ 01-01");
        lq.getTrunks().add("GBa1b201");
        lq.getAgents().add("a@example.test");
        String json = m.toJson();
        assertThat(json).contains("\"env\"").contains("pre-prod")
                .contains("100200300").contains("a@example.test").contains("\"customers\"")
                // enriched per-agent + lead-queue relationships serialise via Lombok @Data getters
                .contains("\"customerCount\" : 7").contains("\"leadCount\" : 3")
                // manager entity + agent→manager link serialise too
                .contains("m@example.test").contains("\"agentCount\" : 1")
                .contains("\"managerExternalId\" : 999")
                .contains("TDG a1b2 LQ 01-01").contains("GBa1b201");
    }

    @Test public void prettyTextListsCredentialsAndRelationships() {
        GenerationManifest m = new GenerationManifest("stage", null);
        GenerationManifest.BrandEntry b = m.addBrand(7, "TDG a1b2 Brand 01");
        GenerationManifest.ManagerEntry mgr =
                new GenerationManifest.ManagerEntry(8, 999L, "m@example.test", "Test1234!");
        mgr.setAgentCount(1);
        mgr.setCustomerCount(1);
        mgr.setLeadCount(1);
        b.getManagers().add(mgr);
        GenerationManifest.AgentEntry agent =
                new GenerationManifest.AgentEntry(9, 555L, "x@example.test", "Test1234!");
        agent.setManagerExternalId(999L);
        agent.setCustomerCount(4);
        agent.setLeadCount(2);
        b.getAgents().add(agent);
        GenerationManifest.LqEntry lq = b.addLeadQueue(901L, "TDG a1b2 LQ 01-01");
        lq.getTrunks().add("GLa1b201");
        lq.getAgents().add("x@example.test");
        String text = m.toPrettyText();
        assertThat(text).contains("brand 7").contains("x@example.test").contains("Test1234!")
                // managers + agents counts on the brand line
                .contains("managers: 1").contains("agents: 1")
                // the manager credential line and the agent→manager link
                .contains("manager ext-id=999").contains("m@example.test")
                .contains("manager=999")
                // enriched relationships rendered in the human-readable log
                .contains("customers=4").contains("leads=2")
                .contains("lead-queue 901").contains("TDG a1b2 LQ 01-01").contains("GLa1b201");
    }

    @Test public void markdownRendersTotalsTablesAndRelationships() {
        GenerationManifest m = new GenerationManifest("stage", "demo24");
        m.getStatuses().add("New");
        m.getStatuses().add("Closed");
        GenerationManifest.BrandEntry b = m.addBrand(7, "TDG a1b2 Brand 01");
        b.getTrunks().add("GBa1b201");
        b.setCustomers(4);
        b.setLeads(2);
        GenerationManifest.ManagerEntry mgr =
                new GenerationManifest.ManagerEntry(8, 999L, "m@example.test", "Test1234!");
        mgr.setAgentCount(1);
        mgr.setCustomerCount(2);
        mgr.setLeadCount(1);
        b.getManagers().add(mgr);
        GenerationManifest.AgentEntry agent =
                new GenerationManifest.AgentEntry(9, 555L, "x@example.test", "Test1234!");
        agent.setManagerExternalId(999L);
        agent.setCustomerCount(2);
        agent.setLeadCount(1);
        b.getAgents().add(agent);
        GenerationManifest.LqEntry lq = b.addLeadQueue(901L, "TDG a1b2 LQ 01-01");
        lq.getTrunks().add("GBa1b201");
        lq.getAgents().add("x@example.test");
        lq.getAgents().add("m@example.test");
        // one customer on the agent + one on the manager + one lead on the agent → individual rows
        b.addCustomer(new GenerationManifest.CustomerRec(
                "5001", "John Doe", "qa-cust-1@example.test", "GB", 555L, "Agent"));
        b.addCustomer(new GenerationManifest.CustomerRec(
                "5002", "Sue Ray", "qa-cust-2@example.test", "GB", 999L, "Manager"));
        b.addLead(new GenerationManifest.LeadRec(
                700111222L, "Jane Roe", "+447400000001", "GB", 555L, "Agent"));
        String md = m.toMarkdown();
        assertThat(md)
                // title + totals summary (managers now counted)
                .contains("# Test-data generation report")
                .contains("**env:** `stage`").contains("**label:** `demo24`")
                .contains("**brands:** 1").contains("**managers:** 1").contains("**agents:** 1")
                .contains("**statuses:** 2").contains("**customers:** 4").contains("**leads:** 2")
                // global statuses
                .contains("## Global statuses").contains("- New").contains("- Closed")
                // per-brand header
                .contains("## Brand 7 — TDG a1b2 Brand 01")
                // managers table (manager↔agents/customers/leads relationship)
                .contains("| Manager (userId) | external_id | login | password | agents | customers | leads |")
                .contains("| 8 | 999 | m@example.test | Test1234! | 1 | 2 | 1 |")
                // agents table now carries the manager (ext-id) column
                .contains("| Agent (userId) | external_id | login | password | manager (ext-id) | customers | leads |")
                .contains("| 9 | 555 | x@example.test | Test1234! | 999 | 2 | 1 |")
                // SIP trunks section
                .contains("### SIP trunks").contains("- GBa1b201")
                // lead-queue table — members are agents + managers
                .contains("| Lead queue (id) | name | trunks | users (agents + managers) |")
                .contains("| 901 | TDG a1b2 LQ 01-01 | GBa1b201 | x@example.test, m@example.test |")
                // per-item customers table — one row per CustomerRec, with assignee role
                .contains("### Customers")
                .contains("| id | name | email | country | assignee (ext-id) | role |")
                .contains("| 5001 | John Doe | qa-cust-1@example.test | GB | 555 | Agent |")
                .contains("| 5002 | Sue Ray | qa-cust-2@example.test | GB | 999 | Manager |")
                // per-item leads table — one row per LeadRec, with assignee role
                .contains("### Leads")
                .contains("| client_id | name | phone | country | assignee (ext-id) | role |")
                .contains("| 700111222 | Jane Roe | +447400000001 | GB | 555 | Agent |");
    }
}
