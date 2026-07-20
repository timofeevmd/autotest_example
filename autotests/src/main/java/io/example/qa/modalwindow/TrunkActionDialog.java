package io.example.qa.modalwindow;

import com.codeborne.selenide.ClickOptions;
import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.SelenideElement;
import io.example.qa.core.BaseModal;
import io.qameta.allure.Step;
import org.openqa.selenium.support.FindBy;

import static com.codeborne.selenide.Condition.visible;

/**
 * The shared {@code DeleteDialog} app shows for the SIP-trunk row actions on the list page: the
 * delete confirmation ("Delete the trunk?" → "Delete") and the On/Off toggle confirmation ("Turn the
 * trunk on/off?" → "Turn on" / "Turn off"). Both render the same dialog, never simultaneously, so the
 * locators scope to the open dialog paper (the only one carrying a {@code MuiDialogContentText} on the
 * list page). One user action per method.
 */
public class TrunkActionDialog extends BaseModal<TrunkActionDialog> {

    private static final String P =
            "//div[contains(@class,'MuiPaper-root')][.//*[contains(@class,'MuiDialogContentText-root')]]";

    @FindBy(xpath = P + "//*[contains(@class,'MuiDialogTitle-root')]")
    private SelenideElement title;

    @FindBy(xpath = P + "//button[normalize-space()='Delete']")
    private SelenideElement deleteButton;

    @FindBy(xpath = P + "//button[normalize-space()='Turn off']")
    private SelenideElement turnOffButton;

    @FindBy(xpath = P + "//button[normalize-space()='Turn on']")
    private SelenideElement turnOnButton;

    @FindBy(xpath = P + "//button[normalize-space()='Cancel']")
    private SelenideElement cancelButton;

    // The MUI modal backdrop behind the dialog paper — clicking it ("outside click") closes the dialog.
    @FindBy(xpath = "//div[contains(concat(' ',normalize-space(@class),' '),' MuiBackdrop-root ')]")
    private SelenideElement backdrop;

    public TrunkActionDialog(SelenideDriver driver) {
        super(driver);
    }

    public SelenideElement title() {
        return title;
    }

    @Step("Confirm the trunk deletion")
    public void clickDelete() {
        deleteButton.shouldBe(visible).click();
    }

    @Step("Confirm turning the trunk off")
    public void confirmTurnOff() {
        turnOffButton.shouldBe(visible).click();
    }

    @Step("Confirm turning the trunk on")
    public void confirmTurnOn() {
        turnOnButton.shouldBe(visible).click();
    }

    @Step("Cancel the action dialog")
    public void clickCancel() {
        cancelButton.shouldBe(visible).click();
    }

    /**
     * Dismiss the dialog by clicking outside it (on the MUI backdrop). The backdrop sits BEHIND the
     * dialog paper, so a positional click is intercepted by the paper — dispatch the click on the
     * backdrop element itself (JS) to fire MUI's backdrop-click {@code onClose} without confirming.
     */
    @Step("Click outside the dialog (backdrop) to dismiss it")
    public void dismissByOutsideClick() {
        backdrop.shouldBe(visible).click(ClickOptions.usingJavaScript());
    }
}
