package io.example.qa.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.example.qa.api.dto.request.ImportLeadRequest;
import io.example.qa.api.dto.request.ImportUserRequest;
import io.example.qa.api.dto.request.IntegrationFlagsRequest;
import org.testng.annotations.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The api {@code /integration/*} JSON contract differs by environment: pre-prod / release / prod
 * are snake_case ({@code users_integration_enabled}, {@code source_user_id}), while the develop build
 * deployed to STAGE is camelCase ({@code usersIntegrationEnabled}, {@code sourceUserId}). The
 * integration request DTOs therefore carry NO {@code @JsonProperty} names — {@link IntegrationJson}
 * picks the property naming per target env. These tests pin both serialisations.
 */
public class IntegrationJsonSerializationTest {

    private final ImportUserRequest user = ImportUserRequest.builder()
            .sourceUserId(123L).sourceFullName("Jane Roe")
            .firstName("Jane").lastName("Roe").email("j@example.test")
            .createInternalUser(true).isManager(false).build();

    private final IntegrationFlagsRequest flags = IntegrationFlagsRequest.builder()
            .clientsIntegrationEnabled(false).usersIntegrationEnabled(true).build();

    private final ImportLeadRequest lead = ImportLeadRequest.builder()
            .leadId(7L).firstName("Lee").lastName("Doe").phoneNumber("+447400000000")
            .assignedAgentId(99L).leadQueueName("Q1").build();

    @Test public void snakeCaseEnvSerialisesSnake() throws Exception {
        ObjectMapper m = IntegrationJson.mapper(false);
        assertThat(m.writeValueAsString(user))
                .contains("\"source_user_id\"", "\"source_full_name\"", "\"first_name\"",
                        "\"create_internal_user\"", "\"is_manager\"")
                .doesNotContain("sourceUserId", "createInternalUser");
        assertThat(m.writeValueAsString(flags))
                .contains("\"users_integration_enabled\"", "\"clients_integration_enabled\"");
        assertThat(m.writeValueAsString(lead))
                .contains("\"lead_id\"", "\"phone_number\"", "\"assigned_agent_id\"", "\"lead_queue_name\"");
    }

    @Test public void camelCaseEnvSerialisesCamel() throws Exception {
        ObjectMapper m = IntegrationJson.mapper(true);
        assertThat(m.writeValueAsString(user))
                .contains("\"sourceUserId\"", "\"sourceFullName\"", "\"firstName\"",
                        "\"createInternalUser\"", "\"isManager\"")
                .doesNotContain("source_user_id", "create_internal_user");
        assertThat(m.writeValueAsString(flags))
                .contains("\"usersIntegrationEnabled\"", "\"clientsIntegrationEnabled\"");
        assertThat(m.writeValueAsString(lead))
                .contains("\"leadId\"", "\"phoneNumber\"", "\"assignedAgentId\"", "\"leadQueueName\"");
    }

    @Test public void nullFieldsOmitted() throws Exception {
        // managerSourceId / managerSourceIds are null here -> omitted (NON_NULL); rank / country null on the lead.
        ObjectMapper m = IntegrationJson.mapper(false);
        assertThat(m.writeValueAsString(user)).doesNotContain("manager_source_id");
        assertThat(m.writeValueAsString(lead)).doesNotContain("\"rank\"", "\"country\"");
    }
}
