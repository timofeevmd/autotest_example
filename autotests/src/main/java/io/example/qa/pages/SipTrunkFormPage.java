package io.example.qa.pages;

import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.SelenideElement;
import io.example.qa.core.BasePage;
import io.example.qa.modalwindow.AddPhoneModalWindow;
import io.example.qa.modalwindow.SipTrunkConfirmModalWindow;
import io.qameta.allure.Step;
import org.openqa.selenium.Keys;
import org.openqa.selenium.support.FindBy;

import static com.codeborne.selenide.Condition.enabled;
import static com.codeborne.selenide.Condition.exactText;
import static com.codeborne.selenide.Condition.visible;

/**
 * The full-page "Create a new trunk" / "Edit a SIP trunk" form of VoIP Settings (EXAMPLE-930), reached at
 * {@code /example/{brandId}?tab=sip-trunks&trunkId=new|{id}}. It is a routed PAGE (it replaces the
 * trunks list), not a modal — hence it lives in {@code pages/}. It hosts the SIP Trunk Name field, a
 * Connection/Authentication/Settings field set, On/Off + Global toggles, a Countries autocomplete and
 * a Phones table (Add phone → {@link AddPhoneModalWindow}), and Back / Cancel / Create|Save buttons.
 * <p>
 * Submitting is two steps by design: {@link #clickCreate()} / {@link #clickSave()} opens the
 * {@link SipTrunkConfirmModalWindow}; the test confirms there. Field text inputs share the placeholder
 * "Type", so they are anchored by their label; the inline error is a Typography-'caption' span sibling
 * of the field (app's {@code TextFieldInput}), as in the webhook form.
 */
public class SipTrunkFormPage extends BasePage<SipTrunkFormPage> {

    private static final String NAME_INPUT =
            "//div[contains(@class,'MuiTextField-root')][.//label[contains(normalize-space(),'SIP Trunk Name')]]//input";
    private static final String URI_INPUT =
            "//div[contains(@class,'MuiTextField-root')][.//label[contains(normalize-space(),'IP/URL')]]//input";
    private static final String CHANNEL_LIMIT_INPUT =
            "//div[contains(@class,'MuiTextField-root')][.//label[contains(normalize-space(),'Channel limit')]]//input";
    private static final String NAME_ERR =
            NAME_INPUT + "/ancestor::div[contains(@class,'MuiTextField-root')]"
                    + "/following-sibling::span[contains(@class,'MuiTypography-caption')]";

    @FindBy(xpath = "//h4[normalize-space()='Create a new trunk' or normalize-space()='Edit a SIP trunk']")
    private SelenideElement title;

    @FindBy(xpath = NAME_INPUT)
    private SelenideElement nameInput;

    @FindBy(xpath = NAME_ERR)
    private SelenideElement nameError;

    @FindBy(xpath = URI_INPUT)
    private SelenideElement uriInput;

    @FindBy(xpath = CHANNEL_LIMIT_INPUT)
    private SelenideElement channelLimitInput;

    // Global / On-Off toggles: the switch inside the labelled toggle row.
    @FindBy(xpath = "//div[contains(@class,'MuiBox-root')][./p[normalize-space()='Global']]//span[contains(@class,'MuiSwitch-root')]")
    private SelenideElement globalSwitch;

    // Countries autocomplete + the United Kingdom option (the country used by the country-specific test).
    @FindBy(xpath = "//div[contains(@class,'MuiAutocomplete-root')][.//label[contains(normalize-space(),'Countries')]]//input")
    private SelenideElement countriesInput;

    // All options of the open Countries autocomplete listbox (portal) — a country is picked by its
    // exact label (the option text is exactly the country name, see selectCountry).
    @FindBy(xpath = "//ul[contains(@class,'MuiAutocomplete-listbox')]//li")
    private ElementsCollection countryOptions;

    @FindBy(xpath = "//button[normalize-space()='Add phone']")
    private SelenideElement addPhoneButton;

    @FindBy(xpath = "//button[@type='submit'][normalize-space()='Create']")
    private SelenideElement createButton;

    @FindBy(xpath = "//button[@type='submit'][normalize-space()='Save']")
    private SelenideElement saveButton;

    @FindBy(xpath = "//button[normalize-space()='Cancel']")
    private SelenideElement cancelButton;

    @FindBy(xpath = "//button[normalize-space()='Back']")
    private SelenideElement backButton;

    public SipTrunkFormPage(SelenideDriver driver) {
        super(driver);
    }

    // --- exposed elements (assertions live in the test) ---

    public SelenideElement title() {
        return title;
    }

    public SelenideElement nameError() {
        return nameError;
    }

    public SelenideElement createButton() {
        return createButton;
    }

    public SelenideElement saveButton() {
        return saveButton;
    }

    // --- atomic actions: one user action per method ---

    @Step("Enter the SIP Trunk Name {value}")
    public SipTrunkFormPage setName(String value) {
        clearAndType(nameInput, value);
        return this;
    }

    @Step("Clear the SIP Trunk Name field")
    public SipTrunkFormPage clearName() {
        clearField(nameInput);
        return this;
    }

    @Step("Enter the IP/URL {value}")
    public SipTrunkFormPage setUri(String value) {
        clearAndType(uriInput, value);
        return this;
    }

    @Step("Enter the Channel limit {value}")
    public SipTrunkFormPage setChannelLimit(String value) {
        clearAndType(channelLimitInput, value);
        return this;
    }

    @Step("Turn the Global toggle on")
    public SipTrunkFormPage enableGlobal() {
        globalSwitch.shouldBe(visible).click();
        return this;
    }

    @Step("Select the country United Kingdom")
    public SipTrunkFormPage selectUnitedKingdom() {
        return selectCountries("United Kingdom");
    }

    /**
     * Select one or more countries in the (multi-select) Countries autocomplete. The list keeps open on
     * select (disableCloseOnSelect), so each name is typed to filter, the exact option is clicked, then
     * the popup is closed explicitly with ESCAPE after the last one.
     */
    @Step("Select the countries {names}")
    public SipTrunkFormPage selectCountries(String... names) {
        countriesInput.shouldBe(visible).click();
        for (String name : names) {
            countriesInput.sendKeys(name);
            countryOptions.findBy(exactText(name)).shouldBe(visible).click();
        }
        countriesInput.sendKeys(Keys.ESCAPE);   // disableCloseOnSelect — close the popup explicitly
        return this;
    }

    @Step("Click Add phone")
    public AddPhoneModalWindow clickAddPhone() {
        addPhoneButton.shouldBe(visible).click();
        return new AddPhoneModalWindow(driver);
    }

    @Step("Click Create on the trunk form")
    public SipTrunkConfirmModalWindow clickCreate() {
        createButton.shouldBe(enabled).scrollIntoView("{block: 'center'}").click();
        return new SipTrunkConfirmModalWindow(driver);
    }

    @Step("Click Save on the trunk form")
    public SipTrunkConfirmModalWindow clickSave() {
        saveButton.shouldBe(enabled).scrollIntoView("{block: 'center'}").click();
        return new SipTrunkConfirmModalWindow(driver);
    }

    @Step("Click Cancel on the trunk form")
    public void clickCancel() {
        cancelButton.shouldBe(visible).scrollIntoView("{block: 'center'}").click();
    }

    @Step("Click Back on the trunk form")
    public void clickBack() {
        backButton.shouldBe(visible).scrollIntoView("{block: 'center'}").click();
    }

    private void clearAndType(SelenideElement field, String value) {
        clearField(field);
        field.sendKeys(value);
    }

    /** OS-independent clear (End → Shift+Home → Delete), robust on pre-filled controlled inputs. */
    private void clearField(SelenideElement field) {
        field.shouldBe(visible).click();
        field.sendKeys(Keys.END);
        field.sendKeys(Keys.chord(Keys.SHIFT, Keys.HOME));
        field.sendKeys(Keys.DELETE);
    }
}
