package io.example.qa.ui.voip;

import io.example.qa.BaseSipTrunkUiTest;
import io.example.qa.api.dto.response.SipTrunkResponse;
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

/**
 * EXAMPLE-930 "[VoIP Settings] SIP Trunk management. Update SIP Trunk" — the On/Off switch. One Chrome
 * session per class; the base provisions the unique session Admin, this class seeds a HOST brand with
 * an enabled and a disabled NON-global trunk (the On/Off switch is intentionally disabled for an
 * enabled GLOBAL trunk, so country-specific trunks are used here). The switch opens a confirmation
 * ("Turn the trunk on/off?"); after confirming, the new state is verified against
 * {@code GET .../sip/{id}} ({@code enabled}) plus the success banner. Central cleanup / retain-on-bug.
 */
@Epic("Settings")
@Feature("Brands")
@Story("[VoIP] EXAMPLE-930 SIP Trunk management. Update SIP Trunk")
public class SipTrunkToggleTest extends BaseSipTrunkUiTest {

    private TestBrand hostBrand;
    private TestSipTrunk enabledTrunk;
    private TestSipTrunk disabledTrunk;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        hostBrand = brandFactory.create();
        enabledTrunk = sipTrunkFactory.createForCountry(hostBrand.getId(), "GB", true);
        disabledTrunk = sipTrunkFactory.createForCountry(hostBrand.getId(), "GB", false);
    }

    @Test(description = "Turning a trunk off — confirmation, then enabled=false in the API")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("26648")
    public void turnTrunkOff() {
        new BrandSipTrunksPage(driver).openForBrand(hostBrand.getId())
                .clickToggleByName(enabledTrunk.getName())
                .confirmTurnOff();

        new AlertBanner(driver).shouldShowSuccess(UiText.SIP_TRUNK_UPDATED);
        SipTrunkResponse api = sipTrunkFactory.fetchByName(hostBrand.getId(), enabledTrunk.getName());
        SoftAssert softly = new SoftAssert();
        softly.assertFalse(api.isEnabled(), "trunk enabled after Turn off");
        softly.assertAll();
    }

    @Test(description = "Turning a trunk on — confirmation, then enabled=true in the API")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("26649")
    public void turnTrunkOn() {
        new BrandSipTrunksPage(driver).openForBrand(hostBrand.getId())
                .clickToggleByName(disabledTrunk.getName())
                .confirmTurnOn();

        new AlertBanner(driver).shouldShowSuccess(UiText.SIP_TRUNK_UPDATED);
        SipTrunkResponse api = sipTrunkFactory.fetchByName(hostBrand.getId(), disabledTrunk.getName());
        SoftAssert softly = new SoftAssert();
        softly.assertTrue(api.isEnabled(), "trunk enabled after Turn on");
        softly.assertAll();
    }
}
