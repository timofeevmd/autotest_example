package io.example.qa.ui.leads;

import io.example.qa.BaseLeadProfileUiTest;
import io.example.qa.data.Role;
import io.example.qa.data.UiText;
import io.example.qa.pages.LeadCallControls;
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
 * EXAMPLE-2078 (manual-call button) + EXAMPLE-2075 (SIP-trunk selector) — the pre-call UI on the lead profile,
 * for an Agent. app renders {@code CustomerCall} only when telephony is on AND the lead is callable
 * ({@code canCall}); a lead routed into the Agent's queue is callable. With no enabled trunk the selector
 * shows "Select" and Start Call stays disabled; a seeded global trunk becomes the default selection and
 * enables Start Call. The live-call flow (Calling→Ringing→In-Call, mute, End Call) needs a real SIP
 * answer and is covered manually.
 */
@Epic("Leads")
@Feature("Leads page")
@Story("[Manual call] EXAMPLE-2078 Make a manual call / EXAMPLE-2075 Find a trunk")
public class AgentLeadCallTest extends BaseLeadProfileUiTest {

    @Override
    protected Role sessionRole() {
        return Role.AGENT;
    }

    @Test(description = "Agent on a callable lead sees the SIP Trunk selector and Start Call button")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("22314")
    public void agentSeesCallControls() {
        SeededLead lead = seedUnassignedLead();
        SoftAssert softly = new SoftAssert();
        softly.assertTrue(leadAsAgent(lead.internalId()).isCanCall(),
                "API canCall — the controls-render claim is backend-grounded");

        LeadCallControls call = new LeadProfilePage(driver).open(lead.internalId()).callControls();
        softly.assertTrue(call.hasStartCallButton(), "Start Call button shown for a callable lead");
        softly.assertTrue(call.hasSipTrunkSelect(), "SIP Trunk selector shown");
        softly.assertAll();
    }

    @Test(description = "With no enabled trunk the selector shows 'Select' and Start Call stays disabled")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("22309")
    public void noTrunksKeepCallDisabled() {
        SeededLead lead = seedUnassignedLead();
        SoftAssert softly = new SoftAssert();
        softly.assertTrue(leadAsAgent(lead.internalId()).isCanCall(),
                "API canCall — the controls-render claim is backend-grounded");

        LeadCallControls call = new LeadProfilePage(driver).open(lead.internalId()).callControls();
        softly.assertTrue(call.hasStartCallButton(), "controls render");
        softly.assertEquals(call.selectedTrunkText(), UiText.TRUNK_SELECT_PLACEHOLDER, "no trunk preselected");
        softly.assertFalse(call.startCallEnabled(), "Start Call disabled without a trunk");
        softly.assertAll();
    }

    @Test(description = "Agent on a PERSONAL lead assigned to himself sees the call controls")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("22316")
    public void agentSeesCallControlsOnOwnPersonalLead() {
        // canCall here is granted via the ASSIGNEE branch of AuthorizeLeadCall (not via in-queue
        // membership as in 22314) — a personal lead owned by the agent is still callable.
        SeededLead lead = seedLeadAssignedTo(agentExternalId, true);
        SoftAssert softly = new SoftAssert();
        softly.assertTrue(leadAsAgent(lead.internalId()).isCanCall(),
                "personal lead assigned to the agent is callable");

        LeadCallControls call = new LeadProfilePage(driver).open(lead.internalId()).callControls();
        softly.assertTrue(call.hasStartCallButton(), "Start Call shown on own personal lead");
        softly.assertTrue(call.hasSipTrunkSelect(), "SIP Trunk selector shown");
        softly.assertAll();
    }

    // NOTE: the "global trunk → auto-selected → Start Call enabled" scenario (TC 27524) is NOT automated:
    // a freshly-seeded global SIP trunk did not appear in GET trunks-for-call (the selector stayed
    // "Select"), so trunk eligibility needs more than creation (likely SIP registration / country
    // matching that is environment-dependent). Left as a manual TC pending that investigation.
}
