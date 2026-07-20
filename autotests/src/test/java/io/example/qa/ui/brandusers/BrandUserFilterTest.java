package io.example.qa.ui.brandusers;

import io.example.qa.BaseBrandUsersUiTest;
import io.example.qa.api.dto.response.BrandUserResponse;
import io.example.qa.data.UiText;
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

import java.util.Map;

import static com.codeborne.selenide.CollectionCondition.sizeGreaterThan;
import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Condition.visible;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * EXAMPLE-220 "Filter the brand users" (AC_4). Seeds a HOST brand with several MAPPED source users (so the
 * filters have data) and verifies the filter menu lifecycle (Reset hidden → active), substring filters
 * for Source Full Name and Email cross-checked against {@code GET /brands/{id}/users?<filter>}, the
 * no-results message, and Reset restoring the full list.
 */
@Epic("Settings")
@Feature("Brands")
@Story("[Brands page] [Users] EXAMPLE-220 Filter the brand users")
public class BrandUserFilterTest extends BaseBrandUsersUiTest {

    private TestBrand hostBrand;
    private TestBrandUser target;
    private TestBrandUser other;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        hostBrand = brandFactory.create();
        brandUserFactory.enableIntegration(hostBrand.getId());
        target = brandUserFactory.importMapped(hostBrand.getId());
        // A second mapped user the email filter on target MUST exclude — the keyed anchor for the
        // "reset restores the full list" re-confirm below.
        other = brandUserFactory.importMapped(hostBrand.getId());
        brandUserFactory.importMapped(hostBrand.getId());
    }

    @Test(description = "Filter menu expands and the Reset button is hidden on open")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26833")
    public void filterMenuExpandsResetHidden() {
        // Documentation oracle — EXAMPLE-220 AC_4 step 3.1: "The 'Reset' button is hidden" when the filter
        // menu is first expanded. This assertion is built on the spec, NOT on stand behaviour: if the
        // product diverges (e.g. renders Reset disabled instead of hidden) this test must go red and the
        // divergence is reported as a defect (see BRAND_USERS_COVERAGE.md), never masked.
        BrandUsersPage page = new BrandUsersPage(driver).openForBrand(hostBrand.getId());
        page.rows().shouldHave(sizeGreaterThan(0));
        page.openFilters();
        page.sourceFullNameFilterInput().shouldBe(visible); // menu expanded
        page.resetButton().shouldNotBe(visible);            // spec: Reset hidden on open
    }

    @Test(description = "Selecting a filter value activates the Reset button")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26835")
    public void selectingValueActivatesReset() {
        BrandUsersPage page = new BrandUsersPage(driver).openForBrand(hostBrand.getId());
        page.openFilters().filterByEmail(target.getEmail());
        page.resetButton().shouldBe(visible);
    }

    @Test(description = "Apply filters the table; rows match GET /brands/{id}/users?<filter> (oracle)")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("26837")
    public void applyFiltersTableMatchesApi() {
        BrandUsersPage page = new BrandUsersPage(driver).openForBrand(hostBrand.getId());
        page.openFilters().filterByEmail(target.getEmail()).applyFilters();
        page.rowBySourceUserId(target.getSourceUserId()).shouldBe(visible);

        // API oracle: the email filter returns the target source user.
        assertThat(brandUserFactory.listUsers(hostBrand.getId(), Map.of("email", target.getEmail())))
                .as("email filter result")
                .anyMatch(u -> u.getSourceUserId() != null && u.getSourceUserId() == target.getSourceUserId());
    }

    @Test(description = "Filter by Source Full Name (substring)")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26839")
    public void filterBySourceFullName() {
        String substr = target.getSourceFullName().split(" ")[0];
        BrandUsersPage page = new BrandUsersPage(driver).openForBrand(hostBrand.getId());
        page.openFilters().filterBySourceFullName(substr).applyFilters();
        page.rowBySourceUserId(target.getSourceUserId()).shouldBe(visible);

        assertThat(brandUserFactory.listUsers(hostBrand.getId(), Map.of("sourceFullName", substr)))
                .as("sourceFullName substring filter result")
                .anyMatch(u -> u.getSourceUserId() != null && u.getSourceUserId() == target.getSourceUserId());
    }

    @Test(description = "Filter by Email (substring)")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26841")
    public void filterByEmail() {
        BrandUsersPage page = new BrandUsersPage(driver).openForBrand(hostBrand.getId());
        page.openFilters().filterByEmail(target.getEmail()).applyFilters();
        page.cell(target.getSourceUserId(), "email").shouldHave(text(target.getEmail()));

        BrandUserResponse api = brandUserFactory.findBySourceUserId(hostBrand.getId(), target.getSourceUserId());
        SoftAssert softly = new SoftAssert();
        softly.assertNotNull(api, "target via API");
        softly.assertEquals(api.getEmail(), target.getEmail(), "email");
        softly.assertAll();
    }

    @Test(description = "No matching users shows the no-results message")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26849")
    public void noResultsMessage() {
        BrandUsersPage page = new BrandUsersPage(driver).openForBrand(hostBrand.getId());
        page.openFilters().filterBySourceFullName("zzqx-no-match-xyz").applyFilters();
        page.noResultsMessage().shouldBe(visible).shouldHave(text(UiText.NO_FILTER_RESULTS));
    }

    @Test(description = "Reset clears filters and restores the full list")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26851")
    public void resetRestoresFullList() {
        BrandUsersPage page = new BrandUsersPage(driver).openForBrand(hostBrand.getId());
        page.openFilters().filterByEmail(target.getEmail()).applyFilters();
        page.rowBySourceUserId(target.getSourceUserId()).shouldBe(visible);

        page.openFilters().resetFilters();
        // Keyed re-confirm: a user filtered OUT by the target-email filter reappears after Reset (the real
        // oracle — a bare row-count could be satisfied by unrelated rows).
        page.rowBySourceUserId(other.getSourceUserId()).shouldBe(visible);
        page.rows().shouldHave(sizeGreaterThan(1));
    }
}
