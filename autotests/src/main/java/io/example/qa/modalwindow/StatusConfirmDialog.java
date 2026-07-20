package io.example.qa.modalwindow;

import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.SelenideElement;
import io.example.qa.core.BaseModal;
import io.qameta.allure.Step;
import org.openqa.selenium.support.FindBy;

import static com.codeborne.selenide.Condition.visible;

/**
 * The status-change {@code ConfirmationDialog} (app {@code ui/Dialogs/ConfirmationDialog}) stacked
 * on top of {@link ChangeStatusDialogModal} after Save. Because the underlying ChangeStatus FreeDialog is
 * ALSO {@code role='dialog'}, this one is scoped as the dialog that HAS a {@code MuiDialogContentText}
 * (the confirmation message). Title = "Change the status" (or "Confirm the status" when unchanged);
 * message = "Are you sure you want to change the status?"; actions = Cancel (first) + Confirm (last).
 */
public class StatusConfirmDialog extends BaseModal<StatusConfirmDialog> {

    private static final String DIALOG =
            "//div[@role='dialog'][.//*[contains(concat(' ',normalize-space(@class),' '),' MuiDialogContentText-root ')]]";

    @FindBy(xpath = DIALOG + "//*[contains(concat(' ',normalize-space(@class),' '),' MuiDialogTitle-root ')]")
    private SelenideElement title;

    @FindBy(xpath = DIALOG + "//*[contains(concat(' ',normalize-space(@class),' '),' MuiDialogContentText-root ')]")
    private SelenideElement message;

    @FindBy(xpath = DIALOG + "//*[contains(concat(' ',normalize-space(@class),' '),' MuiDialogActions-root ')]//button")
    private ElementsCollection actionButtons;

    public StatusConfirmDialog(SelenideDriver driver) {
        super(driver);
    }

    public SelenideElement title() {
        return title;
    }

    public SelenideElement message() {
        return message;
    }

    @Step("Confirm the status change")
    public void confirm() {
        actionButtons.last().shouldBe(visible).click();
    }

    @Step("Cancel the status-change confirmation")
    public void cancel() {
        actionButtons.first().shouldBe(visible).click();
    }
}
