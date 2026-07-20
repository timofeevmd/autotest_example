package io.example.qa.modalwindow;

import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.SelenideElement;
import io.example.qa.core.BaseModal;
import io.example.qa.pages.StatusesPage;
import io.qameta.allure.Step;
import org.openqa.selenium.support.FindBy;

import static com.codeborne.selenide.Condition.visible;

/**
 * The "Delete the status?" confirmation dialog (EXAMPLE-390 AC_4), opened from
 * {@link StatusesPage#clickDeleteByName(String)}. Renders the shared {@code DeleteDialog}: a title,
 * a warning text and Cancel / Delete buttons. Locators are scoped to the dialog paper.
 */
public class DeleteStatusModalWindow extends BaseModal<DeleteStatusModalWindow> {

    private static final String P =
            "//div[contains(@class,'MuiPaper-root')][.//*[normalize-space()='Delete the status?']]";

    @FindBy(xpath = "//*[contains(@class,'MuiDialogTitle-root')][normalize-space()='Delete the status?']")
    private SelenideElement title;

    @FindBy(xpath = P + "//*[contains(@class,'MuiDialogContentText-root')]")
    private SelenideElement warningText;

    @FindBy(xpath = P + "//button[normalize-space()='Delete']")
    private SelenideElement deleteButton;

    @FindBy(xpath = P + "//button[normalize-space()='Cancel']")
    private SelenideElement cancelButton;

    public DeleteStatusModalWindow(SelenideDriver driver) {
        super(driver);
    }

    public SelenideElement title() {
        return title;
    }

    public SelenideElement warningText() {
        return warningText;
    }

    @Step("Confirm the status deletion")
    public void clickDelete() {
        deleteButton.shouldBe(visible).click();
    }

    @Step("Cancel the status deletion")
    public void clickCancel() {
        cancelButton.shouldBe(visible).click();
    }
}
