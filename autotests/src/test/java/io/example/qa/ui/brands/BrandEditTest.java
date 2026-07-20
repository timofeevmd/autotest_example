package io.example.qa.ui.brands;

import io.example.qa.BaseBrandsUiTest;
import io.example.qa.api.dto.response.BrandResponse;
import io.example.qa.data.UiText;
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

import static com.codeborne.selenide.Condition.disabled;
import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Condition.visible;

/**
 * EXAMPLE-125 US_3 "Edit the brand name". Each test seeds its OWN brand via the API (so the tests never
 * interfere within the class) and asserts the edit against the API oracle (GET /brands/{id}).
 */
@Epic("Settings")
@Feature("Brands")
@Story("[Brands page] EXAMPLE-125 Edit the brand name")
public class BrandEditTest extends BaseBrandsUiTest {

    private TestBrand editBrand;        // mutated by the happy-path edit
    private TestBrand unchangedBrand;   // opened but not edited (Save-disabled check)
    private TestBrand invalidBrand;     // edited to an invalid name
    private TestBrand dupTarget;        // the name the duplicate-edit collides with
    private TestBrand dupEdited;        // the brand whose name is edited to dupTarget's

    @BeforeClass(alwaysRun = true)
    public void seed() {
        editBrand = brandFactory.create();
        unchangedBrand = brandFactory.create();
        invalidBrand = brandFactory.create();
        dupTarget = brandFactory.create();
        dupEdited = brandFactory.create();
    }

    @Test(description = "Admin edits a brand name and saves — GET /brands/{id} reflects the new name")
    @Severity(SeverityLevel.BLOCKER)
    @AllureId("26410")
    public void adminEditsBrandName() {
        String newName = BrandFactory.uniqueName();

        BrandsPage brands = new BrandsPage(driver).openByUrl();
        BrandFormModalWindow form = brands.clickEditByName(editBrand.getName());
        form.title().shouldBe(visible);   // "Edit brand"
        form.setName(newName).clickSave();

        // === UI ↔ API oracle — full state after edit: name changed, id unchanged ===
        new BrandsPage(driver).title().shouldBe(visible);
        BrandResponse api = brandFactory.fetch(editBrand.getId());
        SoftAssert softly = new SoftAssert();
        softly.assertEquals(api.getId(), (Long) editBrand.getId(), "brand id unchanged");
        softly.assertEquals(api.getName(), newName, "brand name changed");
        softly.assertAll();
    }

    @Test(description = "Save is disabled until the brand name is changed (not dirty)")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26411")
    public void saveDisabledWhenNameUnchanged() {
        BrandsPage brands = new BrandsPage(driver).openByUrl();
        BrandFormModalWindow form = brands.clickEditByName(unchangedBrand.getName());

        // Pre-filled with the current name and not yet edited → Save stays disabled.
        form.saveButton().shouldBe(disabled);
    }

    @Test(description = "Editing to an invalid name disables Save and shows the validation message")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26412")
    public void editToInvalidNameDisablesSave() {
        BrandsPage brands = new BrandsPage(driver).openByUrl();
        BrandFormModalWindow form = brands.clickEditByName(invalidBrand.getName())
                .setName("ab--cd");   // two consecutive special characters (EXAMPLE-214)

        form.nameError().shouldBe(visible).shouldHave(text("Split the special characters"));
        form.saveButton().shouldBe(disabled);
    }

    @Test(description = "Editing to an existing brand name is rejected — error shown, dialog stays open")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("26413")
    public void editToDuplicateNameRejected() {
        BrandsPage brands = new BrandsPage(driver).openByUrl();
        BrandFormModalWindow form = brands.clickEditByName(dupEdited.getName())
                .setName(dupTarget.getName())   // valid format → Save enabled
                .clickSave();                    // backend replies 409 Conflict

        // === Assert: the field shows the "already exists" error and the dialog remains open ===
        form.nameError().shouldBe(visible).shouldHave(text(UiText.NAME_ALREADY_EXISTS));
        form.title().shouldBe(visible);
    }
}
