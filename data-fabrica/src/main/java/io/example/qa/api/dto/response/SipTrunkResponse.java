package io.example.qa.api.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * SIP trunk entity as returned by api — the 201 body of {@code POST /brands/{brandId}/sip}, the
 * PATCH update body, and items of {@code GET /brands/{brandId}/sip}. The backend returns {@code id}
 * and {@code brandId} as STRINGS. Only the scalar fields the UI oracle asserts on are modelled; the
 * nested {@code countries}/{@code phoneNumbers} arrays (whose shape differs between create and list)
 * are ignored. {@code status} (up/down) is a live health-check result, so assertions key on
 * {@code enabled}/{@code isGlobal}, not on {@code status}.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class SipTrunkResponse {
    private String id;
    private String brandId;
    private String name;
    private String uri;
    private int port;
    private String username;
    private boolean enabled;

    // Pin the JSON name: Jackson would otherwise derive "global" from the isGlobal() getter.
    @JsonProperty("isGlobal")
    private boolean isGlobal;
    private String status;
    private double minuteCost;
    private int channelLimit;
    private String createdAt;
    private String updatedAt;
}
