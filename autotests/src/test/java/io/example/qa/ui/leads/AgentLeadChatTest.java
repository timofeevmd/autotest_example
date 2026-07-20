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
 * EXAMPLE-2055 "[Lead Profile] Messenger states" — chat-access matrix for the AGENT. app renders the
 * chat panel as a single empty state chosen by assignment: the default messenger hint on a lead assigned
 * to the viewer, otherwise the "Assign Client to yourself" stub. (The live chat and its read-only mode
 * live in the external {@code crm-dialer-chat} package and are covered manually.)
 */
@Epic("Leads")
@Feature("Leads page")
@Story("[Lead Profile] EXAMPLE-2055 Messenger states")
public class AgentLeadChatTest extends BaseLeadProfileUiTest {

    @Override
    protected Role sessionRole() {
        return Role.AGENT;
    }

    @Test(description = "Agent on his own lead sees the default chat hint (chat available, no stub)")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("22292")
    public void agentOwnLeadShowsDefaultHint() {
        SeededLead lead = seedLeadAssignedTo(agentExternalId, true);

        ChatPanelPage chat = new LeadProfilePage(driver).open(lead.internalId()).chatPanel();

        SoftAssert softly = new SoftAssert();
        softly.assertEquals(chat.emptyStateTitle(), UiText.CHAT_SELECT_MESSENGER, "chat empty-state");
        softly.assertTrue(chat.hasChatWithSubtitle(), "'Chat with {name}' subtitle");
        softly.assertEquals(leadAsAgent(lead.internalId()).getInternalAgentId(), (Long) (long) agent.getUserId(),
                "API: lead is assigned to the session agent");
        softly.assertAll();
    }

    @Test(description = "Agent on an unassigned lead sees the 'Assign Client to yourself' stub")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("27470")
    public void agentUnassignedLeadShowsStub() {
        SeededLead lead = seedUnassignedLead();

        ChatPanelPage chat = new LeadProfilePage(driver).open(lead.internalId()).chatPanel();

        SoftAssert softly = new SoftAssert();
        softly.assertEquals(chat.emptyStateTitle(), UiText.CHAT_STUB,
                "chat empty-state on a lead not assigned to the agent");
        softly.assertNull(leadAsAgent(lead.internalId()).getInternalAgentId(), "API: lead is unassigned");
        softly.assertAll();
    }
}
