package io.example.qa.ui.brandusers;

import io.example.qa.BaseBrandUsersUiTest;
import io.example.qa.api.dto.response.BrandUserResponse;
import io.example.qa.factory.model.TestBrand;
import io.example.qa.factory.model.TestBrandUser;
import io.example.qa.pages.BrandUsersPage;
import io.qameta.allure.AllureId;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import static com.codeborne.selenide.Condition.visible;

/**
 * EXAMPLE-199 (AC_2) — the Remap branch. When Map User is clicked for an ALREADY-mapped source user, the
 * Remap confirmation window opens; cancelling it keeps the existing mapping (API oracle).
 */
@Epic("Settings")
@Feature("Brands")
@Story("[Brands page] [Users] EXAMPLE-199 Map source system users to Dialer users")
public class BrandUserRemapTest extends BaseBrandUsersUiTest {

    private TestBrand hostBrand;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        hostBrand = brandFactory.create();
        brandUserFactory.enableIntegration(hostBrand.getId());
    }

    @Test(description = "Mapping an already-mapped source user opens the Remap confirmation window")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26793")
    public void alreadyMappedOpensRemapConfirm() {
        TestBrandUser mapped = brandUserFactory.importMapped(hostBrand.getId());
        new BrandUsersPage(driver)
                .openForBrand(hostBrand.getId())
                .clickMapUserExpectingRemap(mapped.getSourceUserId())
                .title().shouldBe(visible);
    }

    @Test(description = "Cancel on the Remap confirmation keeps the existing mapping")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26795")
    public void remapCancelKeepsMapping() {
        TestBrandUser mapped = brandUserFactory.importMapped(hostBrand.getId());
        new BrandUsersPage(driver)
                .openForBrand(hostBrand.getId())
                .clickMapUserExpectingRemap(mapped.getSourceUserId())
                .cancel();

        // API oracle: the original mapping is unchanged.
        BrandUserResponse api = brandUserFactory.findBySourceUserId(hostBrand.getId(), mapped.getSourceUserId());
        SoftAssert softly = new SoftAssert();
        softly.assertNotNull(api, "source user after cancelled remap");
        softly.assertTrue(api.isMapped(), "still mapped");
        softly.assertEquals(api.getUserId(), mapped.getDialerUserId(), "mapped to the original dialer user");
        softly.assertAll();
    }
}
