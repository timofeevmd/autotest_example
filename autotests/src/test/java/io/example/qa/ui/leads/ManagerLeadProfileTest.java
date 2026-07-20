package io.example.qa.ui.leads;

import io.example.qa.BaseLeadProfileUiTest;
import io.example.qa.data.Role;
import io.example.qa.data.UiText;
import io.example.qa.modalwindow.LeadAssignmentDialog;
import io.example.qa.pages.AlertBanner;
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
 * EXAMPLE-2045 "[Lead Profile] Manager opens the lead profile". A Manager has brand-scoped access (any
 * lead in a brand he is mapped to) and — unlike an Agent — may unassign leads owned by other users, so
 * the "Unassign" control is present on assigned leads in his brand.
 */
@Epic("Leads")
@Feature("Leads page")
@Story("[Lead Profile] EXAMPLE-2045 Manager opens the lead profile")
public class ManagerLeadProfileTest extends BaseLeadProfileUiTest {

    @Override
    protected Role sessionRole() {
        return Role.MANAGER;
    }

    @Test(description = "Manager opens an own-brand lead — the profile renders")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("22272")
    public void managerOpensOwnBrandLead() {
        SeededLead lead = seedUnassignedLead();

        new LeadProfilePage(driver).open(lead.internalId()).leadName().shouldBe(visible);
        SoftAssert softly = new SoftAssert();
        softly.assertEquals((Object) leadApi.getLeadRaw(managerToken, lead.internalId()).statusCode(),
                (Integer) 200, "GET /leads/{id} as a brand manager");
        softly.assertAll();
    }

    @Test(description = "Manager opens a lead assigned to another agent — controls (Unassign) are visible")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("22274")
    public void managerSeesControlsOnOtherAgentLead() {
        SeededLead lead = seedLeadAssignedTo(agentExternalId, false);

        LeadProfilePage page = new LeadProfilePage(driver).open(lead.internalId());
        page.leadName().shouldBe(visible);
        SoftAssert softly = new SoftAssert();
        softly.assertTrue(page.hasActionButton(LeadProfilePage.UNASSIGN),
                "Manager can unassign an agent's lead");
        softly.assertEquals((Object) leadApi.getLead(managerToken, lead.internalId()).getAgentId(),
                agentExternalId, "API: lead is assigned to the agent");
        softly.assertAll();
    }

    @Test(description = "Manager opens a lead assigned to himself — the Unassign button is visible")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("22275")
    public void managerSeesUnassignOnOwnLead() {
        SeededLead lead = seedLeadAssignedTo(managerExternalId, false);

        LeadProfilePage page = new LeadProfilePage(driver).open(lead.internalId());
        SoftAssert softly = new SoftAssert();
        softly.assertTrue(page.hasActionButton(LeadProfilePage.UNASSIGN),
                "'Unassign' shown for the manager's own lead");
        softly.assertEquals((Object) leadApi.getLead(managerToken, lead.internalId()).getAgentId(),
                managerExternalId, "API: lead is assigned to the manager");
        softly.assertAll();
    }

    @Test(description = "Manager unassigns a lead from an Agent — confirm dialog, banner, cleared via API")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("22338")
    public void managerUnassignsAgentLead() {
        SeededLead lead = seedLeadAssignedTo(agentExternalId, false);

        LeadProfilePage page = new LeadProfilePage(driver).open(lead.internalId());
        LeadAssignmentDialog dialog = page.clickUnassign();
        dialog.title().shouldBe(visible).shouldHave(text(UiText.LEAD_UNASSIGN_DIALOG_TITLE));
        dialog.confirm();

        new AlertBanner(driver).shouldShowSuccess(UiText.LEAD_UNASSIGNED);
        SoftAssert softly = new SoftAssert();
        softly.assertNull(leadApi.getLead(managerToken, lead.internalId()).getAgentId(),
                "agentId cleared after manager unassign");
        softly.assertAll();
    }

    @Test(description = "Manager opening a lead from another brand gets the Access-denied (403) screen")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("22273")
    public void managerDeniedOtherBrandLead() {
        SeededLead other = seedOtherBrandLead();

        LeadProfilePage page = new LeadProfilePage(driver).open(other.internalId());

        SoftAssert softly = new SoftAssert();
        softly.assertTrue(page.errorTitleText().contains(UiText.LEAD_ACCESS_DENIED_BRAND),
                "access-denied screen");
        softly.assertEquals((Object) leadApi.getLeadRaw(managerToken, other.internalId()).statusCode(),
                (Integer) 403, "GET /leads/{id} as an out-of-brand manager");
        softly.assertAll();
    }
}
