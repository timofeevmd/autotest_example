package io.example.qa.modalwindow;

import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.SelenideElement;
import io.example.qa.core.BaseModal;
import io.example.qa.pages.BrandsPage;
import io.qameta.allure.Step;
import org.openqa.selenium.support.FindBy;

import static com.codeborne.selenide.Condition.visible;

/**
 * The "Delete the brand?" confirmation dialog (EXAMPLE-219), opened from
 * {@link BrandsPage#clickDeleteByName(String)}. Renders the shared {@code DeleteDialog}: a title,
 * a warning text ("Are you sure you want to delete the brand {name}?") and Cancel / Delete buttons.
 * Locators are scoped to the dialog paper. One user action per method.
 */
public class DeleteBrandModalWindow extends BaseModal<DeleteBrandModalWindow> {

    private static final String P =
            "//div[contains(@class,'MuiPaper-root')][.//*[normalize-space()='Delete the brand?']]";

    @FindBy(xpath = "//*[contains(@class,'MuiDialogTitle-root')][normalize-space()='Delete the brand?']")
    private SelenideElement title;

    @FindBy(xpath = P + "//*[contains(@class,'MuiDialogContentText-root')]")
    private SelenideElement warningText;

    @FindBy(xpath = P + "//button[normalize-space()='Delete']")
    private SelenideElement deleteButton;

    @FindBy(xpath = P + "//button[normalize-space()='Cancel']")
    private SelenideElement cancelButton;

    public DeleteBrandModalWindow(SelenideDriver driver) {
        super(driver);
    }

    // --- exposed elements (assertions live in the test) ---

    public SelenideElement title() {
        return title;
    }

    public SelenideElement warningText() {
        return warningText;
    }

    // --- atomic actions ---

    @Step("Confirm the brand deletion")
    public void clickDelete() {
        deleteButton.shouldBe(visible).click();
    }

    @Step("Cancel the brand deletion")
    public void clickCancel() {
        cancelButton.shouldBe(visible).click();
    }
}
