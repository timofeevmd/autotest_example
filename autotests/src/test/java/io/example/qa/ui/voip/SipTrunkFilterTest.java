package io.example.qa.ui.voip;

import io.example.qa.BaseSipTrunkUiTest;
import io.example.qa.factory.SipTrunkFactory;
import io.example.qa.factory.model.TestBrand;
import io.example.qa.factory.model.TestSipTrunk;
import io.example.qa.pages.BrandSipTrunksPage;
import io.qameta.allure.AllureId;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import static com.codeborne.selenide.CollectionCondition.size;
import static com.codeborne.selenide.Condition.exist;
import static com.codeborne.selenide.Condition.visible;

/**
 * EXAMPLE-285 "[VoIP Settings] SIP Trunk management. Filter SIP Trunk". One Chrome session per class; the
 * base provisions the unique session Admin, this class seeds a HOST brand with exactly ONE trunk so
 * filter assertions are unambiguous (each test re-navigates, clearing the URL filter state). Central
 * cleanup / retain-on-bug.
 */
@Epic("Settings")
@Feature("Brands")
@Story("[VoIP] EXAMPLE-285 SIP Trunk management. Filter SIP Trunk")
public class SipTrunkFilterTest extends BaseSipTrunkUiTest {

    private TestBrand hostBrand;
    private TestSipTrunk filterTrunk;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        hostBrand = brandFactory.create();
        filterTrunk = sipTrunkFactory.createGlobal(hostBrand.getId(), true);
    }

    @Test(description = "Filtering by trunk name shows the matching row")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("26652")
    public void filterByNameShowsMatch() {
        BrandSipTrunksPage trunks = new BrandSipTrunksPage(driver).openForBrand(hostBrand.getId())
                .openFilters()
                .filterByName(filterTrunk.getName())
                .applyFilters();

        trunks.rowByName(filterTrunk.getName()).shouldBe(visible);
        trunks.rows().shouldHave(size(1));
    }

    @Test(description = "Filtering by a non-matching value shows no rows")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26653")
    public void filterNoResults() {
        BrandSipTrunksPage trunks = new BrandSipTrunksPage(driver).openForBrand(hostBrand.getId())
                .openFilters()
                .filterByName("nomatch" + SipTrunkFactory.uniqueName())
                .applyFilters();

        trunks.rowByName(filterTrunk.getName()).shouldNot(exist);
    }

    @Test(description = "Reset clears the filter and restores the list")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26654")
    public void resetRestoresList() {
        BrandSipTrunksPage trunks = new BrandSipTrunksPage(driver).openForBrand(hostBrand.getId())
                .openFilters()
                .filterByName("nomatch" + SipTrunkFactory.uniqueName())
                .applyFilters();
        trunks.rowByName(filterTrunk.getName()).shouldNot(exist);

        trunks.resetFilters();

        trunks.rowByName(filterTrunk.getName()).shouldBe(visible);
    }
}
