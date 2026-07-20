package io.example.qa.ui.leads;

import io.example.qa.BaseUiTest;
import io.example.qa.api.client.LeadProfileApiClient;
import io.qameta.allure.AllureId;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import static com.codeborne.selenide.WebDriverConditions.urlContaining;

/**
 * EXAMPLE-2037 "Open the lead profile" — unauthenticated access. Opening a lead URL with no session is
 * stopped by the {@code AuthenticatedRoute} guard (redirect to /login) before any data loads; the API
 * likewise rejects the unauthenticated read with 401. Uses {@link BaseUiTest} (a per-method driver
 * with NO auto-login) — the feature base would log a user in.
 */
@Epic("Leads")
@Feature("Leads page")
@Story("[Lead Profile] EXAMPLE-2037 Open the lead profile")
public class LeadProfileUnauthTest extends BaseUiTest {

    private static final long ANY_LEAD_ID = 999_999_999L;

    private final LeadProfileApiClient leadApi = new LeadProfileApiClient();

    @Test(description = "Opening a lead profile URL while unauthenticated redirects to the login page")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("22266")
    public void unauthenticatedRedirectsToLogin() {
        driver.open("/leads/" + ANY_LEAD_ID);

        driver.webdriver().shouldHave(urlContaining("/login"));
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(leadApi.getLeadRaw("", ANY_LEAD_ID).statusCode(), 401,
                "GET /leads/{id} without a token");
        softly.assertAll();
    }
}
