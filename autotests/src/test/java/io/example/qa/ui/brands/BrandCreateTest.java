package io.example.qa.ui.brands;

import io.example.qa.BaseBrandsUiTest;
import io.example.qa.api.dto.response.BrandResponse;
import io.example.qa.data.UiText;
import io.example.qa.factory.BrandFactory;
import io.example.qa.factory.model.TestBrand;
import io.example.qa.modalwindow.BrandFormModalWindow;
import io.example.qa.pages.AlertBanner;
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

import static com.codeborne.selenide.Condition.disabled;
import static com.codeborne.selenide.Condition.exist;
import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Condition.visible;

/**
 * EXAMPLE-112 US_2 "Create a brand". One Chrome session per class (base logs in as the unique session
 * Admin). The happy-path brand is created through the UI and removed on a green run via
 * {@link #cleanupFeatureData()} (retained on failure for investigation).
 */
@Epic("Settings")
@Feature("Brands")
@Story("[Brands page] EXAMPLE-112 Create a brand")
public class BrandCreateTest extends BaseBrandsUiTest {

    private String createdName;
    private TestBrand existingBrand;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        // A pre-existing brand whose name the duplicate-rejection test collides with.
        existingBrand = brandFactory.create();
    }

    @Test(description = "Admin creates a new brand (happy path) — brand matches GET /brands")
    @Severity(SeverityLevel.BLOCKER)
    @AllureId("26403")
    public void adminCreatesBrand() {
        createdName = BrandFactory.uniqueName();

        BrandsPage brands = new BrandsPage(driver).openByUrl();
        brands.clickAddBrand()
                .setName(createdName)
                .clickCreate();

        // === Assert: success banner shown (the AC's success message), dialog closed; API returns a
        //     brand with exactly the entered name, and its card links to that brand id (explicit
        //     name + id anchors, not a bare not-null) ===
        new AlertBanner(driver).shouldShowSuccess(UiText.BRAND_CREATED);
        new BrandsPage(driver).title().shouldBe(visible); // back on the Brands page
        BrandResponse api = brandFactory.fetchByName(createdName);
        SoftAssert softly = new SoftAssert();
        softly.assertNotNull(api, "created brand from GET /brands?search");
        softly.assertEquals(api.getName(), createdName, "created brand name");
        softly.assertNotNull(api.getId(), "created brand id");
        String href = brands.cardByName(createdName).shouldBe(visible).getAttribute("href");
        softly.assertTrue(href.endsWith("/brands/" + api.getId()), "created brand card link target");
        softly.assertAll();
    }

    @Test(description = "Create button is disabled until the brand name is valid (empty form)")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26404")
    public void createButtonDisabledOnEmptyForm() {
        BrandsPage brands = new BrandsPage(driver).openByUrl();

        brands.clickAddBrand().createButton().shouldBe(disabled);
    }

    @Test(description = "Duplicate brand name is rejected — error shown, dialog stays open")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("26405")
    public void duplicateNameRejected() {
        BrandsPage brands = new BrandsPage(driver).openByUrl();
        BrandFormModalWindow form = brands.clickAddBrand()
                .setName(existingBrand.getName())   // valid format → Create becomes enabled
                .clickCreate();                      // backend replies 409 Conflict

        // === Assert: the field shows the "already exists" error and the dialog remains open ===
        form.nameError().shouldBe(visible).shouldHave(text(UiText.NAME_ALREADY_EXISTS));
        form.title().shouldBe(visible);
    }

    /** The UI-created brand is not held by brandFactory — remove it on green runs only. */
    @Override
    protected void cleanupFeatureData() {
        if (createdName != null) {
            brandFactory.deleteByName(createdName);
        }
        super.cleanupFeatureData();
    }
}
