package io.example.qa.ui.leads;

import io.example.qa.BaseLeadProfileUiTest;
import io.example.qa.data.Role;
import io.example.qa.data.UiText;
import io.example.qa.pages.AppErrorOverlay;
import io.example.qa.pages.LeadProfilePage;
import io.qameta.allure.AllureId;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

/**
 * EXAMPLE-2053 "[Lead Profile] Error handling" — the UI-deterministic error branch. The BE rejects a
 * non-numeric / non-positive lead id with 400 "invalid lead ID" ({@code parseLeadIDParam}); app's
 * axios interceptor turns a 400 whose request URL equals the current path into the global
 * "404. Page not found!" overlay ({@code Root} → {@code NotFound}). (The other rows are covered
 * elsewhere or not UI-forceable: 404 → {@code AgentLeadProfileTest#nonexistentLeadShowsNotFound};
 * 403 → the cross-brand tests; 401 → {@code LeadProfileUnauthTest}; a real 5xx cannot be triggered
 * deterministically against a live stand, so its TC stays manual.)
 */
@Epic("Leads")
@Feature("Leads page")
@Story("[Lead Profile] EXAMPLE-2053 Error handling")
public class LeadErrorScreenTest extends BaseLeadProfileUiTest {

    /** Non-positive → the BE's {@code leadID <= 0} guard returns 400 "invalid lead ID". */
    private static final long INVALID_LEAD_ID = 0L;

    @Override
    protected Role sessionRole() {
        return Role.AGENT;
    }

    @Test(description = "Opening a lead profile with an invalid id shows the global '404. Page not found' overlay")
    @Severity(SeverityLevel.MINOR)
    @AllureId("27480")
    public void invalidLeadIdShowsNotFoundOverlay() {
        new LeadProfilePage(driver).open(INVALID_LEAD_ID);

        SoftAssert softly = new SoftAssert();
        softly.assertEquals(new AppErrorOverlay(driver).visibleHeadingText(), UiText.PAGE_NOT_FOUND,
                "global 'page not found' overlay heading");
        softly.assertEquals(leadApi.getLeadRaw(agentToken, INVALID_LEAD_ID).statusCode(), 400,
                "GET /leads/0 -> 400 invalid lead ID");
        softly.assertAll();
    }
}
