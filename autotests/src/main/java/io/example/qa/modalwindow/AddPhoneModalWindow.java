package io.example.qa.modalwindow;

import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.SelenideElement;
import io.example.qa.core.BaseModal;
import io.example.qa.pages.SipTrunkFormPage;
import io.qameta.allure.Step;
import org.openqa.selenium.Keys;
import org.openqa.selenium.support.FindBy;

import static com.codeborne.selenide.Condition.visible;

/**
 * The "Enter a phone number" dialog (opened from the SIP trunk form's Phones table → Add phone). It
 * holds a {@code react-phone-input-2} number field (rendered as {@code input.form-control}), an
 * optional Prefix field, and Cancel / Add buttons. Per the test rules, positive tests add a number
 * WITHOUT a prefix. The number must be a real, libphonenumber-valid E.164 number (the Add button and
 * the backend both validate it). One user action per method.
 */
public class AddPhoneModalWindow extends BaseModal<AddPhoneModalWindow> {

    private static final String P =
            "//div[contains(@class,'MuiPaper-root')][.//*[normalize-space()='Enter a phone number']]";

    @FindBy(xpath = "//*[contains(@class,'MuiDialogTitle-root')][normalize-space()='Enter a phone number']")
    private SelenideElement title;

    @FindBy(xpath = P + "//input[contains(@class,'form-control')]")
    private SelenideElement phoneInput;

    @FindBy(xpath = P + "//button[normalize-space()='Add']")
    private SelenideElement addButton;

    @FindBy(xpath = P + "//button[normalize-space()='Cancel']")
    private SelenideElement cancelButton;

    public AddPhoneModalWindow(SelenideDriver driver) {
        super(driver);
    }

    public SelenideElement title() {
        return title;
    }

    /**
     * Type a full E.164 number into the phone field. The widget pre-fills a country dial code, so the
     * field is cleared (Ctrl/Cmd-independent select-all + delete) before typing the complete number.
     */
    @Step("Enter the phone number {value}")
    public AddPhoneModalWindow setPhone(String value) {
        phoneInput.shouldBe(visible).click();
        phoneInput.sendKeys(Keys.END);
        phoneInput.sendKeys(Keys.chord(Keys.SHIFT, Keys.HOME));
        phoneInput.sendKeys(Keys.DELETE);
        phoneInput.sendKeys(value);
        return this;
    }

    @Step("Click Add on the phone dialog")
    public void clickAdd() {
        addButton.shouldBe(visible).click();
    }

    @Step("Click Cancel on the phone dialog")
    public void clickCancel() {
        cancelButton.shouldBe(visible).click();
    }
}
