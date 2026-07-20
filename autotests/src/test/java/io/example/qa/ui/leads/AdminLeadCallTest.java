package io.example.qa.ui.leads;

import io.example.qa.BaseLeadProfileUiTest;
import io.example.qa.data.Role;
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
 * EXAMPLE-2078 (manual-call button) — Admin view. An Admin cannot place calls ({@code AuthorizeLeadCall}
 * forbids Admin → {@code canCall=false}), so {@code CustomerCall} renders nothing: no Start Call button.
 */
@Epic("Leads")
@Feature("Leads page")
@Story("[Manual call] EXAMPLE-2078 Make a manual call / EXAMPLE-2075 Find a trunk")
public class AdminLeadCallTest extends BaseLeadProfileUiTest {

    @Override
    protected Role sessionRole() {
        return Role.ADMIN;
    }

    @Test(description = "Admin viewing a lead has no call controls")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("22319")
    public void adminHasNoCallControls() {
        SeededLead lead = seedUnassignedLead();

        LeadProfilePage page = new LeadProfilePage(driver).open(lead.internalId());
        page.leadName().shouldBe(visible);
        SoftAssert softly = new SoftAssert();
        softly.assertFalse(page.callControls().hasStartCallButton(),
                "Admin cannot call → no Start Call button");
        softly.assertAll();
    }
}
