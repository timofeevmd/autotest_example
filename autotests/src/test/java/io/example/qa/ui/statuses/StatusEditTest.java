package io.example.qa.ui.statuses;

import io.example.qa.BaseStatusesUiTest;
import io.example.qa.api.dto.response.StatusResponse;
import io.example.qa.data.UiText;
import io.example.qa.factory.StatusFactory;
import io.example.qa.factory.model.TestStatus;
import io.example.qa.modalwindow.StatusFormModalWindow;
import io.example.qa.pages.StatusesPage;
import io.qameta.allure.AllureId;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import static com.codeborne.selenide.Condition.disabled;
import static com.codeborne.selenide.Condition.visible;
import static com.codeborne.selenide.Condition.text;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * EXAMPLE-390 AC_3 "Update status". Each test edits its OWN seeded status (form → confirmation) and
 * asserts the result against the API oracle (GET /statuses/{id}).
 */
@Epic("Settings")
@Feature("Statuses page — EXAMPLE-390 Status management")
@Story("AC_3 Update status")
public class StatusEditTest extends BaseStatusesUiTest {

    private TestStatus editStatus;
    private TestStatus unchangedStatus;
    private TestStatus invalidStatus;
    private TestStatus dupTarget;
    private TestStatus dupEdited;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        editStatus = statusFactory.create();
        unchangedStatus = statusFactory.create();
        invalidStatus = statusFactory.create();
        dupTarget = statusFactory.create();
        dupEdited = statusFactory.create();
    }

    @Test(description = "Admin edits a status name and saves — GET /statuses/{id} reflects the new name")
    @Severity(SeverityLevel.BLOCKER)
    @AllureId("26479")
    public void adminEditsStatusName() {
        String newName = StatusFactory.uniqueName();

        StatusesPage statuses = new StatusesPage(driver).openByUrl().search(editStatus.getName());
        statuses.rowByName(editStatus.getName()).shouldBe(visible);
        StatusFormModalWindow form = statuses.clickEditByName(editStatus.getName());
        form.title().shouldBe(visible);   // "Edit Status"
        form.setName(newName).clickSave().confirmSave();

        // Full state after edit: the name changed; id and color are unchanged.
        new StatusesPage(driver).title().shouldBe(visible);
        StatusResponse api = statusFactory.fetch(editStatus.getId());
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(api.getId(), editStatus.getId(), "status id unchanged");
        softly.assertEquals(api.getName(), newName, "status name changed");
        assertThat(api.getColor()).as("status color unchanged").isEqualToIgnoringCase(editStatus.getColor());
        softly.assertAll();
    }

    @Test(description = "Save is disabled until the status name is changed (not dirty)")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26480")
    public void saveDisabledWhenNameUnchanged() {
        StatusesPage statuses = new StatusesPage(driver).openByUrl().search(unchangedStatus.getName());
        statuses.rowByName(unchangedStatus.getName()).shouldBe(visible);
        StatusFormModalWindow form = statuses.clickEditByName(unchangedStatus.getName());

        form.saveButton().shouldBe(disabled);
    }

    @Test(description = "Editing to an invalid name disables Save and shows the validation message")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26481")
    public void editToInvalidNameDisablesSave() {
        StatusesPage statuses = new StatusesPage(driver).openByUrl().search(invalidStatus.getName());
        statuses.rowByName(invalidStatus.getName()).shouldBe(visible);
        StatusFormModalWindow form = statuses.clickEditByName(invalidStatus.getName())
                .setName("ab--cd");   // two consecutive special characters

        form.nameError().shouldBe(visible).shouldHave(text("Split the special characters"));
        form.saveButton().shouldBe(disabled);
    }

    @Test(description = "Editing to an existing status name is rejected inline — error shown, Save disabled")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("26482")
    public void editToDuplicateNameRejected() {
        StatusesPage statuses = new StatusesPage(driver).openByUrl().search(dupEdited.getName());
        statuses.rowByName(dupEdited.getName()).shouldBe(visible);
        StatusFormModalWindow form = statuses.clickEditByName(dupEdited.getName())
                .setName(dupTarget.getName());

        form.nameError().shouldBe(visible).shouldHave(text(UiText.NAME_ALREADY_EXISTS));
        form.saveButton().shouldBe(disabled);
    }
}
