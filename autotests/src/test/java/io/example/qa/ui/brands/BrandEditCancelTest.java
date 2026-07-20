package io.example.qa.ui.brands;

import io.example.qa.BaseBrandsUiTest;
import io.example.qa.factory.BrandFactory;
import io.example.qa.factory.model.TestBrand;
import io.example.qa.modalwindow.BrandFormModalWindow;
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

import static com.codeborne.selenide.Condition.exist;

/**
 * EXAMPLE-125 US_3 — the Cancel branch of the Edit-brand dialog: cancelling closes the dialog and the
 * brand name is left unchanged (API oracle). Each test seeds its own brand.
 */
@Epic("Settings")
@Feature("Brands")
@Story("[Brands page] EXAMPLE-125 Edit the brand name — cancel")
public class BrandEditCancelTest extends BaseBrandsUiTest {

    private TestBrand brand;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        brand = brandFactory.create();
    }

    @Test(description = "Cancel in the Edit-brand dialog discards the change (name unchanged)")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26414")
    public void cancelEditKeepsOriginalName() {
        BrandsPage brands = new BrandsPage(driver).openByUrl();
        BrandFormModalWindow form = brands.clickEditByName(brand.getName());
        form.setName(BrandFactory.uniqueName());   // type a new name but do NOT save
        form.clickCancel();

        // === Assert: dialog closed and the persisted name is still the original ===
        form.title().shouldNot(exist);
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(brandFactory.fetch(brand.getId()).getName(), brand.getName(),
                "persisted brand name after Cancel");
        softly.assertAll();
    }
}
