package io.example.qa.modalwindow;

import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.SelenideElement;
import io.example.qa.core.BaseModal;
import io.qameta.allure.Step;
import org.openqa.selenium.support.FindBy;

import static com.codeborne.selenide.Condition.visible;

/**
 * The "Remap the user?" confirmation dialog (EXAMPLE-199), shown when Map User is clicked for an
 * already-mapped source user. A ConfirmationDialog: scoped by {@code MuiDialog-paper} (only one dialog
 * open); the confirm (Remap) / cancel buttons are the last / first of the {@code MuiDialogActions}
 * collection — never text- or index-targeted. Title text is extracted only for auxiliary verification.
 */
public class RemapConfirmModalWindow extends BaseModal<RemapConfirmModalWindow> {

    private static final String DIALOG =
            "//div[contains(concat(' ',normalize-space(@class),' '),' MuiDialog-paper ')]";

    @FindBy(xpath = DIALOG + "//*[contains(concat(' ',normalize-space(@class),' '),' MuiDialogTitle-root ')]")
    private SelenideElement title;

    @FindBy(xpath = DIALOG + "//div[contains(concat(' ',normalize-space(@class),' '),' MuiDialogActions-root ')]//button")
    private ElementsCollection actionButtons;

    public RemapConfirmModalWindow(SelenideDriver driver) {
        super(driver);
    }

    public SelenideElement title() {
        return title;
    }

    @Step("Confirm the remap")
    public MapUserModalWindow confirmRemap() {
        actionButtons.last().shouldBe(visible).click();
        return new MapUserModalWindow(driver);
    }

    @Step("Cancel the remap")
    public void cancel() {
        actionButtons.first().shouldBe(visible).click();
    }
}
