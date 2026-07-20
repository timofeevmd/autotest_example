package io.example.qa.factory;

import io.example.qa.api.client.AuthApiClient;
import io.example.qa.api.client.CustomersApiClient;
import io.example.qa.api.dto.request.CustomerCreateRequest;
import io.example.qa.api.dto.response.CustomerResponse;
import io.example.qa.config.Config;
import io.example.qa.factory.model.TestCustomer;
import io.example.qa.util.Fake;
import io.qameta.allure.Step;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Provisions CRM customers ({@code is_lead=false}) via {@code POST /customers}, assigned to an
 * agent by the agent's external_id (source-system id).
 *
 * <p>There is no {@code DELETE /customers} endpoint, so no {@code cleanup()} is provided.
 * Tests that need a clean environment must use the DB purge script in
 * {@code reference_pool_cleanup}.
 *
 * <p>Usage:
 * <pre>{@code
 * CustomerFactory customerFactory = new CustomerFactory();
 * TestCustomer c = customerFactory.createForAgent(brand.getId(), agent.getSourceUserId(), "GB");
 * assertThat(c.getId()).isPositive();
 * }</pre>
 */
public class CustomerFactory {

    /**
     * Process-wide sequence seeded from nanoTime — ensures unique phone numbers across parallel
     * test classes without coordination.
     */
    private static final AtomicLong SEQ = new AtomicLong(System.nanoTime());

    private final AuthApiClient authApi = new AuthApiClient();
    private final CustomersApiClient customersApi = new CustomersApiClient();
    private final List<TestCustomer> created = new ArrayList<>();

    private String adminToken;

    /** Lazily-obtained admin Bearer token (cached for the lifetime of this factory instance). */
    public String adminToken() {
        if (adminToken == null) {
            adminToken = authApi.login(Config.adminEmail(), Config.adminPassword()).getToken();
        }
        return adminToken;
    }

    /**
     * Generates a unique test email that is safe to use in any environment.
     * Pattern: {@code qa-cust-<ms>-<base36seq>@example.test}
     */
    private static String uniqueEmail() {
        return "qa-cust-" + System.currentTimeMillis() + "-"
                + Long.toString(SEQ.incrementAndGet(), 36) + "@example.test";
    }

    /**
     * Generates a unique E.164 UK phone number derived from the sequential counter.
     * The counter is truncated to the last 8 digits to stay within the 20-char max,
     * and prefixed with {@code +447700} (a OFCOM-designated test range).
     */
    private static String uniquePhone() {
        long seq = SEQ.incrementAndGet();
        // Keep 8 digits: 0..99_999_999  (covers the 07700 900000-999999 range and beyond)
        long suffix = Math.abs(seq) % 100_000_000L;
        return String.format("+4477%08d", suffix);
    }

    /**
     * Creates a CRM customer assigned to the given agent (by external_id) on the given brand.
     *
     * @param brandId         the brand's internal id
     * @param agentExternalId the agent's source-system (external) id — NOT the Dialer internal user id
     * @param country         ISO alpha-2 country code, e.g. {@code "GB"}
     * @return an immutable {@link TestCustomer} snapshot
     */
    @Step("Provision a customer on brand {brandId} for agent ext-id {agentExternalId} via API")
    public TestCustomer createForAgent(long brandId, long agentExternalId, String country) {
        String first = Fake.get().name().firstName();
        String last  = Fake.get().name().lastName();
        String email = uniqueEmail();
        String phone = uniquePhone();

        CustomerCreateRequest req = CustomerCreateRequest.builder()
                .firstName(first)
                .lastName(last)
                .email(email)
                .phoneNumber(phone)
                .country(country)
                .agentId(agentExternalId)
                .brandId(brandId)
                .build();

        CustomerResponse r = customersApi.create(adminToken(), req);

        TestCustomer c = new TestCustomer(
                r.getId(),
                brandId,
                agentExternalId,
                first,
                last,
                email,
                phone,
                country,
                false
        );
        created.add(c);
        return c;
    }

    /**
     * Fetches the current persisted state of a provisioned customer from the API.
     *
     * @param customerId the CRM internal id returned by {@link #createForAgent}
     * @return the API response (oracle for assertions)
     */
    @Step("Fetch customer {customerId} via API (oracle)")
    public CustomerResponse fetchById(long customerId) {
        return customersApi.fetchById(adminToken(), customerId);
    }

    /** Returns an unmodifiable view of all customers provisioned in this factory instance. */
    public List<TestCustomer> provisioned() {
        return Collections.unmodifiableList(created);
    }
}
