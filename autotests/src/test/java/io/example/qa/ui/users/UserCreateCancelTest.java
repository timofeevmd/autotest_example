package io.example.qa.ui.users;

import io.example.qa.BaseUsersUiTest;
import io.example.qa.modalwindow.AddUserModalWindow;
import io.example.qa.pages.UsersPage;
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

/**
 * EXAMPLE-96 US_2 — Cancel branches of the create flow (AC_5.1 form Cancel, AC_7.1 confirmation Cancel).
 * One Chrome session per class (base logs in as the unique session admin).
 */
@Epic("Settings")
@Feature("Users page — EXAMPLE-96 Create a user")
@Story("US_2 Create a user — cancel flows")
public class UserCreateCancelTest extends BaseUsersUiTest {

    private static final String PASSWORD = "Test1234!";
    private String pendingEmail;

    private AddUserModalWindow openCreateForm() {
        new UsersPage(driver).openByUrl().addUserButton().shouldBe(visible).click();
        return new AddUserModalWindow(driver);
    }

    @Test(description = "Cancel on the create-user form closes it (AC_5.1)")
    @AllureId("26386")
    @Severity(SeverityLevel.NORMAL)
    public void createFormCancelClosesForm() {
        AddUserModalWindow form = openCreateForm();
        form.title().shouldBe(visible);

        form.clickCancel();

        form.title().shouldNot(exist);
    }

    @Test(description = "Cancel on the creation confirmation returns to the form; no user is created (AC_7.1)")
    @AllureId("26388")
    @Severity(SeverityLevel.NORMAL)
    public void createConfirmationCancelReturnsToForm() {
        pendingEmail = "qa-ui-cancel-" + System.currentTimeMillis() + "@example.test";

        AddUserModalWindow form = openCreateForm()
                .setFirstName("Cancel")
                .setLastName("Flow")
                .setEmail(pendingEmail)
                .setPassword(PASSWORD)
                .selectRole("Agent")
                .clickCreate()
                .cancelConfirmation();

        form.title().shouldBe(visible);
        SoftAssert softly = new SoftAssert();
        softly.assertNull(sessionFactory.fetchByEmail(pendingEmail), "user must NOT exist after Cancel");
        softly.assertAll();
    }

    /** Safety net for a regression that actually creates the user despite Cancel; green runs only. */
    @Override
    protected void cleanupFeatureData() {
        if (pendingEmail != null) {
            sessionFactory.deleteByEmail(pendingEmail);
        }
    }
}
