package io.example.qa.ui.brandusers;

import io.example.qa.BaseBrandUsersUiTest;
import io.example.qa.data.UiText;
import io.example.qa.factory.model.TestBrand;
import io.example.qa.pages.BrandUsersPage;
import io.qameta.allure.AllureId;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Condition.visible;

/**
 * EXAMPLE-198 (AC_1) — empty state. A brand with no imported source-system users shows the
 * "No users have been received from the source system." message and no rows.
 */
@Epic("Settings")
@Feature("Brands")
@Story("[Brands page] [Users] EXAMPLE-198 Get the list of brand users")
public class BrandUsersEmptyTest extends BaseBrandUsersUiTest {

    private TestBrand emptyBrand;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        // A fresh brand with NO imported source-system users.
        emptyBrand = brandFactory.create();
    }

    @Test(description = "Empty result shows the no-users message")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26773")
    public void emptyStateMessage() {
        BrandUsersPage page = new BrandUsersPage(driver).openForBrand(emptyBrand.getId());
        // Structural anchor (NoResultsFound message element); the copy is EXTRACTED to verify (auxiliary).
        page.noResultsMessage().shouldBe(visible).shouldHave(text(UiText.NO_SOURCE_USERS));
    }
}
