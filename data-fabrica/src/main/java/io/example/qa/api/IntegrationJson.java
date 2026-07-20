package io.example.qa.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import io.example.qa.config.Config;
import io.restassured.config.ObjectMapperConfig;
import io.restassured.config.RestAssuredConfig;

/**
 * Env-aware JSON for the api {@code /integration/*} endpoints.
 *
 * <p>The integration JSON contract was renamed snake_case → camelCase on the api {@code develop}
 * build and is rolling out per env. Verified via each stand's live swagger on 2026-07-03:
 * STAGE and RELEASE are camelCase ({@code usersIntegrationEnabled}, {@code sourceUserId}); pre-prod
 * and prod are still snake_case ({@code users_integration_enabled}, {@code source_user_id}). The rename is confined to the
 * {@code /integration/*} DTOs (api {@code integration.go} + {@code customer.go}); brand / SIP /
 * lead-queue / status DTOs are unchanged.
 *
 * <p>Because the contract differs per env, the integration <em>request</em> DTOs carry NO
 * {@code @JsonProperty} names — the property naming is chosen here at call time and applied as a
 * per-call RestAssured {@link RestAssuredConfig} on the integration clients ONLY (never globally, so
 * the unchanged endpoints keep their own DTO mappings). Drive it explicitly with
 * {@code -DintegrationCamelCase=true|false}; otherwise it is inferred from the API host
 * ({@code .stage.} ⇒ camelCase) — see {@link Config#integrationCamelCase()}.
 *
 * <p>When the camelCase contract is promoted to the other envs, either extend the host check in
 * {@code Config} or pass {@code -DintegrationCamelCase=true} for that run; no DTO changes are needed.
 */
public final class IntegrationJson {

    private IntegrationJson() {
    }

    /** Jackson mapper that names integration properties for the given contract (true = camelCase). */
    public static ObjectMapper mapper(boolean camelCase) {
        return new ObjectMapper()
                .setSerializationInclusion(JsonInclude.Include.NON_NULL)
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
                .setPropertyNamingStrategy(camelCase
                        ? PropertyNamingStrategies.LOWER_CAMEL_CASE
                        : PropertyNamingStrategies.SNAKE_CASE);
    }

    /** Mapper for the env under test (resolved from {@link Config#integrationCamelCase()}). */
    public static ObjectMapper mapper() {
        return mapper(Config.integrationCamelCase());
    }

    /** RestAssured config that serialises/deserialises integration bodies in the env's naming. */
    public static RestAssuredConfig restConfig() {
        ObjectMapper mapper = mapper();
        return RestAssuredConfig.config().objectMapperConfig(
                ObjectMapperConfig.objectMapperConfig()
                        .jackson2ObjectMapperFactory((type, charset) -> mapper));
    }
}
