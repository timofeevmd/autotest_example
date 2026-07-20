package io.example.qa.ui.leads;

import io.example.qa.BaseLeadProfileUiTest;
import io.example.qa.data.Role;
import io.example.qa.data.UiText;
import io.example.qa.pages.ChatPanelPage;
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
 * EXAMPLE-2055 "[Lead Profile] Messenger states" — chat-access matrix for the MANAGER. A Manager gets the
 * editable default state on a lead assigned to himself, the stub on an unassigned lead, and (because he
 * may view any brand lead) the read-only chat — NOT the stub — on a lead owned by another agent. The
 * editable-vs-read-only distinction is internal to the external {@code crm-dialer-chat} package, so the
 * "no stub / default hint shows" assertion is the app-deterministic boundary that is checked here.
 */
@Epic("Leads")
@Feature("Leads page")
@Story("[Lead Profile] EXAMPLE-2055 Messenger states")
public class ManagerLeadChatTest extends BaseLeadProfileUiTest {

    @Override
    protected Role sessionRole() {
        return Role.MANAGER;
    }

    @Test(description = "Manager on a lead assigned to himself sees the editable default chat state")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("27472")
    public void managerOwnLeadShowsDefaultHint() {
        SeededLead lead = seedLeadAssignedTo(managerExternalId, false);

        ChatPanelPage chat = new LeadProfilePage(driver).open(lead.internalId()).chatPanel();

        SoftAssert softly = new SoftAssert();
        softly.assertEquals(chat.emptyStateTitle(), UiText.CHAT_SELECT_MESSENGER, "chat empty-state");
        softly.assertTrue(chat.hasChatWithSubtitle(), "'Chat with {name}' subtitle");
        softly.assertEquals(leadApi.getLead(managerToken, lead.internalId()).getInternalAgentId(),
                (Long) (long) manager.getUserId(), "API: lead is assigned to the manager");
        softly.assertAll();
    }

    @Test(description = "Manager on an unassigned lead sees the 'Assign Client to yourself' stub")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("27474")
    public void managerUnassignedLeadShowsStub() {
        SeededLead lead = seedUnassignedLead();

        ChatPanelPage chat = new LeadProfilePage(driver).open(lead.internalId()).chatPanel();

        SoftAssert softly = new SoftAssert();
        softly.assertEquals(chat.emptyStateTitle(), UiText.CHAT_STUB,
                "chat empty-state on an unassigned lead");
        softly.assertNull(leadApi.getLead(managerToken, lead.internalId()).getInternalAgentId(),
                "API: lead is unassigned");
        softly.assertAll();
    }

    @Test(description = "Manager on a lead assigned to another agent sees the read-only chat, not the stub")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("27476")
    public void managerOtherAgentLeadShowsNoStub() {
        SeededLead lead = seedLeadAssignedTo(agentExternalId, false);

        ChatPanelPage chat = new LeadProfilePage(driver).open(lead.internalId()).chatPanel();

        SoftAssert softly = new SoftAssert();
        softly.assertEquals(chat.emptyStateTitle(), UiText.CHAT_SELECT_MESSENGER,
                "read-only chat (no stub); the read-only affordance is in the external chat package");
        softly.assertEquals(leadApi.getLead(managerToken, lead.internalId()).getInternalAgentId(),
                (Long) (long) agent.getUserId(), "API: lead is assigned to the agent, not the manager");
        softly.assertAll();
    }
}
