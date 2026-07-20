package io.example.qa.modalwindow;

import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.SelenideElement;
import io.example.qa.core.BaseModal;
import io.qameta.allure.Step;
import org.openqa.selenium.support.FindBy;

import static com.codeborne.selenide.Condition.visible;

/**
 * The {@code DeleteDialog} app shows before deleting a rule set (EXAMPLE-1562 AC_5): title
 * "Delete rule set", text "Are you sure you want to delete the rule set?", confirm "Delete" / "Cancel".
 * A {@code FreeDialog} carrying a {@code MuiDialogContentText}; the confirm button is {@code type=submit}
 * with the red Delete styling. Locators scope to the dialog paper carrying the content text (the rule
 * list behind it has none). One user action per method.
 */
public class DeleteRuleSetModalWindow extends BaseModal<DeleteRuleSetModalWindow> {

    private static final String CP =
            "//div[contains(@class,'MuiPaper-root')][.//*[contains(@class,'MuiDialogContentText-root')]]";

    @FindBy(xpath = CP + "//*[contains(@class,'MuiDialogTitle-root')]")
    private SelenideElement title;

    @FindBy(xpath = CP + "//*[contains(@class,'MuiDialogContentText-root')]")
    private SelenideElement message;

    @FindBy(xpath = CP + "//button[normalize-space()='Cancel']")
    private SelenideElement cancelButton;

    @FindBy(xpath = CP + "//button[normalize-space()='Delete']")
    private SelenideElement deleteButton;

    public DeleteRuleSetModalWindow(SelenideDriver driver) {
        super(driver);
    }

    // --- exposed elements (assertions live in the test) ---

    public SelenideElement title() {
        return title;
    }

    public SelenideElement message() {
        return message;
    }

    // --- atomic actions ---

    @Step("Confirm rule set deletion")
    public void confirmDelete() {
        deleteButton.shouldBe(visible).click();
    }

    @Step("Cancel the deletion")
    public void clickCancel() {
        cancelButton.shouldBe(visible).click();
    }
}
