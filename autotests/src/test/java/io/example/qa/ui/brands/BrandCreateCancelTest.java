package io.example.qa.ui.brands;

import io.example.qa.BaseBrandsUiTest;
import io.example.qa.factory.BrandFactory;
import io.example.qa.modalwindow.BrandFormModalWindow;
import io.example.qa.pages.BrandsPage;
import io.qameta.allure.AllureId;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import static com.codeborne.selenide.Condition.exist;

/**
 * EXAMPLE-112 US_2 — the Cancel branch of the Create-brand dialog: cancelling closes the dialog and
 * creates nothing. One Chrome session per class (unique session Admin).
 */
@Epic("Settings")
@Feature("Brands")
@Story("[Brands page] Create a brand — cancel")
public class BrandCreateCancelTest extends BaseBrandsUiTest {

    @Test(description = "Cancel on the Create-brand form closes it and creates no brand")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26406")
    public void cancelClosesFormNoBrandCreated() {
        String typedName = BrandFactory.uniqueName();

        BrandsPage brands = new BrandsPage(driver).openByUrl();
        BrandFormModalWindow form = brands.clickAddBrand().setName(typedName);
        form.clickCancel();

        // === Assert: dialog closed, and nothing was persisted ===
        form.title().shouldNot(exist);
        SoftAssert softly = new SoftAssert();
        softly.assertNull(brandFactory.fetchByName(typedName),
                "no brand should exist after Cancel");
        softly.assertAll();
    }
}
