package io.example.qa.ui.brands;

import io.example.qa.BaseBrandsUiTest;
import io.example.qa.api.dto.response.BrandResponse;
import io.example.qa.factory.model.TestBrand;
import io.example.qa.modalwindow.DeleteBrandModalWindow;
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

import static com.codeborne.selenide.Condition.disappear;
import static com.codeborne.selenide.Condition.visible;

/**
 * EXAMPLE-219 US_4 "Delete a brand". Each test seeds its own brand (with no assigned phone numbers, so
 * deletion is allowed) and asserts against the API oracle (GET /brands?search). One Chrome session
 * per class (unique session Admin).
 */
@Epic("Settings")
@Feature("Brands")
@Story("[Brands page] EXAMPLE-219 Delete a brand")
public class BrandDeleteTest extends BaseBrandsUiTest {

    private TestBrand deleteBrand;   // removed by the happy-path delete
    private TestBrand keepBrand;     // kept (Cancel branch)

    @BeforeClass(alwaysRun = true)
    public void seed() {
        deleteBrand = brandFactory.create();
        keepBrand = brandFactory.create();
    }

    @Test(description = "Admin deletes a brand — confirmation, then removed from list and API")
    @Severity(SeverityLevel.BLOCKER)
    @AllureId("26415")
    public void adminDeletesBrand() {
        BrandsPage brands = new BrandsPage(driver).openByUrl();
        DeleteBrandModalWindow confirm = brands.clickDeleteByName(deleteBrand.getName());
        confirm.title().shouldBe(visible);   // "Delete the brand?"
        confirm.clickDelete();

        // The dialog closes only after the DELETE round-trips — wait for it so the API/UI checks below
        // don't race the backend (the deterministic completion signal).
        confirm.title().should(disappear);

        // === UI ↔ API oracle: API is primary (the brand is gone), the UI card absence is the auxiliary
        // half. Re-open the page for a deterministic fresh render before reading the list. ===
        SoftAssert softly = new SoftAssert();
        softly.assertNull(brandFactory.fetchByName(deleteBrand.getName()),
                "brand should be absent after deletion");
        brands.openByUrl();
        softly.assertFalse(brands.isCardPresent(deleteBrand.getName()),
                "deleted brand card should no longer be rendered");
        softly.assertAll();
    }

    @Test(description = "Cancel in the delete confirmation keeps the brand")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26416")
    public void cancelKeepsBrand() {
        BrandsPage brands = new BrandsPage(driver).openByUrl();
        DeleteBrandModalWindow confirm = brands.clickDeleteByName(keepBrand.getName());
        confirm.clickCancel();

        // === Assert: the brand is still present — card visible and API returns exactly that brand ===
        brands.cardByName(keepBrand.getName()).shouldBe(visible);
        BrandResponse api = brandFactory.fetchByName(keepBrand.getName());
        SoftAssert softly = new SoftAssert();
        softly.assertNotNull(api, "kept brand from GET /brands?search");
        softly.assertEquals(api.getId(), (Long) keepBrand.getId(), "kept brand id");
        softly.assertEquals(api.getName(), keepBrand.getName(), "kept brand name");
        softly.assertAll();
    }
}
