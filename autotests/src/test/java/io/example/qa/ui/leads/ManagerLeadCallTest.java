package io.example.qa.ui.leads;

import io.example.qa.BaseLeadProfileUiTest;
import io.example.qa.data.Role;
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

import static com.codeborne.selenide.Condition.visible;

/**
 * EXAMPLE-2078 (manual-call button) — Manager view. A Manager may call a lead assigned to himself
 * ({@code AuthorizeLeadCall}: caller is the assignee), so the call controls render on that lead.
 */
@Epic("Leads")
@Feature("Leads page")
@Story("[Manual call] EXAMPLE-2078 Make a manual call / EXAMPLE-2075 Find a trunk")
public class ManagerLeadCallTest extends BaseLeadProfileUiTest {

    @Override
    protected Role sessionRole() {
        return Role.MANAGER;
    }

    @Test(description = "Manager on a lead assigned to himself sees the call controls")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("22315")
    public void managerSeesCallControls() {
        SeededLead lead = seedLeadAssignedTo(managerExternalId, false);
        SoftAssert softly = new SoftAssert();
        softly.assertTrue(leadApi.getLead(managerToken, lead.internalId()).isCanCall(),
                "API canCall — the controls-render claim is backend-grounded");

        LeadCallControls call = new LeadProfilePage(driver).open(lead.internalId()).callControls();
        softly.assertTrue(call.hasStartCallButton(), "Start Call shown for the manager's own lead");
        softly.assertTrue(call.hasSipTrunkSelect(), "SIP Trunk selector shown");
        softly.assertAll();
    }

    @Test(description = "Manager on a lead assigned to ANOTHER Agent has no call controls")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("22318")
    public void managerNoCallControlsOnAnotherAgentsLead() {
        // Lead is personal to the Agent (not the Manager) and the Manager is not in its queue →
        // AuthorizeLeadCall yields canCall=false → CustomerCall renders nothing, even though the
        // Manager CAN open the profile (brand-scoped read access).
        SeededLead lead = seedLeadAssignedTo(agentExternalId, false);
        SoftAssert softly = new SoftAssert();
        softly.assertFalse(leadApi.getLead(managerToken, lead.internalId()).isCanCall(),
                "manager cannot call another agent's lead");

        LeadProfilePage page = new LeadProfilePage(driver).open(lead.internalId());
        page.leadName().shouldBe(visible);
        softly.assertFalse(page.callControls().hasStartCallButton(),
                "no Start Call for the manager on another agent's lead");
        softly.assertAll();
    }
}
