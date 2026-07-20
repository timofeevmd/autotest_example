package io.example.qa.modalwindow;

import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.SelenideElement;
import io.example.qa.core.BaseModal;
import io.qameta.allure.Step;
import org.openqa.selenium.support.FindBy;

import static com.codeborne.selenide.Condition.visible;

/**
 * The {@code ConfirmationDialog} app shows when the user clicks Save ON the Progressive Dialer
 * settings form (EXAMPLE-2054): title "Update the Progressive Dialer settings?", body "Are you sure you
 * want to save changes?", buttons Save / Cancel. Rendered on top of the page (a {@code FreeDialog},
 * {@code role='dialog'}), so it is scoped to the dialog carrying its title. One user action per method.
 */
public class SaveSettingsConfirmModalWindow extends BaseModal<SaveSettingsConfirmModalWindow> {

    private static final String CP =
            "//div[@role='dialog'][.//*[contains(normalize-space(.),'Update the Progressive Dialer settings')]]";

    @FindBy(xpath = CP + "//*[contains(@class,'MuiDialogTitle-root')]")
    private SelenideElement title;

    @FindBy(xpath = CP + "//button[normalize-space()='Save']")
    private SelenideElement saveButton;

    @FindBy(xpath = CP + "//button[normalize-space()='Cancel']")
    private SelenideElement cancelButton;

    public SaveSettingsConfirmModalWindow(SelenideDriver driver) {
        super(driver);
    }

    public SelenideElement title() {
        return title;
    }

    @Step("Confirm saving the settings (Save)")
    public void confirmSave() {
        saveButton.shouldBe(visible).click();
    }

    @Step("Cancel the save confirmation")
    public void clickCancel() {
        cancelButton.shouldBe(visible).click();
    }
}
