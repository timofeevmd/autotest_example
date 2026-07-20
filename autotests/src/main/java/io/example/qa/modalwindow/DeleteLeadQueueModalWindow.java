package io.example.qa.modalwindow;

import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.SelenideElement;
import io.example.qa.core.BaseModal;
import io.qameta.allure.Step;
import org.openqa.selenium.support.FindBy;

import static com.codeborne.selenide.Condition.visible;

/**
 * The "Delete lead queue" confirmation dialog (EXAMPLE-1088, AC_4), opened from
 * {@link io.example.qa.pages.LeadQueuesPage#clickDeleteByName(String)}. Shows the title
 * "Delete lead queue", the body "Are you sure you want to delete a lead queue?" and Delete / Cancel
 * buttons. Locators are scoped to the dialog's paper by its title. One user action per method.
 */
public class DeleteLeadQueueModalWindow extends BaseModal<DeleteLeadQueueModalWindow> {

    private static final String MODAL_P =
            "//div[contains(@class,'MuiPaper-root')]"
                    + "[.//*[contains(@class,'MuiDialogTitle-root')][normalize-space()='Delete lead queue']]";

    @FindBy(xpath = "//*[contains(@class,'MuiDialogTitle-root')][normalize-space()='Delete lead queue']")
    private SelenideElement title;

    @FindBy(xpath = MODAL_P + "//*[contains(normalize-space(),'Are you sure you want to delete a lead queue')]")
    private SelenideElement body;

    @FindBy(xpath = MODAL_P + "//button[normalize-space()='Delete']")
    private SelenideElement deleteButton;

    @FindBy(xpath = MODAL_P + "//button[normalize-space()='Cancel']")
    private SelenideElement cancelButton;

    public DeleteLeadQueueModalWindow(SelenideDriver driver) {
        super(driver);
    }

    public SelenideElement title() {
        return title;
    }

    public SelenideElement body() {
        return body;
    }

    @Step("Confirm the lead queue deletion")
    public void confirmDelete() {
        deleteButton.shouldBe(visible).click();
    }

    @Step("Cancel the lead queue deletion")
    public void clickCancel() {
        cancelButton.shouldBe(visible).click();
    }
}
