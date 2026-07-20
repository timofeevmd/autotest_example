package io.example.qa.factory;

import io.example.qa.api.client.AuthApiClient;
import io.example.qa.api.client.DialerSettingsApiClient;
import io.example.qa.api.dto.request.DialerSettingsUpdateRequest;
import io.example.qa.api.dto.response.DialerSettingsResponse;
import io.example.qa.config.Config;
import io.qameta.allure.Step;

/**
 * Fabrica for the GLOBAL Progressive Dialer settings singleton (EXAMPLE-2054) — the executable analog of a
 * Postman seed. Unlike the brand-scoped factories, there is NO per-test isolation: {@code /admin/dialer-settings}
 * is one row shared by the whole environment, so the Progressive Dialer suite runs SERIALLY (its profile
 * sets {@code parallel="none"}) and this factory captures the pre-existing settings on first use and
 * restores them on a green class ({@link #cleanup()}), leaving the shared stand as it was found.
 * <p>
 * {@link #defaults()} is an all-valid baseline (every value inside both the FE and BE ranges) a test
 * mutates one field at a time from; {@link #fetch()} is the read oracle.
 */
public class DialerSettingsFactory {

    private final AuthApiClient authApi = new AuthApiClient();
    private final DialerSettingsApiClient api = new DialerSettingsApiClient();

    private String adminToken;
    /** The settings as they were before this factory's first mutation — restored on a green class. */
    private DialerSettingsResponse original;

    public String adminToken() {
        if (adminToken == null) {
            adminToken = authApi.login(Config.adminEmail(), Config.adminPassword()).getToken();
        }
        return adminToken;
    }

    /** An all-valid baseline request (inside FE and BE ranges); mutate one field for a focused test. */
    public static DialerSettingsUpdateRequest.DialerSettingsUpdateRequestBuilder defaults() {
        return DialerSettingsUpdateRequest.builder()
                .progressiveEnabled(false)
                .dialRatio(1.0)
                .targetAbandonRate(3.0)
                .waitingPeriodSec(15)
                .maxDialDurationSec(30)
                .wrapUpSec(10)
                .smallPoolEnabled(true)
                .smallPoolMinAgents(5)
                .coldStartEnabled(true)
                .coldStartMinCalls(20)
                .coldStartCap(1.3)
                .abandonGuardEnabled(true)
                .abandonRecoveryMin(5)
                .whisperStrategy("sequential");
    }

    /** GET /admin/dialer-settings — the read oracle a UI assertion is cross-checked against. */
    @Step("Fetch Progressive Dialer settings via API (oracle)")
    public DialerSettingsResponse fetch() {
        return api.get(adminToken());
    }

    /** PUT the given settings (full replace). Captures the pre-existing state once, for restore on green. */
    @Step("Apply Progressive Dialer settings via API")
    public DialerSettingsResponse apply(DialerSettingsUpdateRequest req) {
        captureOriginalOnce();
        return api.update(adminToken(), req);
    }

    /** Convenience: put the singleton into the all-valid baseline with the master toggle set as given. */
    @Step("Seed Progressive Dialer baseline (enabled={enabled}) via API")
    public DialerSettingsResponse seedBaseline(boolean enabled) {
        return apply(defaults().progressiveEnabled(enabled).build());
    }

    private void captureOriginalOnce() {
        if (original == null) {
            original = api.get(adminToken());
        }
    }

    /** Restore the settings to how they were before this factory mutated them (green-run cleanup). */
    @Step("Restore the original Progressive Dialer settings (cleanup)")
    public void cleanup() {
        if (original == null) {
            return;
        }
        try {
            api.update(adminToken(), toRequest(original));
        } catch (RuntimeException ignored) {
            // best-effort: never fail a run because the restore of a shared singleton hiccuped
        }
    }

    /** Snapshot of the captured original (or null) — appended to reproduction data on a failure. */
    public DialerSettingsResponse capturedOriginal() {
        return original;
    }

    private static DialerSettingsUpdateRequest toRequest(DialerSettingsResponse r) {
        return DialerSettingsUpdateRequest.builder()
                .progressiveEnabled(r.getProgressiveEnabled())
                .dialRatio(r.getDialRatio())
                .targetAbandonRate(r.getTargetAbandonRate())
                .waitingPeriodSec(r.getWaitingPeriodSec())
                .maxDialDurationSec(r.getMaxDialDurationSec())
                .wrapUpSec(r.getWrapUpSec())
                .smallPoolEnabled(r.getSmallPoolEnabled())
                .smallPoolMinAgents(r.getSmallPoolMinAgents())
                .coldStartEnabled(r.getColdStartEnabled())
                .coldStartMinCalls(r.getColdStartMinCalls())
                .coldStartCap(r.getColdStartCap())
                .abandonGuardEnabled(r.getAbandonGuardEnabled())
                .abandonRecoveryMin(r.getAbandonRecoveryMin())
                .whisperStrategy(r.getWhisperStrategy())
                .build();
    }
}
