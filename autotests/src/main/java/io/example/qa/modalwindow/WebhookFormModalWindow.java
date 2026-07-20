package io.example.qa.modalwindow;

import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.SelenideElement;
import io.example.qa.core.BaseModal;
import io.example.qa.pages.BrandWebhooksPage;
import io.qameta.allure.Step;
import org.openqa.selenium.Keys;
import org.openqa.selenium.support.FindBy;

import static com.codeborne.selenide.Condition.enabled;
import static com.codeborne.selenide.Condition.visible;

/**
 * The "Create a webhook" / "Edit a webhook" form dialog (EXAMPLE-347 / EXAMPLE-348), opened from
 * {@link BrandWebhooksPage#clickAddWebhook()} or {@link BrandWebhooksPage#clickEditByName(String)}.
 * Both render the same {@code WebhookFormDialog} (Webhook name + URL fields, an Event Type select, a
 * Retries slider and an On/Off switch); only the title and primary-button label differ, so one Page
 * Object covers both. Locators are scoped to the form dialog paper (anchored on the title WITHOUT the
 * trailing "?", so they never collide with the "Create a webhook?" confirmation dialog that opens on
 * top of it).
 * <p>
 * One user action per method. Submitting is two steps by design: {@link #clickCreate()} /
 * {@link #clickUpdate()} opens the {@link WebhookConfirmModalWindow}; the test then confirms there.
 */
public class WebhookFormModalWindow extends BaseModal<WebhookFormModalWindow> {

    // Form dialog paper — title is "Create a webhook" / "Edit a webhook" (no "?", unlike the confirm).
    private static final String P =
            "//div[contains(@class,'MuiPaper-root')]"
                    + "[.//*[normalize-space()='Create a webhook' or normalize-space()='Edit a webhook']]";

    // A field's inline error: app's TextFieldInput renders the helper text as a Typography
    // 'caption' span that is a SIBLING of the MUI TextField (NOT a standard MuiFormHelperText <p>).
    private static final String NAME_ERR =
            "//input[@placeholder='Enter webhook name']"
                    + "/ancestor::div[contains(@class,'MuiTextField-root')]"
                    + "/following-sibling::span[contains(@class,'MuiTypography-caption')]";
    private static final String URL_ERR =
            "//input[@placeholder='Enter webhook URL']"
                    + "/ancestor::div[contains(@class,'MuiTextField-root')]"
                    + "/following-sibling::span[contains(@class,'MuiTypography-caption')]";

    @FindBy(xpath = "//*[contains(@class,'MuiDialogTitle-root')]"
            + "[normalize-space()='Create a webhook' or normalize-space()='Edit a webhook']")
    private SelenideElement title;

    @FindBy(xpath = "//input[@placeholder='Enter webhook name']")
    private SelenideElement nameInput;

    @FindBy(xpath = "//input[@placeholder='Enter webhook URL']")
    private SelenideElement urlInput;

    @FindBy(xpath = NAME_ERR)
    private SelenideElement nameError;

    @FindBy(xpath = URL_ERR)
    private SelenideElement urlError;

    // The Event Type MUI select (a combobox); clicking it opens the options menu (rendered in a portal).
    @FindBy(xpath = P + "//div[contains(@class,'MuiSelect-select')]")
    private SelenideElement eventTypeSelect;

    // Event-type options — rendered in a portal MuiMenu list outside the dialog paper. Only the three
    // the BACKEND accepts are modelled (the FE also offers "Client call"/"Client assignee", which the
    // backend rejects with 400 — a known FE↔BE divergence, never submitted by these tests).
    @FindBy(xpath = "//ul[contains(@class,'MuiMenu-list')]//li[normalize-space()='Message']")
    private SelenideElement optionMessage;

    @FindBy(xpath = "//ul[contains(@class,'MuiMenu-list')]//li[normalize-space()='Comment']")
    private SelenideElement optionComment;

    @FindBy(xpath = "//ul[contains(@class,'MuiMenu-list')]//li[normalize-space()='Client status']")
    private SelenideElement optionClientStatus;

    @FindBy(xpath = P + "//button[normalize-space()='Create']")
    private SelenideElement createButton;

    @FindBy(xpath = P + "//button[normalize-space()='Update']")
    private SelenideElement updateButton;

    @FindBy(xpath = P + "//button[normalize-space()='Cancel']")
    private SelenideElement cancelButton;

    public WebhookFormModalWindow(SelenideDriver driver) {
        super(driver);
    }

    // --- exposed elements (assertions live in the test) ---

    public SelenideElement title() {
        return title;
    }

    public SelenideElement nameError() {
        return nameError;
    }

    public SelenideElement urlError() {
        return urlError;
    }

    public SelenideElement createButton() {
        return createButton;
    }

    public SelenideElement updateButton() {
        return updateButton;
    }

    // --- atomic actions: one user action per method ---

    @Step("Enter the Webhook name {value}")
    public WebhookFormModalWindow setName(String value) {
        clearAndType(nameInput, value);
        return this;
    }

    @Step("Clear the Webhook name field")
    public WebhookFormModalWindow clearName() {
        clearField(nameInput);
        return this;
    }

    @Step("Enter the Webhook URL {value}")
    public WebhookFormModalWindow setUrl(String value) {
        clearAndType(urlInput, value);
        return this;
    }

    @Step("Clear the Webhook URL field")
    public WebhookFormModalWindow clearUrl() {
        clearField(urlInput);
        return this;
    }

    /** Open the Event Type select and pick the option whose label is {@code label} (e.g. "Message"). */
    @Step("Select the Event Type {label}")
    public WebhookFormModalWindow selectEventType(String label) {
        eventTypeSelect.shouldBe(visible).click();
        SelenideElement option;
        switch (label) {
            case "Comment":
                option = optionComment;
                break;
            case "Client status":
                option = optionClientStatus;
                break;
            case "Message":
                option = optionMessage;
                break;
            default:
                throw new IllegalArgumentException(
                        "Unsupported event type (backend accepts only Message/Comment/Client status): " + label);
        }
        option.shouldBe(visible).click();
        return this;
    }

    @Step("Click Create on the webhook form")
    public WebhookConfirmModalWindow clickCreate() {
        createButton.shouldBe(enabled).click();
        return new WebhookConfirmModalWindow(driver);
    }

    @Step("Click Update on the webhook form")
    public WebhookConfirmModalWindow clickUpdate() {
        updateButton.shouldBe(enabled).click();
        return new WebhookConfirmModalWindow(driver);
    }

    @Step("Click Cancel on the webhook form")
    public void clickCancel() {
        cancelButton.shouldBe(visible).click();
    }

    /**
     * Dismiss the form by pressing Escape. The app WebhookFormDialog has NO close (X) icon (only
     * Cancel); it is an MUI Dialog that closes on Escape/backdrop, calling the same discard-and-close
     * handler as Cancel. ESCAPE is dispatched to a field inside the dialog so the keydown bubbles to the
     * dialog's handler.
     */
    @Step("Press Escape to close the webhook form")
    public void dismissByEscape() {
        nameInput.shouldBe(visible).sendKeys(Keys.ESCAPE);
    }

    /**
     * Replace a controlled MUI/React input's content: Selenide {@code setValue("")} does not clear the
     * React-managed state, so clear with Backspace-by-length, then type so onChange validation fires.
     */
    private void clearAndType(SelenideElement field, String value) {
        clearField(field);
        field.sendKeys(value);
    }

    /**
     * Clear a controlled input robustly and OS-independently: select the whole line (End, then
     * Shift+Home) and Delete. Backspace-by-length misfires on the EDIT form's pre-filled URL — the
     * read length can race React's value population, leaving the old text interleaved with the new.
     */
    private void clearField(SelenideElement field) {
        field.shouldBe(visible).click();
        field.sendKeys(Keys.END);
        field.sendKeys(Keys.chord(Keys.SHIFT, Keys.HOME));
        field.sendKeys(Keys.DELETE);
    }
}
