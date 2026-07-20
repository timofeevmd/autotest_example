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
 * EXAMPLE-2055 "[Lead Profile] Messenger states" — chat-access matrix for the ADMIN. An Admin always gets a
 * read-only chat (never the assign stub, since Admins do not own leads): app shows the default
 * messenger hint. The read-only affordance itself lives in the external {@code crm-dialer-chat} package.
 */
@Epic("Leads")
@Feature("Leads page")
@Story("[Lead Profile] EXAMPLE-2055 Messenger states")
public class AdminLeadChatTest extends BaseLeadProfileUiTest {

    @Override
    protected Role sessionRole() {
        return Role.ADMIN;
    }

    @Test(description = "Admin on any lead sees the read-only chat (default hint), never the assign stub")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("27478")
    public void adminAnyLeadShowsNoStub() {
        SeededLead lead = seedLeadAssignedTo(agentExternalId, false);

        ChatPanelPage chat = new LeadProfilePage(driver).open(lead.internalId()).chatPanel();

        SoftAssert softly = new SoftAssert();
        softly.assertEquals(chat.emptyStateTitle(), UiText.CHAT_SELECT_MESSENGER,
                "Admin chat is read-only, never the assign stub");
        softly.assertEquals(leadApi.getLeadRaw(managerToken, lead.internalId()).statusCode(), 200,
                "lead exists / readable");
        softly.assertAll();
    }
}
