package io.example.qa.modalwindow;

import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.SelenideElement;
import io.example.qa.core.BaseModal;
import io.qameta.allure.Step;
import org.openqa.selenium.support.FindBy;

import static com.codeborne.selenide.Condition.visible;

/**
 * The "Unmap the user?" confirmation dialog (EXAMPLE-200), shown when Unmap User is clicked for a mapped
 * source user. A ConfirmationDialog: scoped by {@code MuiDialog-paper} (only one dialog open); the
 * confirm (Unmap) / cancel buttons are the last / first of the {@code MuiDialogActions} collection —
 * never text- or index-targeted. Title text is extracted only for auxiliary verification.
 */
public class UnmapConfirmModalWindow extends BaseModal<UnmapConfirmModalWindow> {

    private static final String DIALOG =
            "//div[contains(concat(' ',normalize-space(@class),' '),' MuiDialog-paper ')]";

    @FindBy(xpath = DIALOG + "//*[contains(concat(' ',normalize-space(@class),' '),' MuiDialogTitle-root ')]")
    private SelenideElement title;

    @FindBy(xpath = DIALOG + "//div[contains(concat(' ',normalize-space(@class),' '),' MuiDialogActions-root ')]//button")
    private ElementsCollection actionButtons;

    public UnmapConfirmModalWindow(SelenideDriver driver) {
        super(driver);
    }

    public SelenideElement title() {
        return title;
    }

    @Step("Confirm the unmap")
    public void confirmUnmap() {
        actionButtons.last().shouldBe(visible).click();
    }

    @Step("Cancel the unmap")
    public void cancel() {
        actionButtons.first().shouldBe(visible).click();
    }
}
