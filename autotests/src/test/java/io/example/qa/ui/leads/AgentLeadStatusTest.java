package io.example.qa.ui.leads;

import io.example.qa.BaseLeadProfileUiTest;
import io.example.qa.data.Role;
import io.example.qa.data.UiText;
import io.example.qa.modalwindow.ChangeStatusDialogModal;
import io.example.qa.modalwindow.StatusConfirmDialog;
import io.example.qa.pages.AlertBanner;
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
import static com.codeborne.selenide.Condition.visible;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * EXAMPLE-2060 "[Lead Profile] Recall + status change modal" — the UI-deterministic slice: the Account-Status
 * pencil opens app's {@code ChangeStatusDialog} in its NON-mandatory variant (Agent). Covers the
 * dialog structure, the 500-char comment boundary, and the Save → confirmation → commit round-trip. The
 * mandatory after-call variant (no Close, Esc/backdrop ignored) and the Recall control are telephony-gated
 * ({@code callState===Ended}, not injectable on a live stand) and remain manual (TCs 22293-22301).
 */
@Epic("Leads")
@Feature("Leads page")
@Story("[Lead Profile] EXAMPLE-2060 Recall + status change modal")
public class AgentLeadStatusTest extends BaseLeadProfileUiTest {

    @Override
    protected Role sessionRole() {
        return Role.AGENT;
    }

    @Test(description = "Agent opens the Change Status dialog from the Account-Status pencil")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("27514")
    public void agentOpensChangeStatusDialog() {
        SeededLead lead = seedUnassignedLead();

        LeadProfilePage page = new LeadProfilePage(driver).open(lead.internalId());
        SoftAssert softly = new SoftAssert();
        softly.assertTrue(page.hasStatusEditPencil(), "Agent sees the status-edit pencil");

        ChangeStatusDialogModal dialog = page.openStatusDialog();
        softly.assertEquals(dialog.titleText(), UiText.CHANGE_STATUS_TITLE, "dialog title");
        softly.assertTrue(dialog.hasButton(UiText.STATUS_SAVE), "Save present");
        softly.assertTrue(dialog.hasButton(UiText.STATUS_CLOSE), "Close present (non-mandatory variant)");
        softly.assertAll();
    }

    @Test(description = "Comment over the 500-char limit shows the 'Too long' error")
    @Severity(SeverityLevel.MINOR)
    @AllureId("27516")
    public void commentOverLimitShowsTooLong() {
        SeededLead lead = seedUnassignedLead();

        ChangeStatusDialogModal dialog = new LeadProfilePage(driver).open(lead.internalId()).openStatusDialog();
        dialog.typeComment(500);
        SoftAssert softly = new SoftAssert();
        softly.assertFalse(dialog.commentTooLongShown(), "500 chars is within the limit");

        dialog.appendComment(1); // 501 chars
        softly.assertTrue(dialog.commentTooLongShown(), "501 chars trips the 'Too long' error");
        dialog.saveShouldBeDisabled();
        softly.assertAll();
    }

    @Test(description = "Agent selects a new status and Saves — confirmation dialog then the change is applied")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("27518")
    public void saveStatusChangeAppliesViaConfirmation() {
        SeededLead lead = seedUnassignedLead();

        ChangeStatusDialogModal dialog = new LeadProfilePage(driver).open(lead.internalId()).openStatusDialog();
        assertThat(dialog.loadedStatusCount()).as("brand has at least one selectable status").isGreaterThan(0);

        // Capture which status is being applied so the API read-back can assert the exact value persisted.
        String selectedStatus = dialog.firstStatusLabel();
        dialog.selectFirstStatus().saveShouldBeEnabled();
        StatusConfirmDialog confirm = dialog.clickSave();
        confirm.title().shouldBe(visible);
        confirm.message().shouldBe(visible);
        confirm.confirm();

        // UI: the user is told it succeeded; the dialog closing is an extra anchor on the PATCH completing.
        new AlertBanner(driver).shouldShowSuccess(UiText.STATUS_CHANGE_SUCCESS);
        dialog.titleElement().shouldNot(exist);

        // API oracle: the lead now carries the exact status that was selected (proves it persisted).
        var after = leadAsAgent(lead.internalId());
        assertThat(after.getStatus()).as("lead has a persisted status after the change").isNotNull();
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(after.getStatus().getName(), selectedStatus,
                "persisted status == the one selected in the dialog");
        softly.assertAll();
    }
}
