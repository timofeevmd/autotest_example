package io.example.qa.modalwindow;

import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.SelenideElement;
import io.example.qa.core.BaseModal;
import io.example.qa.pages.BrandWebhooksPage;
import io.qameta.allure.Step;
import org.openqa.selenium.support.FindBy;

import static com.codeborne.selenide.Condition.visible;

/**
 * The "Delete the webhook?" confirmation dialog (EXAMPLE-349), opened from
 * {@link BrandWebhooksPage#clickDeleteByName(String)}. Renders the shared {@code DeleteDialog}: a
 * title, the warning "Are you sure you want to delete the webhook?" and Cancel / Delete buttons.
 * Locators are scoped to the dialog paper. One user action per method.
 */
public class DeleteWebhookModalWindow extends BaseModal<DeleteWebhookModalWindow> {

    private static final String P =
            "//div[contains(@class,'MuiPaper-root')][.//*[normalize-space()='Delete the webhook?']]";

    @FindBy(xpath = "//*[contains(@class,'MuiDialogTitle-root')][normalize-space()='Delete the webhook?']")
    private SelenideElement title;

    @FindBy(xpath = P + "//*[contains(@class,'MuiDialogContentText-root')]")
    private SelenideElement warningText;

    @FindBy(xpath = P + "//button[normalize-space()='Delete']")
    private SelenideElement deleteButton;

    @FindBy(xpath = P + "//button[normalize-space()='Cancel']")
    private SelenideElement cancelButton;

    public DeleteWebhookModalWindow(SelenideDriver driver) {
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

    @Step("Confirm the webhook deletion")
    public void clickDelete() {
        deleteButton.shouldBe(visible).click();
    }

    @Step("Cancel the webhook deletion")
    public void clickCancel() {
        cancelButton.shouldBe(visible).click();
    }
}
