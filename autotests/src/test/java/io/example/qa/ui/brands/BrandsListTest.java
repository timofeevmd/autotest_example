package io.example.qa.ui.brands;

import io.example.qa.BaseBrandsUiTest;
import io.example.qa.api.dto.response.BrandResponse;
import io.example.qa.factory.model.TestBrand;
import io.example.qa.pages.BrandsPage;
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
 * EXAMPLE-111 US_1 "Get all brands". One Chrome session per class; base provisions the unique session
 * Admin, this class seeds its own brand via {@link #brandFactory}. Verifies the page sub-header
 * controls and that the seeded brand is rendered as a card whose link points at the same brand id
 * the API returns (UI ↔ API oracle). Central cleanup / retain-on-bug.
 */
@Epic("Settings")
@Feature("Brands")
@Story("[Brands page] EXAMPLE-111 Get all brands")
public class BrandsListTest extends BaseBrandsUiTest {

    private TestBrand listedBrand;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        listedBrand = brandFactory.create();
    }

    @Test(description = "Sub-header shows the 'Brands' title and the 'Add Brand' button")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26399")
    public void subHeaderShowsControls() {
        BrandsPage brands = new BrandsPage(driver).openByUrl();

        brands.title().shouldBe(visible);
        brands.addBrandButton().shouldBe(visible);
    }

    @Test(description = "Open the Brands page via the Settings sidebar menu (AC_1 steps 2-4)")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26400")
    public void navigateToBrandsViaSidebar() {
        // Base logged the session in (landing on /customers); reach Brands through the sidebar (SPA nav).
        BrandsPage brands = new BrandsPage(driver)
                .clickSettingsMenu()
                .clickBrandsNavLink();

        brands.title().shouldBe(visible);            // "Brands" header renders only on the list page
        brands.addBrandButton().shouldBe(visible);
    }

    @Test(description = "A seeded brand is rendered as a card linking to its API id (non-zero list)")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("26401")
    public void seededBrandAppearsInListMatchingApi() {
        BrandsPage brands = new BrandsPage(driver).openByUrl();

        // === UI ↔ API oracle: API returns exactly the seeded brand, and its card links to that id ===
        BrandResponse api = brandFactory.fetchByName(listedBrand.getName());
        SoftAssert softly = new SoftAssert();
        softly.assertNotNull(api, "brand from GET /brands?search");
        softly.assertEquals((Object) api.getId(), listedBrand.getId(), "brand id (API vs seeded)");
        softly.assertEquals(api.getName(), listedBrand.getName(), "brand name (API vs seeded)");
        String href = brands.cardByName(listedBrand.getName()).shouldBe(visible).getAttribute("href");
        softly.assertTrue(href.endsWith("/brands/" + listedBrand.getId()), "brand card link target");
        softly.assertAll();
    }
}
