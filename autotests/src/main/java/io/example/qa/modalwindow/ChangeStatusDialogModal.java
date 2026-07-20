package io.example.qa.modalwindow;

import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.SelenideElement;
import io.example.qa.core.BaseModal;
import io.qameta.allure.Step;
import org.openqa.selenium.support.FindBy;

import java.util.NoSuchElementException;

import static com.codeborne.selenide.Condition.disabled;
import static com.codeborne.selenide.Condition.enabled;
import static com.codeborne.selenide.Condition.visible;

/**
 * The Lead-Profile "Change Status" dialog (EXAMPLE-2060) — app's {@code ChangeStatusDialog} in its
 * NON-mandatory variant (opened by the Account-Status pencil). It is a {@code FreeDialog}
 * ({@code role='dialog'}) WITHOUT a {@code MuiDialogContentText} (that distinguishes it from the
 * stacked confirmation dialog). Contents: an {@code h6} title, a searchable status {@code RadioGroup},
 * a multiline Comment field (limit 500 → "Too long" helper + Save disabled), and Save / Close buttons
 * (Close present only because this variant is not mandatory). Save opens {@link StatusConfirmDialog}.
 */
public class ChangeStatusDialogModal extends BaseModal<ChangeStatusDialogModal> {

    /** The ChangeStatus FreeDialog: a dialog WITHOUT the confirmation's DialogContentText. */
    private static final String DIALOG =
            "//div[@role='dialog'][not(.//*[contains(concat(' ',normalize-space(@class),' '),' MuiDialogContentText-root ')])]";

    @FindBy(xpath = DIALOG + "//*[contains(concat(' ',normalize-space(@class),' '),' MuiTypography-h6 ')]")
    private SelenideElement title;

    @FindBy(xpath = DIALOG + "//textarea[not(@aria-hidden='true')]")
    private SelenideElement commentField;

    @FindBy(xpath = DIALOG + "//*[contains(concat(' ',normalize-space(@class),' '),' MuiFormHelperText-root ')]")
    private SelenideElement commentHelper;

    @FindBy(xpath = DIALOG + "//*[contains(concat(' ',normalize-space(@class),' '),' MuiRadio-root ')]")
    private ElementsCollection statusRadios;

    /** The status-name chip label of each row (sibling of its radio), in list order. */
    @FindBy(xpath = DIALOG + "//*[contains(concat(' ',normalize-space(@class),' '),' MuiChip-label ')]")
    private ElementsCollection statusLabels;

    @FindBy(xpath = DIALOG + "//button[contains(concat(' ',normalize-space(@class),' '),' MuiButton-root ')]")
    private ElementsCollection buttons;

    public ChangeStatusDialogModal(SelenideDriver driver) {
        super(driver);
    }

    public String titleText() {
        return title.shouldBe(visible).text().trim();
    }

    public boolean hasButton(String label) {
        title.shouldBe(visible);
        for (SelenideElement b : buttons) {
            if (label.equals(b.text().trim())) {
                return true;
            }
        }
        return false;
    }

    private SelenideElement button(String label) {
        title.shouldBe(visible);
        for (SelenideElement b : buttons) {
            if (label.equals(b.text().trim())) {
                return b;
            }
        }
        throw new NoSuchElementException("No Change-Status dialog button labelled: " + label);
    }

    @Step("Type a comment of {chars} characters")
    public ChangeStatusDialogModal typeComment(int chars) {
        commentField.shouldBe(visible).setValue("c".repeat(chars));
        return this;
    }

    @Step("Append {extra} more comment characters")
    public ChangeStatusDialogModal appendComment(int extra) {
        commentField.shouldBe(visible).sendKeys("c".repeat(extra));
        return this;
    }

    /** True iff the "Too long" comment helper is visible (comment over the 500-char limit). */
    public boolean commentTooLongShown() {
        return commentHelper.exists() && commentHelper.isDisplayed();
    }

    /** Number of selectable statuses loaded in the list (0 when the brand has none mapped); polls for
     *  the async status query to settle before reporting. */
    public int loadedStatusCount() {
        title.shouldBe(visible);
        for (int attempt = 0; attempt < 24; attempt++) {
            int n = statusRadios.size();
            if (n > 0) {
                return n;
            }
            try {
                Thread.sleep(250);
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
            }
        }
        return statusRadios.size();
    }

    /** Selects the first loaded status radio (used when the exact status is irrelevant — just pick one). */
    @Step("Select the first status in the list")
    public ChangeStatusDialogModal selectFirstStatus() {
        statusRadios.first().shouldBe(visible).click();
        return this;
    }

    /** Name of the first status in the list (the one {@link #selectFirstStatus()} picks) — the oracle the
     *  API read-back is checked against after a save. */
    public String firstStatusLabel() {
        return statusLabels.first().shouldBe(visible).text().trim();
    }

    public ChangeStatusDialogModal saveShouldBeEnabled() {
        button(io.example.qa.data.UiText.STATUS_SAVE).shouldBe(enabled);
        return this;
    }

    public ChangeStatusDialogModal saveShouldBeDisabled() {
        button(io.example.qa.data.UiText.STATUS_SAVE).shouldBe(disabled);
        return this;
    }

    @Step("Click 'Save'")
    public StatusConfirmDialog clickSave() {
        button(io.example.qa.data.UiText.STATUS_SAVE).shouldBe(visible).click();
        return new StatusConfirmDialog(driver);
    }

    @Step("Click 'Close'")
    public void clickClose() {
        button(io.example.qa.data.UiText.STATUS_CLOSE).shouldBe(visible).click();
    }

    /** The dialog title element — use {@code .shouldNot(exist)} to assert the dialog was dismissed. */
    public SelenideElement titleElement() {
        return title;
    }
}
