package io.example.qa.factory;

import io.example.qa.api.client.AuthApiClient;
import io.example.qa.api.client.CountriesApiClient;
import io.example.qa.api.client.SipTrunksApiClient;
import io.example.qa.api.dto.request.DialPhoneNumberRequest;
import io.example.qa.api.dto.request.SipTrunkCreateRequest;
import io.example.qa.api.dto.response.SipTrunkResponse;
import io.example.qa.config.Config;
import io.example.qa.factory.model.TestSipTrunk;
import io.qameta.allure.Step;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Fabrica that provisions real Example SIP trunks for autotests via the brand-scoped api (the
 * executable analog of a Postman seed). Trunks are nested under a brand, so every {@code create} takes
 * the {@code brandId} the host test seeded via {@link BrandFactory}.
 * <p>
 * Per the test rules, trunks use the real <b>SIP</b> provider connection (host/port/credentials) and
 * carry NO dialing prefix. Names satisfy all SIP-trunk-name constraints (1–16 chars, Latin + digits,
 * unique per run). Phone numbers are generated in a real, libphonenumber-valid country format — GB
 * uses the Ofcom test-reserved London range {@code +44 20 7946 0xxx} — so the backend's E.164
 * validation accepts them. Each created trunk is tracked so {@link #cleanup()} can delete it.
 */
public class SipTrunkFactory {

    /** SIP (ACTIVE) provider connection — see KB EXAMPLE-A-138. Prefix intentionally omitted. */
    public static final String SIP_URI = "sip.example.com";
    public static final int SIP_PORT = 5060;
    public static final String SIP_USERNAME = "sipuser";
    public static final String SIP_PASSWORD = "changeme";

    public static final int DEFAULT_CHANNEL_LIMIT = 5;

    /** Process-wide unique sequence (seeded from nanoTime) — collision-proof across parallel classes. */
    private static final AtomicLong SEQ = new AtomicLong(System.nanoTime());

    private final AuthApiClient authApi = new AuthApiClient();
    private final SipTrunksApiClient sipApi = new SipTrunksApiClient();
    private final CountriesApiClient countriesApi = new CountriesApiClient();
    private final List<TestSipTrunk> created = new ArrayList<>();

    private String adminToken;

    public String adminToken() {
        if (adminToken == null) {
            adminToken = authApi.login(Config.adminEmail(), Config.adminPassword()).getToken();
        }
        return adminToken;
    }

    /** A fresh, always-valid SIP-trunk name (≤16 chars, Latin + digits, unique per call). */
    public static String uniqueName() {
        String s = Long.toString(SEQ.incrementAndGet(), 36);
        if (s.length() > 14) {
            s = s.substring(s.length() - 14);
        }
        return "0Q" + s;
    }

    /**
     * A real-format, libphonenumber-valid GB phone number, unique per call: the Ofcom test-reserved
     * London range {@code +44 20 7946 0000–0999}. Use it for the per-country "specific" trunk number.
     */
    public static String gbPhone() {
        return "+442079460" + String.format("%03d", SEQ.incrementAndGet() % 1000);
    }

    /**
     * A real-format, libphonenumber-valid German mobile number, unique per call: the Telekom {@code 0151}
     * mobile range (+49 151 + 8 digits). Used to satisfy the per-country phone rule for a DE-bound trunk.
     */
    public static String dePhone() {
        return "+49151" + String.format("%08d", SEQ.incrementAndGet() % 100_000_000);
    }

    public long countryId(String code) {
        return countriesApi.findIdByCode(adminToken(), code);
    }

    /** A GLOBAL SIP trunk (serves all countries, no prefix) — the simplest valid seed. */
    @Step("Provision a global SIP SIP trunk on brand {brandId} via API")
    public TestSipTrunk createGlobal(long brandId, boolean enabled) {
        return create(buildSip(uniqueName(), enabled).isGlobal(true).countries(Collections.emptyList())
                .phoneNumbers(List.of(DialPhoneNumberRequest.builder().phone(gbPhone()).prefix("").build()))
                .build(), brandId);
    }

    /** A country-specific SIP trunk bound to {@code countryCode} with a matching-format phone, no prefix. */
    @Step("Provision a country-specific SIP SIP trunk ({countryCode}) on brand {brandId} via API")
    public TestSipTrunk createForCountry(long brandId, String countryCode, boolean enabled) {
        long cid = countryId(countryCode);
        return create(buildSip(uniqueName(), enabled).isGlobal(false).countries(List.of(cid))
                .phoneNumbers(List.of(DialPhoneNumberRequest.builder().phone(gbPhone()).prefix("").build()))
                .build(), brandId);
    }

    /** A GLOBAL SIP trunk with an explicit, human-readable {@code name} (still ≤16 chars, Latin+digits). */
    @Step("Provision a global SIP SIP trunk {name} on brand {brandId} via API")
    public TestSipTrunk createGlobal(long brandId, boolean enabled, String name) {
        return create(buildSip(name, enabled).isGlobal(true).countries(Collections.emptyList())
                .phoneNumbers(List.of(DialPhoneNumberRequest.builder().phone(gbPhone()).prefix("").build()))
                .build(), brandId);
    }

    /** A country-specific SIP trunk with an explicit, human-readable {@code name} (still ≤16 chars). */
    @Step("Provision a country-specific SIP SIP trunk {name} ({countryCode}) on brand {brandId} via API")
    public TestSipTrunk createForCountry(long brandId, String countryCode, boolean enabled, String name) {
        long cid = countryId(countryCode);
        return create(buildSip(name, enabled).isGlobal(false).countries(List.of(cid))
                .phoneNumbers(List.of(DialPhoneNumberRequest.builder().phone(gbPhone()).prefix("").build()))
                .build(), brandId);
    }

    private SipTrunkCreateRequest.SipTrunkCreateRequestBuilder buildSip(String name, boolean enabled) {
        return SipTrunkCreateRequest.builder()
                .name(name)
                .uri(SIP_URI)
                .port(SIP_PORT)
                .username(SIP_USERNAME)
                .password(SIP_PASSWORD)
                .enabled(enabled)
                .minuteCost(0.0)
                .channelLimit(DEFAULT_CHANNEL_LIMIT)
                .useAvpf(false)
                .iceSupport(false)
                .rtcpMux(false);
    }

    private TestSipTrunk create(SipTrunkCreateRequest req, long brandId) {
        SipTrunkResponse r = sipApi.create(adminToken(), brandId, req);
        TestSipTrunk trunk = new TestSipTrunk(r.getId(), brandId, r.getName(), r.getUri(),
                r.isGlobal(), r.isEnabled());
        created.add(trunk);
        return trunk;
    }

    /** GET .../sip?name= — the API oracle a UI table/create/delete assertion is cross-checked against. */
    @Step("Fetch SIP trunk by name {name} on brand {brandId} via API (oracle)")
    public SipTrunkResponse fetchByName(long brandId, String name) {
        return sipApi.findByName(adminToken(), brandId, name);
    }

    /** GET .../sip?name= — the country names bound to the trunk {@code name} (oracle for multi-country). */
    @Step("Fetch country names of SIP trunk {name} on brand {brandId} via API (oracle)")
    public List<String> countryNames(long brandId, String name) {
        return sipApi.findCountryNames(adminToken(), brandId, name);
    }

    public List<TestSipTrunk> provisioned() {
        return Collections.unmodifiableList(created);
    }

    /** Deletes a trunk found by name — used to clean up trunks created through the UI. */
    @Step("Delete the SIP trunk with name {name} on brand {brandId} (cleanup)")
    public void deleteByName(long brandId, String name) {
        try {
            SipTrunkResponse t = sipApi.findByName(adminToken(), brandId, name);
            if (t != null && t.getId() != null) {
                sipApi.delete(adminToken(), brandId, t.getId());
            }
        } catch (RuntimeException ignored) {
            // best-effort cleanup
        }
    }

    @Step("Clean up provisioned test SIP trunks")
    public void cleanup() {
        for (TestSipTrunk trunk : created) {
            try {
                sipApi.delete(adminToken(), trunk.getBrandId(), trunk.getId());
            } catch (RuntimeException ignored) {
                // best-effort: never fail a run because cleanup of one trunk hiccuped
            }
        }
        created.clear();
    }
}
