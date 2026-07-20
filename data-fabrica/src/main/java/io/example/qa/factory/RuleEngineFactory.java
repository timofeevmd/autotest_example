package io.example.qa.factory;

import io.example.qa.api.client.AuthApiClient;
import io.example.qa.api.client.RuleEngineApiClient;
import io.example.qa.api.dto.request.RuleDto;
import io.example.qa.api.dto.request.RuleSetCreateRequest;
import io.example.qa.api.dto.response.RuleSetResponse;
import io.example.qa.config.Config;
import io.example.qa.factory.model.TestRuleSet;
import io.qameta.allure.Step;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Fabrica that provisions real Example rule sets for autotests via the brand-scoped api (the
 * executable analog of a Postman seed). Rule sets are nested under a brand, so every {@code create}
 * takes the {@code brandId} the host test seeded via {@link BrandFactory}.
 * <p>
 * Each helper seeds the SIMPLEST valid rule set of its type so list / view / edit / delete / priority
 * / activation tests have stable data that needs no other entity: a {@code total_calls > 1} rule with
 * a Status {@code archiveLead}, Ranking {@code delta}, or Lead-Queue {@code assignToQueue} result. The
 * Queue result references a real Lead-Queue id (seeded by the host test). Names are generated to
 * satisfy ALL rule-set-name constraints at once: 1–64 chars, Latin + digits only (so neither the
 * length, charset, nor the no-consecutive-special-characters rule is tripped), unique per run, and
 * digit-prefixed so they read predictably in the DB.
 */
public class RuleEngineFactory {

    public static final String STATUS = "status";
    public static final String RANKING = "ranking";
    public static final String LEAD_QUEUE = "lead_queue";

    /** Process-wide unique sequence (seeded from nanoTime) — collision-proof across parallel classes. */
    private static final AtomicLong SEQ = new AtomicLong(System.nanoTime());

    private final AuthApiClient authApi = new AuthApiClient();
    private final RuleEngineApiClient ruleEngineApi = new RuleEngineApiClient();
    private final List<TestRuleSet> created = new ArrayList<>();

    private String adminToken;

    public String adminToken() {
        if (adminToken == null) {
            adminToken = authApi.login(Config.adminEmail(), Config.adminPassword()).getToken();
        }
        return adminToken;
    }

    /** A fresh, always-valid rule-set name (≤64 chars, Latin + digits, unique per call). */
    public static String uniqueName() {
        return "0Q" + Long.toString(SEQ.incrementAndGet(), 36);
    }

    // --- type-specific simplest-valid seeds ---

    /** Seed a Status rule set ({@code total_calls > 1} → Archive lead), Active by default. */
    @Step("Provision a Status rule set on brand {brandId} via API")
    public TestRuleSet createStatusRuleSet(long brandId) {
        return createStatusRuleSet(brandId, uniqueName(), true);
    }

    @Step("Provision a Status rule set {name} (active={active}) on brand {brandId} via API")
    public TestRuleSet createStatusRuleSet(long brandId, String name, boolean active) {
        return create(brandId, STATUS, name, active,
                totalCallsGreaterThanOne(), Map.of("archiveLead", true));
    }

    /** Seed a Ranking rule set ({@code total_calls > 1} → Rank delta +100), Active by default. */
    @Step("Provision a Ranking rule set on brand {brandId} via API")
    public TestRuleSet createRankingRuleSet(long brandId) {
        return createRankingRuleSet(brandId, uniqueName(), true);
    }

    @Step("Provision a Ranking rule set {name} (active={active}) on brand {brandId} via API")
    public TestRuleSet createRankingRuleSet(long brandId, String name, boolean active) {
        return create(brandId, RANKING, name, active,
                totalCallsGreaterThanOne(), Map.of("delta", 100));
    }

    /** Seed a Lead-Queue rule set ({@code rank > 1} → Assign to {@code queueId}), Active by default. */
    @Step("Provision a Lead-Queue rule set on brand {brandId} (queue {queueId}) via API")
    public TestRuleSet createQueueRuleSet(long brandId, long queueId) {
        return createQueueRuleSet(brandId, queueId, uniqueName(), true);
    }

    @Step("Provision a Lead-Queue rule set {name} (active={active}) on brand {brandId} via API")
    public TestRuleSet createQueueRuleSet(long brandId, long queueId, String name, boolean active) {
        List<RuleDto> rules = List.of(RuleDto.builder().type("rank").operator("gt").value(1).build());
        return create(brandId, LEAD_QUEUE, name, active, rules,
                Map.of("assignToQueue", (int) queueId));
    }

    private static List<RuleDto> totalCallsGreaterThanOne() {
        return List.of(RuleDto.builder().type("total_calls").operator("gt").value(1).build());
    }

    private TestRuleSet create(long brandId, String ruleType, String name, boolean active,
                               List<RuleDto> rules, Map<String, Object> result) {
        RuleSetResponse response = ruleEngineApi.create(adminToken(), brandId,
                RuleSetCreateRequest.builder()
                        .brandId(brandId)
                        .ruleType(ruleType)
                        .name(name)
                        .active(active)
                        .rules(rules)
                        .result(result)
                        .build());
        TestRuleSet ruleSet = new TestRuleSet(response.getId(), brandId, ruleType, name, active);
        created.add(ruleSet);
        return ruleSet;
    }

    // --- API oracles ---

    /** GET .../ruleset-list?type= — the rule set with this name, or {@code null} (keyed presence/absence). */
    @Step("Fetch {ruleType} rule set by name {name} on brand {brandId} via API (oracle)")
    public RuleSetResponse fetchByName(long brandId, String ruleType, String name) {
        return ruleEngineApi.findByName(adminToken(), brandId, ruleType, name);
    }

    /** GET .../ruleset-list?type= — all rule sets of {@code ruleType}, priority-ASC (ordering oracle). */
    @Step("List {ruleType} rule sets on brand {brandId} via API (oracle)")
    public List<RuleSetResponse> list(long brandId, String ruleType) {
        return ruleEngineApi.list(adminToken(), brandId, ruleType);
    }

    /** PATCH .../ruleset/{id}/priority — reorder a rule set (the deterministic analog of UI drag-drop). */
    @Step("Set {ruleType} rule set {ruleSetId} priority={priority} on brand {brandId} via API")
    public void setPriority(long brandId, long ruleSetId, int priority) {
        ruleEngineApi.setPriority(adminToken(), brandId, ruleSetId, priority);
    }

    public List<TestRuleSet> provisioned() {
        return java.util.Collections.unmodifiableList(created);
    }

    @Step("Clean up provisioned test rule sets")
    public void cleanup() {
        for (TestRuleSet ruleSet : created) {
            try {
                ruleEngineApi.delete(adminToken(), ruleSet.getBrandId(), ruleSet.getId());
            } catch (RuntimeException ignored) {
                // best-effort: never fail a run because cleanup of one rule set hiccuped
            }
        }
        created.clear();
    }
}
