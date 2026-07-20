package io.example.qa.ui.brandusers;

import io.example.qa.BaseBrandUsersUiTest;
import io.example.qa.api.dto.response.BrandUserResponse;
import io.example.qa.data.UiText;
import io.example.qa.factory.model.TestBrand;
import io.example.qa.factory.model.TestBrandUser;
import io.example.qa.pages.AlertBanner;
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

import static com.codeborne.selenide.Condition.attribute;
import static com.codeborne.selenide.Condition.visible;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * EXAMPLE-200 "Unmap source system users from Dialer users" (AC_3). Each mutating test seeds its own fresh
 * MAPPED source user so they never interfere. Asserts the confirmation window, the success banner +
 * removed mapping (API oracle), cancel-keeps-mapping, the Unmap-disabled rule, and that the freed Agent
 * reappears in search-unmapped.
 */
@Epic("Settings")
@Feature("Brands")
@Story("[Brands page] [Users] EXAMPLE-200 Unmap source system users from Dialer users")
public class BrandUserUnmapTest extends BaseBrandUsersUiTest {

    private TestBrand hostBrand;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        hostBrand = brandFactory.create();
        brandUserFactory.enableIntegration(hostBrand.getId());
    }

    @Test(description = "Unmap confirmation window shows the title for a mapped user")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26807")
    public void unmapConfirmWindow() {
        TestBrandUser mapped = brandUserFactory.importMapped(hostBrand.getId());
        new BrandUsersPage(driver)
                .openForBrand(hostBrand.getId())
                .clickUnmapUser(mapped.getSourceUserId())
                .title().shouldBe(visible);
    }

    @Test(description = "Confirm unmap — success banner, window closes, mapping removed (API oracle)")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("26809")
    public void confirmUnmapSucceeds() {
        TestBrandUser mapped = brandUserFactory.importMapped(hostBrand.getId());
        new BrandUsersPage(driver)
                .openForBrand(hostBrand.getId())
                .clickUnmapUser(mapped.getSourceUserId())
                .confirmUnmap();

        new AlertBanner(driver).shouldShowSuccess(UiText.BRAND_USER_UNMAPPED);

        BrandUserResponse api = brandUserFactory.findBySourceUserId(hostBrand.getId(), mapped.getSourceUserId());
        SoftAssert softly = new SoftAssert();
        softly.assertNotNull(api, "source user after unmap");
        softly.assertFalse(api.isMapped(), "no longer mapped");
        softly.assertAll();
    }

    @Test(description = "Cancel on the unmap confirmation keeps the mapping")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26811")
    public void cancelKeepsMapping() {
        TestBrandUser mapped = brandUserFactory.importMapped(hostBrand.getId());
        new BrandUsersPage(driver)
                .openForBrand(hostBrand.getId())
                .clickUnmapUser(mapped.getSourceUserId())
                .cancel();

        BrandUserResponse api = brandUserFactory.findBySourceUserId(hostBrand.getId(), mapped.getSourceUserId());
        SoftAssert softly = new SoftAssert();
        softly.assertNotNull(api, "source user after cancelled unmap");
        softly.assertTrue(api.isMapped(), "still mapped");
        softly.assertEquals(api.getUserId(), mapped.getDialerUserId(), "mapped to the original dialer user");
        softly.assertAll();
    }

    @Test(description = "Unmap button is disabled for a source user with no mapping")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26813")
    public void unmapDisabledForUnmapped() {
        TestBrandUser unmapped = brandUserFactory.importUnmapped(hostBrand.getId());
        BrandUsersPage page = new BrandUsersPage(driver).openForBrand(hostBrand.getId());
        page.openActionsMenu(unmapped.getSourceUserId());
        page.unmapUserMenuItem().shouldBe(visible).shouldHave(attribute("aria-disabled", "true"));
    }

    @Test(description = "After unmap the Dialer user reappears in search-unmapped (API oracle)")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26819")
    public void freedAgentReappearsInSearch() {
        TestBrandUser mapped = brandUserFactory.importMapped(hostBrand.getId());
        Integer dialerUserId = mapped.getDialerUserId();

        new BrandUsersPage(driver)
                .openForBrand(hostBrand.getId())
                .clickUnmapUser(mapped.getSourceUserId())
                .confirmUnmap();
        new AlertBanner(driver).shouldShowSuccess(UiText.BRAND_USER_UNMAPPED);

        assertThat(brandUserFactory.searchUnmapped(hostBrand.getId(), mapped.getFirstName()))
                .as("freed agent available again after unmap")
                .anyMatch(a -> a.getId() != null && dialerUserId != null && a.getId() == dialerUserId.longValue());
    }
}
