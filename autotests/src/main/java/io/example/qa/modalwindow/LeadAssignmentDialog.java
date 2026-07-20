package io.example.qa.modalwindow;

import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.SelenideElement;
import io.example.qa.core.BaseModal;
import io.qameta.allure.Step;
import org.openqa.selenium.support.FindBy;

import static com.codeborne.selenide.Condition.visible;

/**
 * The assign/unassign {@code ConfirmationDialog} (app {@code ui/Dialogs/ConfirmationDialog},
 * raised by {@code LeadAssignmentButton}). One dialog is open at a time → scope by
 * {@code //div[@role='dialog']}. Title is {@code "Assign lead"} / {@code "Unassign lead"}; the message
 * is the {@code MuiDialogContentText}; the actions are Cancel (first) + the primary confirm
 * ({@code "Assign"} / {@code "Unassign"}, last). Title/confirm text is EXTRACTED for verification.
 */
public class LeadAssignmentDialog extends BaseModal<LeadAssignmentDialog> {

    private static final String DIALOG = "//div[@role='dialog']";

    @FindBy(xpath = DIALOG + "//*[contains(concat(' ',normalize-space(@class),' '),' MuiDialogTitle-root ')]")
    private SelenideElement title;

    @FindBy(xpath = DIALOG + "//*[contains(concat(' ',normalize-space(@class),' '),' MuiDialogContentText-root ')]")
    private SelenideElement message;

    @FindBy(xpath = DIALOG + "//*[contains(concat(' ',normalize-space(@class),' '),' MuiDialogActions-root ')]//button")
    private ElementsCollection actionButtons;

    public LeadAssignmentDialog(SelenideDriver driver) {
        super(driver);
    }

    public SelenideElement title() {
        return title;
    }

    public SelenideElement message() {
        return message;
    }

    /** The primary (right-most) button — its label is "Assign" or "Unassign". */
    public SelenideElement confirmButton() {
        return actionButtons.last();
    }

    @Step("Confirm in the assignment dialog")
    public void confirm() {
        actionButtons.last().shouldBe(visible).click();
    }

    @Step("Cancel the assignment dialog")
    public void cancel() {
        actionButtons.first().shouldBe(visible).click();
    }
}
