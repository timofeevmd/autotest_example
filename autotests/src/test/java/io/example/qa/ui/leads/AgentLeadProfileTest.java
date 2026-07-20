package io.example.qa.ui.leads;

import io.example.qa.BaseLeadProfileUiTest;
import io.example.qa.data.Role;
import io.example.qa.data.UiText;
import io.example.qa.pages.LeadProfilePage;
import io.qameta.allure.AllureId;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Condition.visible;

/**
 * EXAMPLE-2044 "[Lead Profile] Agent opens the lead profile" — an Agent opens a lead in his own brand;
 * plus the EXAMPLE-2037 not-found path. Access is brand-scoped server-side (the Agent may view any lead in
 * a brand he is mapped to), so the profile renders for an own-brand lead and a bogus id yields the 404
 * screen. The {@code h4} lead-name header marks a rendered profile; the {@code h3} screen title marks
 * an error state (verified against {@code GET /leads/{id}}).
 */
@Epic("Leads")
@Feature("Leads page")
@Story("[Lead Profile] EXAMPLE-2044 Agent opens the lead profile")
public class AgentLeadProfileTest extends BaseLeadProfileUiTest {

    private static final long NONEXISTENT_LEAD_ID = 999_999_999L;

    @Override
    protected Role sessionRole() {
        return Role.AGENT;
    }

    @Test(description = "Agent opens an own-brand lead assigned to himself — the profile renders")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("21957")
    public void agentOpensOwnAssignedLead() {
        SeededLead lead = seedLeadAssignedTo(agentExternalId, true);

        new LeadProfilePage(driver).open(lead.internalId()).leadName().shouldBe(visible);
        SoftAssert softly = new SoftAssert();
        softly.assertEquals((Object) leadApi.getLeadRaw(agentToken, lead.internalId()).statusCode(),
                (Integer) 200, "GET /leads/{id} as the owning agent");
        softly.assertAll();
    }

    @Test(description = "Opening a non-existent lead by URL shows the 'lead doesn't exist' (404) screen")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("22265")
    public void nonexistentLeadShowsNotFound() {
        LeadProfilePage page = new LeadProfilePage(driver).open(NONEXISTENT_LEAD_ID);

        SoftAssert softly = new SoftAssert();
        softly.assertTrue(page.errorTitleText().contains(UiText.LEAD_NOT_FOUND), "not-found screen title");
        softly.assertEquals((Object) leadApi.getLeadRaw(agentToken, NONEXISTENT_LEAD_ID).statusCode(),
                (Integer) 404, "GET /leads/{bogus}");
        softly.assertAll();
    }

    @Test(description = "Agent opening a lead from another brand by URL gets the Access-denied (403) screen")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("22154")
    public void agentDeniedOtherBrandLead() {
        SeededLead other = seedOtherBrandLead();

        LeadProfilePage page = new LeadProfilePage(driver).open(other.internalId());

        SoftAssert softly = new SoftAssert();
        softly.assertTrue(page.errorTitleText().contains(UiText.LEAD_ACCESS_DENIED_BRAND),
                "access-denied screen");
        softly.assertEquals((Object) leadApi.getLeadRaw(agentToken, other.internalId()).statusCode(),
                (Integer) 403, "GET /leads/{id} as an out-of-brand agent");
        softly.assertAll();
    }

    @Test(description = "Lead profile displays the lead's details (name + brand) matching the API")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("22192")
    public void leadProfileFieldsRender() {
        SeededLead lead = seedLeadAssignedTo(agentExternalId, true);

        new LeadProfilePage(driver).open(lead.internalId()).leadName()
                .shouldBe(visible).shouldHave(text(lead.fullName()));

        var info = leadAsAgent(lead.internalId());
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(info.getFirstName() + " " + info.getLastName(), lead.fullName(),
                "API name matches the rendered header");
        softly.assertEquals(info.getBrandName(), brand.getName(), "brand name");
        softly.assertAll();
    }
}
