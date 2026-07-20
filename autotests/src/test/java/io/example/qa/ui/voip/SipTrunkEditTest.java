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

import static com.codeborne.selenide.Condition.disabled;

/**
 * EXAMPLE-930 "[VoIP Settings] SIP Trunk management. Update SIP Trunk". One Chrome session per class; the
 * base provisions the unique session Admin, this class seeds a HOST brand and a (global SIP) trunk.
 * The edit form is reached by clicking the trunk's name in the list (the front-end only mounts the
 * form when the row's edit state is set — a direct trunkId URL is stripped). The persisted edit is
 * verified against {@code GET .../sip/{id}}. The seeded trunk has a (SIP) password, so Save is
 * disabled until a field actually changes. Central cleanup / retain-on-bug.
 */
@Epic("Settings")
@Feature("Brands")
@Story("[VoIP] EXAMPLE-930 SIP Trunk management. Update SIP Trunk")
public class SipTrunkEditTest extends BaseSipTrunkUiTest {

    private TestBrand hostBrand;
    private TestSipTrunk editTrunk;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        hostBrand = brandFactory.create();
        editTrunk = sipTrunkFactory.createGlobal(hostBrand.getId(), true);
    }

    @Test(description = "Admin edits a trunk channel limit and saves — GET .../{id} reflects it")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("26645")
    public void editChannelLimitSaves() {
        String newLimit = "11";

        new BrandSipTrunksPage(driver).openForBrand(hostBrand.getId())
                .clickEditByName(editTrunk.getName())
                .setChannelLimit(newLimit)
                .clickSave()
                .confirmSave();

        new AlertBanner(driver).shouldShowSuccess(UiText.SIP_TRUNK_UPDATED);
        // Oracle via the list endpoint (the single-GET .../sip/{id} is not routed → 404); name is stable.
        SipTrunkResponse api = sipTrunkFactory.fetchByName(hostBrand.getId(), editTrunk.getName());
        SoftAssert softly = new SoftAssert();
        softly.assertNotNull(api, "edited trunk from GET .../sip?name");
        softly.assertEquals(api.getChannelLimit(), 11, "edited channel limit");
        softly.assertEquals(api.getName(), editTrunk.getName(), "name unchanged on channel-limit edit");
        softly.assertAll();
    }

    @Test(description = "Save is disabled until a field changes (not dirty)")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26646")
    public void saveDisabledUntilDirty() {
        new BrandSipTrunksPage(driver).openForBrand(hostBrand.getId())
                .clickEditByName(editTrunk.getName())
                .saveButton().shouldBe(disabled);
    }

    @Test(description = "Cancel on the edit form discards the change")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26647")
    public void cancelDiscardsChange() {
        SipTrunkResponse before = sipTrunkFactory.fetchByName(hostBrand.getId(), editTrunk.getName());

        new BrandSipTrunksPage(driver).openForBrand(hostBrand.getId())
                .clickEditByName(editTrunk.getName())
                .setChannelLimit("99")
                .clickCancel();

        SipTrunkResponse after = sipTrunkFactory.fetchByName(hostBrand.getId(), editTrunk.getName());
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(after.getChannelLimit(), before.getChannelLimit(),
                "channel limit unchanged after Cancel");
        softly.assertAll();
    }
}
