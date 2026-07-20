package io.example.qa.api.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Response of {@code GET/PUT /admin/dialer-settings} (api {@code DialerSettingsResponse}) — the
 * Progressive Dialer settings singleton (EXAMPLE-2054). The READ ORACLE a Progressive Dialer UI assertion
 * is cross-checked against (the UI changed iff this payload changed). Audit fields {@code createdAt} /
 * {@code updatedAt} are ignored.
 */
@Data
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class DialerSettingsResponse {
    private Integer id;
    private Boolean progressiveEnabled;
    private Double dialRatio;
    private Double targetAbandonRate;
    private Integer waitingPeriodSec;
    private Integer maxDialDurationSec;
    private Integer wrapUpSec;
    private Boolean smallPoolEnabled;
    private Integer smallPoolMinAgents;
    private Boolean coldStartEnabled;
    private Integer coldStartMinCalls;
    private Double coldStartCap;
    private Boolean abandonGuardEnabled;
    private Integer abandonRecoveryMin;
    private String whisperStrategy;
}
