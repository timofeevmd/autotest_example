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
 * EXAMPLE-2060 "[Lead Profile] Recall + status change modal" — Admin view. An Admin does not edit lead
 * statuses ({@code canEditStatus} is false for Admin), so the Account-Status pencil is absent and the
 * Change Status dialog cannot be opened.
 */
@Epic("Leads")
@Feature("Leads page")
@Story("[Lead Profile] EXAMPLE-2060 Recall + status change modal")
public class AdminLeadStatusTest extends BaseLeadProfileUiTest {

    @Override
    protected Role sessionRole() {
        return Role.ADMIN;
    }

    @Test(description = "Admin has no Account-Status edit pencil on the lead profile")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("27522")
    public void adminHasNoStatusPencil() {
        SeededLead lead = seedUnassignedLead();

        LeadProfilePage page = new LeadProfilePage(driver).open(lead.internalId());
        page.leadName().shouldBe(visible);
        SoftAssert softly = new SoftAssert();
        softly.assertFalse(page.hasStatusEditPencil(), "Admin has no status-edit pencil");
        softly.assertAll();
    }
}
