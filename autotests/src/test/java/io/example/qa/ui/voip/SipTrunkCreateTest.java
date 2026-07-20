package io.example.qa.ui.voip;

import io.example.qa.BaseSipTrunkUiTest;
import io.example.qa.api.dto.response.SipTrunkResponse;
import io.example.qa.data.UiText;
import io.example.qa.factory.SipTrunkFactory;
import io.example.qa.factory.model.TestBrand;
import io.example.qa.factory.model.TestSipTrunk;
import io.example.qa.pages.BrandSipTrunksPage;
import io.example.qa.pages.SipTrunkFormPage;
import io.example.qa.pages.AlertBanner;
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

import static com.codeborne.selenide.Condition.disabled;
import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Condition.visible;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * EXAMPLE-930 "[VoIP Settings] SIP Trunk management. Create SIP Trunk". One Chrome session per class; the
 * base provisions the unique session Admin, this class seeds a HOST brand and one EXISTING trunk (its
 * name collides with the duplicate-rejection test). Trunks use the real SIP provider connection and
 * NO prefix; the country-specific test binds a UK number in a real format. UI-created trunks are
 * removed when the host brand is deleted on a green run (cascade); data retained on failure.
 */
@Epic("Settings")
@Feature("Brands")
@Story("[VoIP] EXAMPLE-930 SIP Trunk management. Create SIP Trunk")
public class SipTrunkCreateTest extends BaseSipTrunkUiTest {

    private TestBrand hostBrand;
    private TestSipTrunk existing;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        hostBrand = brandFactory.create();
        existing = sipTrunkFactory.createGlobal(hostBrand.getId(), true);
    }

    @Test(description = "Admin creates a global SIP trunk (happy path, no prefix) — trunk matches GET .../sip")
    @Severity(SeverityLevel.BLOCKER)
    @AllureId("26637")
    public void createGlobalSipTrunk() {
        String name = SipTrunkFactory.uniqueName();

        BrandSipTrunksPage page = new BrandSipTrunksPage(driver);
        SipTrunkFormPage form = page.openCreateForm(hostBrand.getId())
                .setName(name)
                .setUri(SipTrunkFactory.SIP_URI)
                .enableGlobal();
        form.clickAddPhone().setPhone(SipTrunkFactory.gbPhone()).clickAdd();
        // (Add closes the phone dialog; re-acquire the form to submit)
        new SipTrunkFormPage(driver).clickCreate().confirmCreate();

        new AlertBanner(driver).shouldShowSuccess(UiText.SIP_TRUNK_CREATED);
        SipTrunkResponse api = sipTrunkFactory.fetchByName(hostBrand.getId(), name);
        SoftAssert softly = new SoftAssert();
        softly.assertNotNull(api, "created trunk from GET .../sip?name");
        softly.assertEquals(api.getName(), name, "created trunk name");
        softly.assertEquals(api.getUri(), SipTrunkFactory.SIP_URI, "created trunk uri (SIP)");
        softly.assertTrue(api.isGlobal(), "created trunk is global");
        softly.assertAll();
    }

    @Test(description = "Admin creates a country-specific SIP trunk (UK, country-format number, no prefix)")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("26638")
    public void createCountrySpecificTrunk() {
        String name = SipTrunkFactory.uniqueName();

        BrandSipTrunksPage page = new BrandSipTrunksPage(driver);
        SipTrunkFormPage form = page.openCreateForm(hostBrand.getId())
                .setName(name)
                .setUri(SipTrunkFactory.SIP_URI)
                .selectUnitedKingdom();
        form.clickAddPhone().setPhone(SipTrunkFactory.gbPhone()).clickAdd();
        new SipTrunkFormPage(driver).clickCreate().confirmCreate();

        new AlertBanner(driver).shouldShowSuccess(UiText.SIP_TRUNK_CREATED);
        SipTrunkResponse api = sipTrunkFactory.fetchByName(hostBrand.getId(), name);
        SoftAssert softly = new SoftAssert();
        softly.assertNotNull(api, "created country-specific trunk");
        softly.assertEquals(api.getName(), name, "created trunk name");
        softly.assertFalse(api.isGlobal(), "country-specific trunk is NOT global");
        softly.assertAll();
        assertThat(sipTrunkFactory.countryNames(hostBrand.getId(), name))
                .as("the selected country is bound to the trunk")
                .containsExactly("United Kingdom");
    }

    @Test(description = "Admin creates a SIP trunk for multiple countries — both persist (GET .../sip)")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("26688")
    public void createMultiCountryTrunk() {
        String name = SipTrunkFactory.uniqueName();

        BrandSipTrunksPage page = new BrandSipTrunksPage(driver);
        SipTrunkFormPage form = page.openCreateForm(hostBrand.getId())
                .setName(name)
                .setUri(SipTrunkFactory.SIP_URI)
                .selectCountries("United Kingdom", "Germany");   // non-global, two countries
        // Each selected country needs at least one matching-dial-code number (FE per-country rule).
        form.clickAddPhone().setPhone(SipTrunkFactory.gbPhone()).clickAdd();
        new SipTrunkFormPage(driver).clickAddPhone().setPhone(SipTrunkFactory.dePhone()).clickAdd();
        new SipTrunkFormPage(driver).clickCreate().confirmCreate();

        // === Assert: success banner; the persisted trunk is non-global and bound to BOTH countries ===
        new AlertBanner(driver).shouldShowSuccess(UiText.SIP_TRUNK_CREATED);
        SipTrunkResponse api = sipTrunkFactory.fetchByName(hostBrand.getId(), name);
        SoftAssert softly = new SoftAssert();
        softly.assertNotNull(api, "created multi-country trunk from GET .../sip?name");
        softly.assertEquals(api.getName(), name, "created trunk name");
        softly.assertFalse(api.isGlobal(), "multi-country trunk is NOT global");
        softly.assertAll();
        List<String> countries = sipTrunkFactory.countryNames(hostBrand.getId(), name);
        assertThat(countries).as("both selected countries persisted")
                .contains("United Kingdom", "Germany");
    }

    @Test(description = "Create is disabled until the SIP trunk form is valid (empty form)")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26639")
    public void createDisabledOnEmptyForm() {
        SipTrunkFormPage form = new BrandSipTrunksPage(driver).openCreateForm(hostBrand.getId());

        form.createButton().shouldBe(disabled);
    }

    @Test(description = "Duplicate trunk name is rejected inline — 'already exists'")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("26640")
    public void duplicateNameRejected() {
        BrandSipTrunksPage page = new BrandSipTrunksPage(driver);
        SipTrunkFormPage form = page.openCreateForm(hostBrand.getId())
                .setName(existing.getName())
                .setUri(SipTrunkFactory.SIP_URI)
                .enableGlobal();
        form.clickAddPhone().setPhone(SipTrunkFactory.gbPhone()).clickAdd();
        new SipTrunkFormPage(driver).clickCreate().confirmCreate();

        // The confirmation closes and the still-open form shows the inline conflict on the name field.
        SipTrunkFormPage open = new SipTrunkFormPage(driver);
        open.nameError().shouldBe(visible).shouldHave(text(UiText.NAME_ALREADY_EXISTS));
        open.title().shouldBe(visible);
    }

    @Test(description = "Cancel on the create form creates no trunk")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26641")
    public void cancelCreatesNothing() {
        String name = SipTrunkFactory.uniqueName();

        BrandSipTrunksPage page = new BrandSipTrunksPage(driver);
        SipTrunkFormPage form = page.openCreateForm(hostBrand.getId())
                .setName(name)
                .setUri(SipTrunkFactory.SIP_URI)
                .enableGlobal();
        form.clickAddPhone().setPhone(SipTrunkFactory.gbPhone()).clickAdd();
        new SipTrunkFormPage(driver).clickCancel();

        SoftAssert softly = new SoftAssert();
        softly.assertNull(sipTrunkFactory.fetchByName(hostBrand.getId(), name),
                "no trunk created after Cancel");
        softly.assertAll();
    }
}
