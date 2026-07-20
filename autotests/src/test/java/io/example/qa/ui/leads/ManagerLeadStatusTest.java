package io.example.qa.ui.leads;

import io.example.qa.BaseLeadProfileUiTest;
import io.example.qa.data.Role;
import io.example.qa.data.UiText;
import io.example.qa.modalwindow.ChangeStatusDialogModal;
import io.example.qa.pages.LeadProfilePage;
import io.qameta.allure.AllureId;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import static com.codeborne.selenide.Condition.exist;

/**
 * EXAMPLE-2060 "[Lead Profile] Recall + status change modal" — Manager view. A Manager also has the
 * Account-Status pencil ({@code canEditStatus} = Agent or Manager). This verifies the non-mandatory
 * variant is dismissable: the Close button closes the dialog (unlike the mandatory after-call modal,
 * which has no Close — that variant is telephony-gated and covered manually).
 */
@Epic("Leads")
@Feature("Leads page")
@Story("[Lead Profile] EXAMPLE-2060 Recall + status change modal")
public class ManagerLeadStatusTest extends BaseLeadProfileUiTest {

    @Override
    protected Role sessionRole() {
        return Role.MANAGER;
    }

    @Test(description = "Manager opens then closes the Change Status dialog — Close dismisses it")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("27520")
    public void managerCloseDismissesDialog() {
        SeededLead lead = seedUnassignedLead();

        SoftAssert softly = new SoftAssert();
        LeadProfilePage page = new LeadProfilePage(driver).open(lead.internalId());
        softly.assertTrue(page.hasStatusEditPencil(), "Manager sees the status-edit pencil");

        ChangeStatusDialogModal dialog = page.openStatusDialog();
        softly.assertEquals(dialog.titleText(), UiText.CHANGE_STATUS_TITLE, "dialog title");

        dialog.clickClose();
        dialog.titleElement().shouldNot(exist);
        softly.assertAll();
    }
}
