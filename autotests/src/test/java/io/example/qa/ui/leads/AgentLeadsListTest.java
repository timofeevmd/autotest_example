package io.example.qa.ui.leads;

import io.example.qa.BaseLeadProfileUiTest;
import io.example.qa.data.Role;
import io.example.qa.pages.LeadProfilePage;
import io.example.qa.pages.LeadsListPage;
import io.qameta.allure.AllureId;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import static com.codeborne.selenide.Condition.visible;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * EXAMPLE-2044 — the Leads LIST page ({@code /leads}) as seen by an Agent. The list ({@code GET
 * /customers/leads-view}) is scoped to the caller: an Agent sees only the leads assigned to them
 * (verified live: a fresh agent's list holds exactly the leads this class assigns to it). Rows are
 * matched by the EXTRACTED {@code leadName} cell text, so the assertions are brand/assignment
 * deterministic — each class runs on its own fresh brand + agent.
 */
@Epic("Leads")
@Feature("Leads page")
@Story("[Lead Profile] EXAMPLE-2044 Agent opens the lead profile")
public class AgentLeadsListTest extends BaseLeadProfileUiTest {

    @Override
    protected Role sessionRole() {
        return Role.AGENT;
    }

    @Test(description = "A lead name on the Leads list is a link that opens that lead's profile")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("22083")
    public void leadNameLinkOpensProfile() {
        SeededLead mine = seedLeadAssignedTo(agentExternalId, true);

        LeadsListPage list = new LeadsListPage(driver).open().awaitLoaded();
        SoftAssert softly = new SoftAssert();
        softly.assertTrue(list.showsLead(mine.fullName()), "my lead is listed");

        LeadProfilePage profile = list.openLeadNamed(mine.fullName());
        softly.assertEquals(profile.leadName().shouldBe(visible).text().trim(),
                mine.fullName(), "clicking the name opens that lead's profile");
        softly.assertAll();
    }

    @Test(description = "Leads from another brand are NOT shown in the Agent's Leads list")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("22084")
    public void otherBrandLeadNotInList() {
        SeededLead mine = seedLeadAssignedTo(agentExternalId, true);
        SeededLead other = seedOtherBrandLead();

        LeadsListPage list = new LeadsListPage(driver).open().awaitLoaded();
        SoftAssert softly = new SoftAssert();
        softly.assertTrue(list.showsLead(mine.fullName()), "own lead present (list loaded)");
        assertThat(list.leadNames()).as("other-brand lead absent from the list")
                .doesNotContain(other.fullName());
        softly.assertAll();
    }

    @Test(description = "A lead assigned to another user is NOT shown in the Agent's Leads list")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("22156")
    public void otherUsersLeadNotInAgentList() {
        SeededLead mine = seedLeadAssignedTo(agentExternalId, true);
        SeededLead managers = seedLeadAssignedTo(managerExternalId, false); // same brand, assigned to the manager

        LeadsListPage list = new LeadsListPage(driver).open().awaitLoaded();
        SoftAssert softly = new SoftAssert();
        softly.assertTrue(list.showsLead(mine.fullName()), "own assigned lead present");
        assertThat(list.leadNames()).as("a lead assigned to another user is absent from the Agent's list")
                .doesNotContain(managers.fullName());
        softly.assertAll();
    }
}
