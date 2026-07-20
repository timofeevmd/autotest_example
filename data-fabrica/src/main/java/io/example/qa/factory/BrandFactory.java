package io.example.qa.factory;

import io.example.qa.api.client.AuthApiClient;
import io.example.qa.api.client.BrandsApiClient;
import io.example.qa.api.dto.response.BrandResponse;
import io.example.qa.config.Config;
import io.example.qa.factory.model.TestBrand;
import io.qameta.allure.Step;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Fabrica that provisions real Example brands for autotests via the api (the executable
 * analog of a Postman seed). Brand names are generated to satisfy ALL constraints at once: 3–16
 * characters, Latin letters + digits only (so neither the allowed-charset nor the
 * no-consecutive-special-characters rule is ever tripped), and unique per run.
 * <p>
 * Every created brand is tracked so {@link #cleanup()} can delete it after a green run.
 */
public class BrandFactory {

    /**
     * Process-wide unique sequence, seeded from {@code nanoTime} so it also varies across runs.
     * {@code incrementAndGet} guarantees distinct values across all parallel classes/threads — the
     * millisecond-resolution timestamp it replaced collided when several classes seeded at once.
     */
    private static final AtomicLong SEQ = new AtomicLong(System.nanoTime());

    private final AuthApiClient authApi = new AuthApiClient();
    private final BrandsApiClient brandsApi = new BrandsApiClient();
    private final List<TestBrand> created = new ArrayList<>();

    private String adminToken;

    public String adminToken() {
        if (adminToken == null) {
            adminToken = authApi.login(Config.adminEmail(), Config.adminPassword()).getToken();
        }
        return adminToken;
    }

    /**
     * A fresh, always-valid brand name (≤16 chars, Latin + digits, unique per call). Use it both to
     * type into the Create-brand UI and to seed a brand via {@link #create(String)}.
     * <p>
     * The leading {@code 0} is deliberate: the brands list is ordered by {@code name ASC} and
     * paginated, so a digit-prefixed name always sorts to the very top (digits precede letters in
     * ASCII) — keeping every seeded brand on page 1, robustly, even when parallel classes seed
     * several brands at once. The {@code QA} marker keeps the test data identifiable in the DB.
     */
    public static String uniqueName() {
        // "0Q" + base-36 of a process-wide atomic sequence — alphanumeric, ≤16, collision-proof
        // across parallel classes. The leading "0Q" keeps it on page 1 (digits sort before letters).
        String s = Long.toString(SEQ.incrementAndGet(), 36);
        if (s.length() > 14) {
            s = s.substring(s.length() - 14);   // keep the low-order (varying) digits, total ≤ 16
        }
        return "0Q" + s;
    }

    @Step("Provision a Example test brand via API")
    public TestBrand create() {
        return create(uniqueName());
    }

    @Step("Provision a Example test brand {name} via API")
    public TestBrand create(String name) {
        BrandResponse response = brandsApi.create(adminToken(), name);
        TestBrand brand = new TestBrand(response.getId(), response.getName());
        created.add(brand);
        return brand;
    }

    /** GET /brands?search= — the API oracle a UI list/create/delete assertion is cross-checked against. */
    @Step("Fetch brand by name {name} via API (oracle)")
    public BrandResponse fetchByName(String name) {
        return brandsApi.findByName(adminToken(), name);
    }

    /** GET /brands/{id} — the API oracle for an edited brand's persisted name. */
    @Step("Fetch brand {brandId} via API (oracle)")
    public BrandResponse fetch(long brandId) {
        return brandsApi.getById(adminToken(), brandId);
    }

    /** GET /brands items[0] — the API oracle for the first card rendered in the list. */
    @Step("Fetch the first brand in the list via API (oracle)")
    public BrandResponse fetchFirst() {
        return brandsApi.firstBrand(adminToken());
    }

    /** All brands provisioned so far — surfaced as reproduction data when a test fails. */
    public List<TestBrand> provisioned() {
        return java.util.Collections.unmodifiableList(created);
    }

    /** Deletes a brand found by name — used to clean up brands created through the UI. */
    @Step("Delete the brand with name {name} (cleanup)")
    public void deleteByName(String name) {
        try {
            BrandResponse brand = brandsApi.findByName(adminToken(), name);
            if (brand != null && brand.getId() != null) {
                brandsApi.delete(adminToken(), brand.getId());
            }
        } catch (RuntimeException ignored) {
            // best-effort cleanup
        }
    }

    @Step("Clean up provisioned test brands")
    public void cleanup() {
        for (TestBrand brand : created) {
            try {
                brandsApi.delete(adminToken(), brand.getId());
            } catch (RuntimeException ignored) {
                // best-effort: never fail a run because cleanup of one brand hiccuped
            }
        }
        created.clear();
    }
}
