package io.example.qa.pages;

import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.SelenideElement;
import io.example.qa.core.BasePage;
import io.example.qa.data.UiText;
import org.openqa.selenium.support.FindBy;

import static com.codeborne.selenide.Condition.enabled;
import static com.codeborne.selenide.Condition.visible;

/**
 * The manual-call controls on the lead profile (EXAMPLE-2075 / EXAMPLE-2078), rendered by app's
 * {@code CustomerCall} — present only when telephony is on AND the lead is callable ({@code canCall}).
 * A {@code "SIP Trunk"} MUI Select (scoped by its {@code InputLabel} text — the sanctioned way to anchor
 * a MUI Select) plus a {@code "Start Call"} button (resolved from the button collection by EXTRACTED
 * text). When no enabled trunk exists the selector shows {@code "Select"} and Start Call is disabled; a
 * seeded global trunk becomes the default selection and enables Start Call.
 */
public class LeadCallControls extends BasePage<LeadCallControls> {

    @FindBy(xpath = "//div[contains(concat(' ',normalize-space(@class),' '),' MuiFormControl-root ')]"
            + "[.//label[normalize-space(.)='SIP Trunk']]"
            + "//div[contains(concat(' ',normalize-space(@class),' '),' MuiSelect-select ')]")
    private SelenideElement sipTrunkSelect;

    @FindBy(xpath = "//button[contains(concat(' ',normalize-space(@class),' '),' MuiButton-root ')]")
    private ElementsCollection buttons;

    public LeadCallControls(SelenideDriver driver) {
        super(driver);
    }

    private SelenideElement startCallButtonOrNull() {
        for (SelenideElement b : buttons) {
            if (UiText.START_CALL.equals(b.text().trim())) {
                return b;
            }
        }
        return null;
    }

    /** True iff the "Start Call" button is present (polls briefly — the controls gate on the lead query). */
    public boolean hasStartCallButton() {
        for (int attempt = 0; attempt < 16; attempt++) {
            if (startCallButtonOrNull() != null) {
                return true;
            }
            sleepQuietly(250);
        }
        return false;
    }

    public boolean hasSipTrunkSelect() {
        return sipTrunkSelect.exists();
    }

    /** The selector's displayed value — {@link UiText#TRUNK_SELECT_PLACEHOLDER} ("Select") or a trunk name. */
    public String selectedTrunkText() {
        return sipTrunkSelect.shouldBe(visible).text().trim();
    }

    public boolean startCallEnabled() {
        SelenideElement b = startCallButtonOrNull();
        return b != null && b.is(enabled);
    }

    private static void sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }
}
