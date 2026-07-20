package io.example.qa.modalwindow;

import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.SelenideElement;
import io.example.qa.core.BaseModal;
import io.qameta.allure.Step;
import org.openqa.selenium.support.FindBy;

import java.util.NoSuchElementException;

import static com.codeborne.selenide.CollectionCondition.sizeGreaterThan;
import static com.codeborne.selenide.Condition.visible;

/**
 * The "Select a Dialer user for mapping" dialog (EXAMPLE-199 / EXAMPLE-242). Only one dialog is open at a time,
 * so it is scoped by the {@code MuiDialog-paper} class — NEVER by title text. Locators are
 * attribute/structure-only; a specific Dialer-user card is resolved in CODE by EXTRACTING its text and
 * comparing (the value never enters a selector). The primary (Map) and secondary (Cancel) buttons are
 * the last/first of the {@code MuiDialogActions} button collection, not text- or index-targeted.
 */
public class MapUserModalWindow extends BaseModal<MapUserModalWindow> {

    private static final String DIALOG =
            "//div[contains(concat(' ',normalize-space(@class),' '),' MuiDialog-paper ')]";

    @FindBy(xpath = DIALOG + "//*[contains(concat(' ',normalize-space(@class),' '),' MuiDialogTitle-root ')]")
    private SelenideElement title;

    @FindBy(xpath = DIALOG + "//input[@placeholder='Type a User Name']")
    private SelenideElement searchInput;

    @FindBy(xpath = DIALOG + "//div[contains(concat(' ',normalize-space(@class),' '),' MuiCard-root ')]")
    private ElementsCollection userCards;

    // The dialog content holds the selected user's details (User ID / Email / Role) — extracted for verification.
    @FindBy(xpath = DIALOG + "//div[contains(concat(' ',normalize-space(@class),' '),' MuiDialogContent-root ')]")
    private SelenideElement content;

    // No-available / no-match block: anchored on the image @alt attribute; message extracted to verify which.
    @FindBy(xpath = DIALOG + "//img[@alt='Server error']"
            + "/following-sibling::*[contains(concat(' ',normalize-space(@class),' '),' MuiTypography-root ')]")
    private SelenideElement noResultsMessage;

    @FindBy(xpath = DIALOG + "//div[contains(concat(' ',normalize-space(@class),' '),' MuiDialogActions-root ')]//button")
    private ElementsCollection actionButtons;

    public MapUserModalWindow(SelenideDriver driver) {
        super(driver);
    }

    // --- exposed elements (assertions live in the test) ---

    public SelenideElement title() {
        return title;
    }

    public ElementsCollection userCards() {
        return userCards;
    }

    public SelenideElement noResultsMessage() {
        return noResultsMessage;
    }

    /** Primary action — the last DialogActions button ("Map" / "Mapping..."). */
    public SelenideElement mapButton() {
        return actionButtons.last();
    }

    /** Secondary action — the first DialogActions button ("Cancel"). */
    public SelenideElement cancelButton() {
        return actionButtons.first();
    }

    /** Dialog content; its extracted text holds the selected user's id / email / role (UI oracle). */
    public SelenideElement detailsPanel() {
        return content;
    }

    // --- atomic actions ---

    @Step("Type {value} into the Map-User search field")
    public MapUserModalWindow search(String value) {
        searchInput.shouldBe(visible).setValue(value);
        return this;
    }

    /** Select a Dialer user card — located structurally, matched by EXTRACTED text in code. */
    @Step("Select the Dialer user {name}")
    public MapUserModalWindow selectUser(String name) {
        cardByName(name).click();
        return this;
    }

    @Step("Click the Dialer user {name} again to deselect it")
    public MapUserModalWindow deselectUser(String name) {
        cardByName(name).click();
        return this;
    }

    /** The Dialer-user card matching {@code name} — located structurally, matched by EXTRACTED text. */
    public SelenideElement cardByName(String name) {
        userCards.shouldHave(sizeGreaterThan(0));
        for (SelenideElement card : userCards) {
            if (card.text().trim().equals(name.trim())) {
                return card.shouldBe(visible);
            }
        }
        throw new NoSuchElementException("Dialer-user card with name=" + name);
    }

    @Step("Click Map")
    public void clickMap() {
        mapButton().shouldBe(visible).click();
    }

    @Step("Click Cancel on the Map User form")
    public void clickCancel() {
        cancelButton().shouldBe(visible).click();
    }
}
