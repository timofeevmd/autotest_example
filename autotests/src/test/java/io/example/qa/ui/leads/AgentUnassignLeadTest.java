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
 * EXAMPLE-2083 "[Lead profile] Unassigning lead from an agent" — the Agent unassigns a lead from himself.
 * The session Agent owns a personal lead (imported pre-assigned to his external id); unassign clears
 * {@code agent_id} (verified via {@code GET /leads/{id}}).
 */
@Epic("Leads")
@Feature("Leads page")
@Story("[Lead profile] EXAMPLE-2083 Unassigning lead from an agent")
public class AgentUnassignLeadTest extends BaseLeadProfileUiTest {

    @Override
    protected Role sessionRole() {
        return Role.AGENT;
    }

    @Test(description = "Unassign button is visible for the Agent who owns the lead")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("22336")
    public void unassignButtonVisibleForOwner() {
        SeededLead lead = seedLeadAssignedTo(agentExternalId, true);

        LeadProfilePage page = new LeadProfilePage(driver).open(lead.internalId());

        SoftAssert softly = new SoftAssert();
        softly.assertTrue(page.hasActionButton(LeadProfilePage.UNASSIGN),
                "'Unassign' shown for the owning agent");
        softly.assertEquals((Object) leadAsAgent(lead.internalId()).getAgentId(), agentExternalId,
                "API: lead is assigned to the owning agent");
        softly.assertAll();
    }

    @Test(description = "Agent unassigns the lead from himself — confirm dialog, banner, cleared via API")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("22339")
    public void unassignHappyPath() {
        SeededLead lead = seedLeadAssignedTo(agentExternalId, true);

        LeadProfilePage page = new LeadProfilePage(driver).open(lead.internalId());
        LeadAssignmentDialog dialog = page.clickUnassign();
        dialog.title().shouldBe(visible).shouldHave(text(UiText.LEAD_UNASSIGN_DIALOG_TITLE));
        dialog.confirm();

        new AlertBanner(driver).shouldShowSuccess(UiText.LEAD_UNASSIGNED);

        SoftAssert softly = new SoftAssert();
        softly.assertNull(leadApi.getLead(agentToken, lead.internalId()).getAgentId(),
                "agentId cleared after unassign");
        softly.assertAll();
    }

    @Test(description = "Unassign is blocked (409) when the lead is already unassigned")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("27444")
    public void unassignAlreadyUnassignedReturns409() {
        SeededLead lead = seedPlainUnassignedLead();

        SoftAssert softly = new SoftAssert();
        softly.assertEquals(leadApi.unassign(agentToken, lead.internalId()).statusCode(), 409,
                "unassign on an already-unassigned lead");
        softly.assertAll();
    }

    @Test(description = "Unassign is blocked (404) when the lead does not exist")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("27445")
    public void unassignNonexistentReturns404() {
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(leadApi.unassign(agentToken, 999_999_999L).statusCode(), 404,
                "unassign on a non-existent lead");
        softly.assertAll();
    }
}
