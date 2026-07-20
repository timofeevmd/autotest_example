package io.example.qa.modalwindow;

import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.SelenideElement;
import io.example.qa.core.BaseModal;
import io.qameta.allure.Step;
import org.openqa.selenium.support.FindBy;

import static com.codeborne.selenide.Condition.visible;

/**
 * The {@code ConfirmationDialog} app shows before committing a SIP-trunk create/edit
 * (EXAMPLE-930): "Create a new trunk?" → confirm "Create", "Update trunk?" → "Save". It is rendered on
 * top of the (full-page) trunk form, so it is scoped to the confirmation paper — the only open dialog
 * carrying a {@code MuiDialogContentText}. One user action per method.
 */
public class SipTrunkConfirmModalWindow extends BaseModal<SipTrunkConfirmModalWindow> {

    private static final String CP =
            "//div[contains(@class,'MuiPaper-root')][.//*[contains(@class,'MuiDialogContentText-root')]]";

    @FindBy(xpath = CP + "//*[contains(@class,'MuiDialogTitle-root')]")
    private SelenideElement title;

    @FindBy(xpath = CP + "//button[normalize-space()='Create']")
    private SelenideElement createButton;

    @FindBy(xpath = CP + "//button[normalize-space()='Save']")
    private SelenideElement saveButton;

    @FindBy(xpath = CP + "//button[normalize-space()='Cancel']")
    private SelenideElement cancelButton;

    public SipTrunkConfirmModalWindow(SelenideDriver driver) {
        super(driver);
    }

    public SelenideElement title() {
        return title;
    }

    @Step("Confirm trunk creation")
    public void confirmCreate() {
        createButton.shouldBe(visible).click();
    }

    @Step("Confirm trunk changes (Save)")
    public void confirmSave() {
        saveButton.shouldBe(visible).click();
    }

    @Step("Cancel the confirmation")
    public void clickCancel() {
        cancelButton.shouldBe(visible).click();
    }
}
