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
 * EXAMPLE-2046 "[Lead Profile] Admin opens the lead profile". An Admin has unrestricted read access to any
 * lead but does NOT place calls or own leads: the assign/unassign controls are absent (assign is gated
 * by {@code canAssign=false} for Admin; unassign is hidden for the Admin role in the FE).
 */
@Epic("Leads")
@Feature("Leads page")
@Story("[Lead Profile] EXAMPLE-2046 Admin opens the lead profile")
public class AdminLeadProfileTest extends BaseLeadProfileUiTest {

    @Override
    protected Role sessionRole() {
        return Role.ADMIN;
    }

    @Test(description = "Admin opens a lead profile — it renders (no brand restriction)")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("22277")
    public void adminOpensLeadProfile() {
        SeededLead lead = seedUnassignedLead();

        new LeadProfilePage(driver).open(lead.internalId()).leadName().shouldBe(visible);
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(leadApi.getLeadRaw(managerToken, lead.internalId()).statusCode(), 200,
                "lead exists / readable");
        softly.assertAll();
    }

    @Test(description = "Admin profile is read-only — no Assign-to-me / Unassign controls")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("22278")
    public void adminProfileHasNoAssignmentControls() {
        SeededLead lead = seedLeadAssignedTo(agentExternalId, false);

        LeadProfilePage page = new LeadProfilePage(driver).open(lead.internalId());
        page.leadName().shouldBe(visible);
        SoftAssert softly = new SoftAssert();
        softly.assertFalse(page.hasActionButton(LeadProfilePage.ASSIGN_TO_ME), "no 'Assign to me' for Admin");
        softly.assertFalse(page.hasActionButton(LeadProfilePage.UNASSIGN), "no 'Unassign' for Admin");
        softly.assertAll();
    }

    @Test(description = "Admin opens leads from two different brands sequentially")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("22279")
    public void adminOpensLeadsFromMultipleBrandsSequentially() {
        // Admin read access is brand-unrestricted: a lead on the fixture brand and a lead on a second,
        // unrelated brand both open in the same session. The seeded full name is the per-lead oracle.
        SeededLead first = seedUnassignedLead();      // fixture brand
        SeededLead second = seedOtherBrandLead();      // a different brand

        LeadProfilePage page = new LeadProfilePage(driver);
        page.open(first.internalId());
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(page.leadName().shouldBe(visible).text().trim(), first.fullName(),
                "brand-A lead name renders");

        page.open(second.internalId());
        softly.assertEquals(page.leadName().shouldBe(visible).text().trim(), second.fullName(),
                "brand-B lead name renders");
        softly.assertAll();
    }
}
