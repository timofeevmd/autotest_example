package io.example.qa.api.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Singular;
import lombok.Value;

import java.util.List;

/**
 * Envelope for {@code POST /integration/import-leads}.
 *
 * <p>Verified contract — {@code api/internal/application/dto/integration.go}:
 * {@code ImportLeadsRequest} wraps the array as {@code {"leads":[...]}} (not a bare JSON array).
 * {@code validate:"required,dive"} on the {@code leads} field.
 */
@Value
@Builder
public class ImportLeadsRequestBody {

    @JsonProperty("leads")
    @Singular
    List<ImportLeadRequest> leads;
}
