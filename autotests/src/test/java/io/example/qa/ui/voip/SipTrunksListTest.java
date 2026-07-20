package io.example.qa.ui.voip;

import io.example.qa.BaseSipTrunkUiTest;
import io.example.qa.api.dto.response.SipTrunkResponse;
import io.example.qa.factory.model.TestBrand;
import io.example.qa.factory.model.TestSipTrunk;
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

import static com.codeborne.selenide.CollectionCondition.itemWithText;
import static com.codeborne.selenide.Condition.visible;

/**
 * EXAMPLE-930 "[VoIP Settings] SIP Trunk management. SIP Trunks view". One Chrome session per class; the
 * base provisions the unique session Admin, this class seeds a HOST brand and a (global SIP) trunk on
 * it. Verifies the sub-header / table columns and that the seeded trunk is rendered in a row matching
 * {@code GET .../sip} (UI ↔ API oracle). Central cleanup / retain-on-bug.
 */
@Epic("Settings")
@Feature("Brands")
@Story("[VoIP] EXAMPLE-930 SIP Trunk management. SIP Trunks view")
public class SipTrunksListTest extends BaseSipTrunkUiTest {

    private TestBrand hostBrand;
    private TestSipTrunk listedTrunk;
    private TestBrand emptyBrand;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        hostBrand = brandFactory.create();
        listedTrunk = sipTrunkFactory.createGlobal(hostBrand.getId(), true);
        emptyBrand = brandFactory.create();   // a brand with NO trunks for the empty-state test
    }

    @Test(description = "VoIP sub-header shows the Add Trunk button and the SIP-trunks table columns")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26635")
    public void subHeaderShowsControls() {
        BrandSipTrunksPage trunks = new BrandSipTrunksPage(driver).openForBrand(hostBrand.getId());

        trunks.addTrunkButton().shouldBe(visible);
        trunks.table().shouldBe(visible);
        trunks.columnHeaders()
                .shouldHave(itemWithText("Trunk name"))
                .shouldHave(itemWithText("IP/URI"))
                .shouldHave(itemWithText("Port"))
                .shouldHave(itemWithText("Action"));
    }

    @Test(description = "A seeded SIP trunk is rendered in the table and matches GET .../sip")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("26636")
    public void seededTrunkAppearsMatchingApi() {
        BrandSipTrunksPage trunks = new BrandSipTrunksPage(driver).openForBrand(hostBrand.getId());
        trunks.rowByName(listedTrunk.getName()).shouldBe(visible);

        SipTrunkResponse api = sipTrunkFactory.fetchByName(hostBrand.getId(), listedTrunk.getName());
        SoftAssert softly = new SoftAssert();
        softly.assertNotNull(api, "trunk from GET .../sip?name");
        softly.assertEquals(api.getId(), listedTrunk.getId(), "trunk id (API vs seeded)");
        softly.assertEquals(api.getName(), listedTrunk.getName(), "trunk name");
        softly.assertEquals(api.getUri(), listedTrunk.getUri(), "trunk uri");
        softly.assertAll();
    }

    @Test(description = "VoIP tab with no trunks shows the 'No SIP Trunks have been created yet' empty state")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26689")
    public void emptyVoipTabShowsEmptyState() {
        BrandSipTrunksPage trunks = new BrandSipTrunksPage(driver).openForBrand(emptyBrand.getId());

        // The Add Trunk control is still available; the table renders the empty-state copy, no data rows.
        trunks.addTrunkButton().shouldBe(visible);
        trunks.emptyState().shouldBe(visible);
        SoftAssert softly = new SoftAssert();
        softly.assertNull(sipTrunkFactory.fetchByName(emptyBrand.getId(), listedTrunk.getName()),
                "the empty brand has no trunks (API oracle)");
        softly.assertAll();
    }
}
