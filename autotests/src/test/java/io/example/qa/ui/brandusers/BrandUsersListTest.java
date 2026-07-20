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

import java.util.List;

import static com.codeborne.selenide.CollectionCondition.sizeGreaterThan;
import static com.codeborne.selenide.Condition.attribute;
import static com.codeborne.selenide.Condition.visible;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * EXAMPLE-198 "Get the list of brand users" (AC_1). One Chrome per class; the base provisions the unique
 * session Admin, this class seeds a HOST brand and imports a MAPPED + an UNMAPPED source-system user.
 * Verifies the tab/table render, the columns, the Unmap-disabled rule, and that a row matches
 * {@code GET /brands/{id}/users} (UI ↔ API oracle).
 */
@Epic("Settings")
@Feature("Brands")
@Story("[Brands page] [Users] EXAMPLE-198 Get the list of brand users")
public class BrandUsersListTest extends BaseBrandUsersUiTest {

    private TestBrand hostBrand;
    private TestBrandUser mapped;
    private TestBrandUser unmapped;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        hostBrand = brandFactory.create();
        brandUserFactory.enableIntegration(hostBrand.getId());
        mapped = brandUserFactory.importMapped(hostBrand.getId());
        unmapped = brandUserFactory.importUnmapped(hostBrand.getId());
    }

    @Test(description = "Open the Brand Users tab from the Brands page — the table renders")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("26759")
    public void openTabTableRenders() {
        BrandUsersPage page = new BrandUsersPage(driver).openForBrand(hostBrand.getId());
        page.selectedTab().shouldBe(visible);
        page.table().shouldBe(visible);
        page.rows().shouldHave(sizeGreaterThan(0));
    }

    @Test(description = "Sub-header shows the Brand Users tab selected")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26763")
    public void subHeaderShowsTabs() {
        // Locate the selected tab structurally (@aria-selected='true'); the label is only EXTRACTED for
        // an auxiliary verification (tab labels are CSS text-transform:uppercase).
        BrandUsersPage page = new BrandUsersPage(driver).openForBrand(hostBrand.getId());
        page.selectedTab().shouldBe(visible);
        assertThat(page.selectedTab().text().trim()).as("selected tab label").isEqualToIgnoringCase("Brand Users");
    }

    @Test(description = "Brand users table renders all seven columns and the Action column")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26765")
    public void tableRendersColumns() {
        BrandUsersPage page = new BrandUsersPage(driver).openForBrand(hostBrand.getId());
        page.columnHeaders().shouldHave(sizeGreaterThan(0));
        // Extract the header texts and verify (auxiliary) — no text-based locator.
        List<String> headers = page.columnHeaders().texts();
        assertThat(headers).as("table column headers").contains(
                "Source User ID", "Source Full Name", "User ID",
                "First Name", "Last Name", "Email", "Role", "Action");
    }

    @Test(description = "Unmap button is disabled for a source user with no mapping")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("26767")
    public void unmapDisabledForUnmapped() {
        BrandUsersPage page = new BrandUsersPage(driver).openForBrand(hostBrand.getId());
        page.rows().shouldHave(sizeGreaterThan(0));
        page.openActionsMenu(unmapped.getSourceUserId());
        page.unmapUserMenuItem().shouldBe(visible).shouldHave(attribute("aria-disabled", "true"));

        // API oracle: the unmapped source user has no mapping in GET /brands/{id}/users.
        BrandUserResponse api = brandUserFactory.findBySourceUserId(hostBrand.getId(), unmapped.getSourceUserId());
        SoftAssert softly = new SoftAssert();
        softly.assertNotNull(api, "unmapped source user in GET .../users");
        softly.assertFalse(api.isMapped(), "unmapped row has no mapping");
        softly.assertAll();
    }

    @Test(description = "A mapped row matches GET /brands/{id}/users (UI ↔ API oracle, incl. role)")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("26777")
    public void rowMatchesApi() {
        BrandUsersPage page = new BrandUsersPage(driver).openForBrand(hostBrand.getId());
        page.rowBySourceUserId(mapped.getSourceUserId()).shouldBe(visible);

        // UI cells (read by the front-end column id).
        page.cell(mapped.getSourceUserId(), "sourceFullName").shouldHave(com.codeborne.selenide.Condition.text(mapped.getSourceFullName()));
        page.cell(mapped.getSourceUserId(), "email").shouldHave(com.codeborne.selenide.Condition.text(mapped.getEmail()));

        // API oracle: the row equals the seeded mapped user (explicit anchors: sourceUserId + dialer userId + role).
        BrandUserResponse api = brandUserFactory.findBySourceUserId(hostBrand.getId(), mapped.getSourceUserId());
        SoftAssert softly = new SoftAssert();
        softly.assertNotNull(api, "mapped source user in GET .../users");
        softly.assertEquals(api.getSourceFullName(), mapped.getSourceFullName(), "source full name");
        softly.assertTrue(api.isMapped(), "row is mapped");
        softly.assertEquals(api.getUserId(), mapped.getDialerUserId(), "dialer userId (API vs seeded)");
        softly.assertEquals(api.getEmail(), mapped.getEmail(), "dialer email");
        softly.assertEquals(api.getRole(), "Agent", "dialer role");
        softly.assertAll();
    }
}
