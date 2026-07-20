package io.example.qa.api.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Body of {@code PUT /admin/dialer-settings} (api {@code UpdateDialerSettingsRequest}) — the
 * Progressive Dialer settings (EXAMPLE-2054). The endpoint is a FULL-REPLACE PUT on a single global
 * singleton row ({@code CHECK (id = 1)}), so EVERY field must be supplied; a partial body would reset
 * the omitted fields to their zero values and fail server-side range validation.
 * <p>
 * Server-side ranges (api dialer_settings service): {@code dialRatio} 1.0–5.0,
 * {@code targetAbandonRate} 0.1–100, {@code waitingPeriodSec} 5–30, {@code maxDialDurationSec} 10–300,
 * {@code wrapUpSec} 1–300, {@code smallPoolMinAgents} 1–100, {@code coldStartMinCalls} ≥1,
 * {@code coldStartCap} 1.0–5.0, {@code abandonRecoveryMin} 1–60, {@code whisperStrategy} == "sequential".
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DialerSettingsUpdateRequest {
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
