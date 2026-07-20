package io.example.qa.api.dto.request;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Body of {@code POST /brands/{brandId}/sip} (create) and the PATCH update of a SIP trunk (swagger:
 * SipTrunkCreateRequest / SipTrunkUpdateRequest). Wrapper types + {@code NON_NULL} let one DTO serve
 * both: a full create sets every field, while a partial PATCH (e.g. just {@code enabled} to toggle)
 * leaves the rest null and they are omitted.
 * <p>
 * Constraints: {@code name} 1–16 chars Latin+digits+space+hyphen+underscore (no consecutive specials);
 * {@code port} 0–65535; {@code phoneNumbers} ≥1 (E.164, validated by libphonenumber); a GLOBAL trunk
 * ({@code isGlobal=true}) must have NO countries, a non-global one ≥1 {@code countries} id.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SipTrunkCreateRequest {
    private String name;
    private String uri;
    private Integer port;
    private String username;
    private String password;
    private Boolean enabled;
    private Boolean isGlobal;
    private Double minuteCost;
    private Integer channelLimit;
    private List<Long> countries;
    private List<DialPhoneNumberRequest> phoneNumbers;
    private Boolean useAvpf;
    private Boolean iceSupport;
    private Boolean rtcpMux;
}
