package io.example.qa.factory.model;

import lombok.Value;

/**
 * Immutable snapshot of a CRM customer provisioned for a single test run via
 * {@code POST /customers}. The {@code agentExternalId} is the agent's source-system id
 * (the value carried by {@link TestBrandUser#getSourceUserId()}), not the Dialer internal
 * user id. There is no DELETE-customer endpoint, so no cleanup is performed — callers that
 * need a clean stage must run the DB purge script in {@code reference_pool_cleanup}.
 */
@Value
public class TestCustomer {
    /** CRM-assigned unique id of the customer (dialerId as long from CreateCustomerResponse). */
    long id;
    long brandId;
    /** Agent's external_id (source-system id), as accepted by {@code POST /customers agentId}. */
    long agentExternalId;
    String firstName;
    String lastName;
    String email;
    String phoneNumber;
    String country;
    /** Always {@code false} for customers created via POST /customers (leads use is_lead=true). */
    boolean isLead;
}
