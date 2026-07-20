package io.example.qa.ui.voip;

import io.example.qa.BaseSipTrunkUiTest;
import io.example.qa.data.UiText;
import io.example.qa.factory.model.TestBrand;
import io.example.qa.factory.model.TestSipTrunk;
import io.example.qa.pages.AlertBanner;
import io.example.qa.pages.BrandSipTrunksPage;
import io.qameta.allure.AllureId;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import static com.codeborne.selenide.Condition.exist;
import static com.codeborne.selenide.Condition.visible;

/**
 * EXAMPLE-930 "[VoIP Settings] SIP Trunk management. Delete SIP Trunk". One Chrome session per class; the
 * base provisions the unique session Admin, this class seeds a HOST brand and two NON-global trunks
 * (a default/global trunk cannot be deleted, so country-specific ones are used). Deletion is verified
 * against the table (row gone) and the API oracle (keyed absence). Central cleanup / retain-on-bug.
 */
@Epic("Settings")
@Feature("Brands")
@Story("[VoIP] EXAMPLE-930 SIP Trunk management. Delete SIP Trunk")
public class SipTrunkDeleteTest extends BaseSipTrunkUiTest {

    private TestBrand hostBrand;
    private TestSipTrunk deleteTrunk;
    private TestSipTrunk keepTrunk;
    private TestSipTrunk globalTrunk;
    private TestSipTrunk backdropTrunk;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        hostBrand = brandFactory.create();
        deleteTrunk = sipTrunkFactory.createForCountry(hostBrand.getId(), "GB", true);
        keepTrunk = sipTrunkFactory.createForCountry(hostBrand.getId(), "GB", true);
        globalTrunk = sipTrunkFactory.createGlobal(hostBrand.getId(), true);     // for the delete-default test
        backdropTrunk = sipTrunkFactory.createForCountry(hostBrand.getId(), "GB", true);
    }

    @Test(description = "Admin deletes a trunk — confirmation, then removed from table and API")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("26650")
    public void adminDeletesTrunk() {
        BrandSipTrunksPage trunks = new BrandSipTrunksPage(driver).openForBrand(hostBrand.getId());
        trunks.clickDeleteByName(deleteTrunk.getName()).clickDelete();

        new AlertBanner(driver).shouldShowSuccess(UiText.SIP_TRUNK_DELETED);
        trunks.rowByName(deleteTrunk.getName()).shouldNot(exist);
        SoftAssert softly = new SoftAssert();
        softly.assertNull(sipTrunkFactory.fetchByName(hostBrand.getId(), deleteTrunk.getName()),
                "deleted trunk absent from GET .../sip");
        softly.assertAll();
    }

    @Test(description = "Cancel in the delete confirmation keeps the trunk")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26651")
    public void cancelKeepsTrunk() {
        BrandSipTrunksPage trunks = new BrandSipTrunksPage(driver).openForBrand(hostBrand.getId());
        trunks.clickDeleteByName(keepTrunk.getName()).clickCancel();

        trunks.rowByName(keepTrunk.getName()).shouldBe(visible);
        SoftAssert softly = new SoftAssert();
        softly.assertNotNull(sipTrunkFactory.fetchByName(hostBrand.getId(), keepTrunk.getName()),
                "kept trunk still present");
        softly.assertAll();
    }

    @Test(description = "Admin deletes a global (default) trunk — removed from table and API")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("26690")
    public void deleteGlobalTrunk() {
        // The backend has no global-delete guard (api DeleteSipTrunk) — a global/default trunk deletes.
        BrandSipTrunksPage trunks = new BrandSipTrunksPage(driver).openForBrand(hostBrand.getId());
        trunks.clickDeleteByName(globalTrunk.getName()).clickDelete();

        new AlertBanner(driver).shouldShowSuccess(UiText.SIP_TRUNK_DELETED);
        trunks.rowByName(globalTrunk.getName()).shouldNot(exist);
        SoftAssert softly = new SoftAssert();
        softly.assertNull(sipTrunkFactory.fetchByName(hostBrand.getId(), globalTrunk.getName()),
                "deleted global trunk absent from GET .../sip");
        softly.assertAll();
    }

    @Test(description = "Clicking outside the delete confirmation (backdrop) dismisses it and keeps the trunk")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26691")
    public void backdropDismissesDeleteDialog() {
        BrandSipTrunksPage trunks = new BrandSipTrunksPage(driver).openForBrand(hostBrand.getId());
        trunks.clickDeleteByName(backdropTrunk.getName()).dismissByOutsideClick();

        // === Assert: the dialog closed without deleting — the trunk is kept in the table and the API ===
        trunks.rowByName(backdropTrunk.getName()).shouldBe(visible);
        SoftAssert softly = new SoftAssert();
        softly.assertNotNull(sipTrunkFactory.fetchByName(hostBrand.getId(), backdropTrunk.getName()),
                "trunk still present after outside-click dismiss");
        softly.assertAll();
    }
}
