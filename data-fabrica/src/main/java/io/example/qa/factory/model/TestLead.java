package io.example.qa.factory.model;

import lombok.Value;

/**
 * Immutable snapshot of a lead provisioned via {@code POST /integration/import-leads}.
 *
 * <p>Leads are customers with {@code is_lead=true} in the CRM. The {@code leadId} corresponds
 * to the {@code lead_id} field sent in the import request (the source-system external id);
 * it is NOT the Dialer internal customer id.
 */
@Value
public class TestLead {

    /** Source-system (external) lead id — {@code lead_id} in the import request. */
    long leadId;

    /** External (source-system) user id of the assigned agent ({@code assigned_agent_id}). */
    long agentExternalId;

    String firstName;
    String lastName;
    String phoneNumber;
    String country;
}
