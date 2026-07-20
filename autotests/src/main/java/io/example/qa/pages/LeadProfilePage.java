package io.example.qa.pages;

import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.SelenideElement;
import io.example.qa.core.BasePage;
import io.example.qa.modalwindow.ChangeStatusDialogModal;
import io.example.qa.modalwindow.LeadAssignmentDialog;
import io.qameta.allure.Step;
import org.openqa.selenium.support.FindBy;

import java.util.NoSuchElementException;

import static com.codeborne.selenide.Condition.visible;

/**
 * The Lead Profile screen of app at {@code /example/{internalLeadId}} (EXAMPLE-2037/2044/2045/2046 +
 * the assign/unassign control of EXAMPLE-2047/2083). Three render states are distinguished WITHOUT text
 * locators:
 * <ul>
 *   <li><b>profile</b> — the lead-name header is an {@code h4} ({@code LeadDetailContent});</li>
 *   <li><b>access denied</b> / <b>not found</b> — an {@code h3} message screen (no {@code h4}); the
 *       exact wording is EXTRACTED via {@link #errorTitleText()} and compared in the test (the API
 *       status is the primary oracle).</li>
 * </ul>
 * The assign/unassign control is a single MUI button whose label is {@code "Assign to me"} or
 * {@code "Unassign"} — there is no stable attribute on it (app has no data-testid), so it is
 * resolved from the page's button collection by comparing EXTRACTED text in code (never in a selector).
 */
public class LeadProfilePage extends BasePage<LeadProfilePage> {

    public static final String ASSIGN_TO_ME = "Assign to me";
    public static final String UNASSIGN = "Unassign";

    private static final String H_CLASS = "//*[contains(concat(' ',normalize-space(@class),' '),' %s ')]";

    @FindBy(xpath = "//*[contains(concat(' ',normalize-space(@class),' '),' MuiTypography-h4 ')]")
    private SelenideElement leadNameHeader;

    @FindBy(xpath = "//*[contains(concat(' ',normalize-space(@class),' '),' MuiTypography-h3 ')]")
    private SelenideElement errorTitle;

    @FindBy(xpath = "//button[contains(concat(' ',normalize-space(@class),' '),' MuiButton-root ')]")
    private ElementsCollection buttons;

    /**
     * The Account-Status edit pencil (EXAMPLE-2060), shown only for Agent/Manager ({@code canEditStatus}).
     * The custom {@code IconButton} has no aria-label, app strips {@code data-testid} from the
     * build, and the Emotion {@code css-*} classes are unstable — so the only stable hook is the
     * {@code "Account Status:"} field label: the pencil is the {@code MuiIconButton} in that label's
     * value box. (Same field-label anchoring the repo uses for other attribute-less icon buttons.)
     */
    @FindBy(xpath = "//p[normalize-space()='Account Status:']/following-sibling::div"
            + "//button[contains(concat(' ',normalize-space(@class),' '),' MuiIconButton-root ')]")
    private SelenideElement statusEditPencil;

    public LeadProfilePage(SelenideDriver driver) {
        super(driver);
    }

    /** Navigate to the lead profile by INTERNAL lead id. Does not assert which render state appears. */
    @Step("Open lead profile /example/{internalLeadId}")
    public LeadProfilePage open(long internalLeadId) {
        driver.open("/example/" + internalLeadId);
        return this;
    }

    /** The lead-name header ({@code h4}) — visible only when the profile (not an error screen) rendered. */
    public SelenideElement leadName() {
        return leadNameHeader;
    }

    /** The error-screen title ({@code h3}); use its extracted text to tell access-denied from not-found. */
    public String errorTitleText() {
        return errorTitle.shouldBe(visible).text();
    }

    /** True iff a visible action button with exactly {@code label} is present (profile must have rendered). */
    public boolean hasActionButton(String label) {
        leadNameHeader.shouldBe(visible);
        for (SelenideElement b : buttons) {
            if (label.equals(b.text().trim())) {
                return true;
            }
        }
        return false;
    }

    private SelenideElement actionButton(String label) {
        leadNameHeader.shouldBe(visible);
        for (SelenideElement b : buttons) {
            if (label.equals(b.text().trim())) {
                return b;
            }
        }
        throw new NoSuchElementException("No lead-profile action button labelled: " + label);
    }

    @Step("Click 'Assign to me'")
    public LeadAssignmentDialog clickAssignToMe() {
        actionButton(ASSIGN_TO_ME).shouldBe(visible).click();
        return new LeadAssignmentDialog(driver);
    }

    @Step("Click 'Unassign'")
    public LeadAssignmentDialog clickUnassign() {
        actionButton(UNASSIGN).shouldBe(visible).click();
        return new LeadAssignmentDialog(driver);
    }

    /** The chat panel on the right of the profile (EXAMPLE-2055). The profile must have rendered first. */
    public ChatPanelPage chatPanel() {
        leadNameHeader.shouldBe(visible);
        return new ChatPanelPage(driver);
    }

    /** True iff the Account-Status edit pencil is present (Agent/Manager). Profile must have rendered. */
    public boolean hasStatusEditPencil() {
        leadNameHeader.shouldBe(visible);
        return statusEditPencil.exists();
    }

    @Step("Open the Change Status dialog (Account-Status pencil)")
    public ChangeStatusDialogModal openStatusDialog() {
        leadNameHeader.shouldBe(visible);
        statusEditPencil.shouldBe(visible).click();
        return new ChangeStatusDialogModal(driver);
    }

    /** The manual-call controls (EXAMPLE-2075/2078) — present only for a callable lead. Profile must render. */
    public LeadCallControls callControls() {
        leadNameHeader.shouldBe(visible);
        return new LeadCallControls(driver);
    }
}
