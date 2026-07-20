package io.example.qa.factory;

import io.example.qa.api.client.AuthApiClient;
import io.example.qa.api.client.LeadQueueApiClient;
import io.example.qa.api.dto.request.LeadQueueCreateRequest;
import io.example.qa.api.dto.response.LeadQueueResponse;
import io.example.qa.config.Config;
import io.example.qa.factory.model.TestLeadQueue;
import io.qameta.allure.Step;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Fabrica that provisions real Example Lead Queues for autotests via the api. A queue spans one
 * or more host brands (seeded by {@link BrandFactory}); a bare brand with no users/trunks is accepted
 * (verified live on pre-prod). Names follow the same always-valid, page-1-sorting scheme as the other
 * factories ({@code "0Q"} + base-36 of a process-wide atomic sequence — Latin + digits, ≤64, unique
 * per run, sorts to the front of the name-ascending list). Every created queue is tracked for cleanup.
 */
public class LeadQueueFactory {

    /** Process-wide unique sequence (seeded from nanoTime) — collision-proof across parallel classes. */
    private static final AtomicLong SEQ = new AtomicLong(System.nanoTime());

    private final AuthApiClient authApi = new AuthApiClient();
    private final LeadQueueApiClient leadQueueApi = new LeadQueueApiClient();
    private final List<TestLeadQueue> created = new ArrayList<>();

    private String adminToken;

    public String adminToken() {
        if (adminToken == null) {
            adminToken = authApi.login(Config.adminEmail(), Config.adminPassword()).getToken();
        }
        return adminToken;
    }

    /** A fresh, always-valid lead-queue name (≤64 chars, Latin + digits, unique per call, sorts to page 1). */
    public static String uniqueName() {
        return "0Q" + Long.toString(SEQ.incrementAndGet(), 36);
    }

    /** Seed a Lead Queue on {@code brand} (no users / trunks), tracked for cleanup. */
    @Step("Provision a Lead Queue on brand {brandId} ({brandName}) via API")
    public TestLeadQueue createForBrand(long brandId, String brandName) {
        return createForBrand(brandId, brandName, uniqueName());
    }

    @Step("Provision a Lead Queue {name} on brand {brandId} via API")
    public TestLeadQueue createForBrand(long brandId, String brandName, String name) {
        return createForBrand(brandId, brandName, name, List.of(), List.of());
    }

    /** Seed a Lead Queue on {@code brand} with the given user / SIP-trunk ids attached. */
    @Step("Provision a Lead Queue {name} on brand {brandId} (users={userIds}, trunks={trunkIds}) via API")
    public TestLeadQueue createForBrand(long brandId, String brandName, String name,
                                        List<Long> userIds, List<Long> trunkIds) {
        LeadQueueResponse response = leadQueueApi.create(adminToken(),
                LeadQueueCreateRequest.builder()
                        .name(name)
                        .brand(LeadQueueCreateRequest.Brand.builder()
                                .id(brandId)
                                .name(brandName)
                                .usersIDs(userIds)
                                .sipTrunkIDs(trunkIds)
                                .build())
                        .build());
        TestLeadQueue queue = new TestLeadQueue(response.getId(), brandId, name);
        created.add(queue);
        return queue;
    }

    /**
     * Seed a Lead Queue spanning the given per-brand specs — each {@link LeadQueueCreateRequest.Brand}
     * pins one brand and that brand's own user / SIP-trunk ids. Used by the multi-brand coverage; the
     * backend maps each brand's entities independently (verified live). Tracked for cleanup by queue id.
     */
    @Step("Provision a multi-brand Lead Queue {name} via API")
    public TestLeadQueue createForBrands(String name, List<LeadQueueCreateRequest.Brand> brands) {
        LeadQueueResponse response = leadQueueApi.create(adminToken(),
                LeadQueueCreateRequest.builder().name(name).brands(brands).build());
        long firstBrand = brands.isEmpty() ? 0L : brands.get(0).getId();
        TestLeadQueue queue = new TestLeadQueue(response.getId(), firstBrand, name);
        created.add(queue);
        return queue;
    }

    /** PUT /leads-queues/{id} — replace the queue's whole brand/entity composition (keeps it tracked). */
    @Step("Update lead queue {id} composition via API")
    public LeadQueueResponse updateBrands(long id, String name, List<LeadQueueCreateRequest.Brand> brands) {
        LeadQueueResponse r = leadQueueApi.update(adminToken(), id,
                LeadQueueCreateRequest.builder().name(name).brands(brands).build());
        long firstBrand = brands.isEmpty() ? 0L : brands.get(0).getId();
        created.replaceAll(q -> q.getId() == id ? new TestLeadQueue(id, firstBrand, name) : q);
        return r;
    }

    /** GET /leads-queues/{id} — the API oracle for a created/edited queue. */
    @Step("Fetch lead queue {id} via API (oracle)")
    public LeadQueueResponse fetch(long id) {
        return leadQueueApi.get(adminToken(), id);
    }

    /** Status of GET /leads-queues/{id} — 200 if present, 404 once deleted (absence oracle). */
    @Step("Fetch lead queue {id} status via API (oracle)")
    public int status(long id) {
        return leadQueueApi.getStatus(adminToken(), id);
    }

    /** GET /leads-queues filtered by name — the first queue whose {@code leadName} equals {@code name}, or null. */
    @Step("Fetch lead queue by name {name} via API (oracle)")
    public LeadQueueResponse fetchByName(String name) {
        List<LeadQueueResponse> items = leadQueueApi.list(adminToken(),
                Map.of("page", 1, "perPage", 100, "leadQueueName", name)).getItems();
        return items == null ? null
                : items.stream().filter(q -> name.equals(q.getLeadName())).findFirst().orElse(null);
    }

    /**
     * GET /leads-queues sorted server-side by the Total-number-of-leads column — the names in the exact
     * order the API returns them ({@code sortBy=totalLeads}). Used as the UI↔API sort oracle: the table
     * row order must equal this list for the same sort. {@code order} is "asc" or "desc"; {@code perPage}
     * pins the page size to match the UI's request.
     */
    @Step("Fetch lead queue names sorted by totalLeads ({order}) via API (oracle)")
    public List<String> namesSortedByTotalLeads(String order, int perPage) {
        List<LeadQueueResponse> items = leadQueueApi.list(adminToken(),
                Map.of("page", 1, "perPage", perPage, "sortBy", "totalLeads", "sortOrder", order)).getItems();
        return items == null ? List.of()
                : items.stream().map(LeadQueueResponse::getLeadName).toList();
    }

    /** PUT /leads-queues/{id} — rename the queue (keeps the same single host brand). */
    @Step("Update lead queue {id} -> {newName} via API")
    public LeadQueueResponse rename(long id, long brandId, String brandName, String newName) {
        LeadQueueResponse r = leadQueueApi.update(adminToken(), id,
                LeadQueueCreateRequest.builder()
                        .name(newName)
                        .brand(LeadQueueCreateRequest.Brand.builder().id(brandId).name(brandName).build())
                        .build());
        // keep the tracked record in sync for cleanup
        created.replaceAll(q -> q.getId() == id ? new TestLeadQueue(id, brandId, newName) : q);
        return r;
    }

    public List<TestLeadQueue> provisioned() {
        return java.util.Collections.unmodifiableList(created);
    }

    /** Delete a queue found by name — used to clean up queues created through the UI. */
    @Step("Delete the lead queue named {name} (cleanup)")
    public void deleteByName(String name) {
        try {
            LeadQueueResponse q = fetchByName(name);
            if (q != null && q.getId() != null) {
                leadQueueApi.delete(adminToken(), q.getId());
            }
        } catch (RuntimeException ignored) {
            // best-effort cleanup
        }
    }

    @Step("Clean up provisioned test lead queues")
    public void cleanup() {
        for (TestLeadQueue queue : created) {
            try {
                leadQueueApi.delete(adminToken(), queue.getId());
            } catch (RuntimeException ignored) {
                // best-effort: never fail a run because cleanup of one queue hiccuped
            }
        }
        created.clear();
    }
}
