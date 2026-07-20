package io.example.qa.modalwindow;

import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.SelenideElement;
import io.example.qa.core.BaseModal;
import io.qameta.allure.Step;
import org.openqa.selenium.support.FindBy;

import static com.codeborne.selenide.Condition.visible;

/**
 * The unsaved-changes guard app shows when the user navigates away from the Progressive Dialer
 * settings form with a dirty form (EXAMPLE-2054, Scenario 7): title "Save changes before leaving?", body
 * "Your Progressive Dialer settings have unsaved changes...", buttons Cancel / Don't save / Save.
 * A {@code FreeDialog} ({@code role='dialog'}) scoped to the dialog carrying its title.
 * <p>
 * The "Don't save" button is matched by the lowercase substring "save" (XPath {@code contains} is
 * case-sensitive, so it matches only "Don't save" and not the capitalised "Save"/"Cancel"), avoiding
 * the apostrophe in an XPath string literal.
 */
public class UnsavedChangesModalWindow extends BaseModal<UnsavedChangesModalWindow> {

    private static final String CP =
            "//div[@role='dialog'][.//*[contains(normalize-space(.),'Save changes before leaving')]]";

    @FindBy(xpath = CP + "//*[contains(@class,'MuiDialogTitle-root')]")
    private SelenideElement title;

    @FindBy(xpath = CP + "//button[normalize-space()='Save']")
    private SelenideElement saveButton;

    @FindBy(xpath = CP + "//button[contains(normalize-space(),'save')]")
    private SelenideElement dontSaveButton;

    @FindBy(xpath = CP + "//button[normalize-space()='Cancel']")
    private SelenideElement cancelButton;

    public UnsavedChangesModalWindow(SelenideDriver driver) {
        super(driver);
    }

    public SelenideElement title() {
        return title;
    }

    @Step("Confirm save & leave (Save)")
    public void clickSave() {
        saveButton.shouldBe(visible).click();
    }

    @Step("Discard changes & leave (Don't save)")
    public void clickDontSave() {
        dontSaveButton.shouldBe(visible).click();
    }

    @Step("Stay on the page (Cancel)")
    public void clickCancel() {
        cancelButton.shouldBe(visible).click();
    }
}
