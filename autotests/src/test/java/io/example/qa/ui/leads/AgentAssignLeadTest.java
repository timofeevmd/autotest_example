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
 * EXAMPLE-2047 "[Lead profile] Assign lead to an agent" — the Agent self-assign flow. Each test logs in as
 * the brand-mapped Agent (session role) and seeds the lead state it needs via the proven recipe (an
 * unassigned lead routed into the agent's queue → {@code canAssign=true}). UI ↔ API oracle: the
 * success banner proves the user was told, {@code GET /leads/{id}} proves the assignment persisted.
 */
@Epic("Leads")
@Feature("Leads page")
@Story("[Lead profile] EXAMPLE-2047 Assign lead to an agent")
public class AgentAssignLeadTest extends BaseLeadProfileUiTest {

    @Override
    protected Role sessionRole() {
        return Role.AGENT;
    }

    @Test(description = "Assign-to-me button is visible when the lead is unassigned and in the agent's queue")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("22280")
    public void assignButtonVisibleWhenUnassigned() {
        SeededLead lead = seedUnassignedLead();

        LeadProfilePage page = new LeadProfilePage(driver).open(lead.internalId());

        SoftAssert softly = new SoftAssert();
        softly.assertTrue(page.hasActionButton(LeadProfilePage.ASSIGN_TO_ME),
                "'Assign to me' shown for an unassigned lead in the agent's queue");
        softly.assertTrue(leadAsAgent(lead.internalId()).isCanAssign(), "API canAssign");
        softly.assertAll();
    }

    @Test(description = "Assign lead to me — happy path: confirm dialog, success banner, persisted via API")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("22283")
    public void assignHappyPath() {
        SeededLead lead = seedUnassignedLead();

        LeadProfilePage page = new LeadProfilePage(driver).open(lead.internalId());
        LeadAssignmentDialog dialog = page.clickAssignToMe();
        dialog.title().shouldBe(visible).shouldHave(text(UiText.LEAD_ASSIGN_DIALOG_TITLE));
        dialog.confirm();

        new AlertBanner(driver).shouldShowSuccess(UiText.LEAD_ASSIGNED);

        // API oracle: the lead is now owned by the session agent and can no longer be assigned.
        var after = leadAsAgent(lead.internalId());
        SoftAssert softly = new SoftAssert();
        softly.assertEquals((Object) after.getAgentId(), agentExternalId, "agentId == session agent's external id");
        softly.assertFalse(after.isCanAssign(), "canAssign false once assigned");
        softly.assertTrue(page.hasActionButton(LeadProfilePage.UNASSIGN), "button flips to 'Unassign'");
        softly.assertAll();
    }

    @Test(description = "Assign-to-me button is hidden when the lead is already assigned to another user")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("22282")
    public void assignButtonAbsentWhenAssignedToOther() {
        // A lead assigned to the manager (another user); the agent may still VIEW it (brand-scoped access).
        SeededLead lead = seedLeadAssignedTo(managerExternalId, false);

        LeadProfilePage page = new LeadProfilePage(driver).open(lead.internalId());

        SoftAssert softly = new SoftAssert();
        softly.assertFalse(page.hasActionButton(LeadProfilePage.ASSIGN_TO_ME),
                "'Assign to me' hidden when the lead is assigned to another user");
        softly.assertFalse(leadAsAgent(lead.internalId()).isCanAssign(), "API canAssign false");
        softly.assertAll();
    }

    @Test(description = "Assign is blocked (409) when the lead is already assigned to another user")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("22284")
    public void assignAlreadyAssignedReturns409() {
        SeededLead lead = seedLeadAssignedTo(managerExternalId, false);

        SoftAssert softly = new SoftAssert();
        softly.assertEquals(leadApi.assignToMe(agentToken, lead.internalId()).statusCode(), 409,
                "assign-to-me on a lead already owned by another user");
        softly.assertAll();
    }

    @Test(description = "Assign is blocked (404) when the lead does not exist")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("22287")
    public void assignNonexistentReturns404() {
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(leadApi.assignToMe(agentToken, 999_999_999L).statusCode(), 404,
                "assign-to-me on a non-existent lead");
        softly.assertAll();
    }

    @Test(description = "Assign is blocked (403) when the lead is not in any of the agent's lead queues")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("27443")
    public void assignLeadNotInAgentQueueReturns403() {
        // Plain unassigned lead in the brand, routed into NO queue (rank 0) — agent is in-brand but
        // not in any queue containing it → LeadInUserLeadQueue is false → ErrLeadLQMismatch.
        SeededLead lead = seedPlainUnassignedLead();

        SoftAssert softly = new SoftAssert();
        softly.assertEquals(leadApi.assignToMe(agentToken, lead.internalId()).statusCode(), 403,
                "assign-to-me on a lead not in the agent's lead queue");
        softly.assertFalse(leadAsAgent(lead.internalId()).isCanAssign(), "canAssign false");
        softly.assertAll();
    }

    @Test(description = "Cancel on the assign confirmation keeps the lead unassigned")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("27442")
    public void assignCancelKeepsUnassigned() {
        SeededLead lead = seedUnassignedLead();

        LeadProfilePage page = new LeadProfilePage(driver).open(lead.internalId());
        LeadAssignmentDialog dialog = page.clickAssignToMe();
        dialog.title().shouldBe(visible).shouldHave(text(UiText.LEAD_ASSIGN_DIALOG_TITLE));
        dialog.cancel();

        SoftAssert softly = new SoftAssert();
        softly.assertNull(leadAsAgent(lead.internalId()).getAgentId(), "agentId still null after cancel");
        softly.assertTrue(page.hasActionButton(LeadProfilePage.ASSIGN_TO_ME),
                "'Assign to me' still shown after cancel");
        softly.assertAll();
    }
}
