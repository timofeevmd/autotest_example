package io.example.qa.ui.brandusers;

import io.example.qa.BaseBrandUsersUiTest;
import io.example.qa.api.dto.response.BrandUserResponse;
import io.example.qa.data.Role;
import io.example.qa.data.UiText;
import io.example.qa.factory.model.TestBrand;
import io.example.qa.factory.model.TestBrandUser;
import io.example.qa.factory.model.TestUser;
import io.example.qa.factory.UserFactory;
import io.example.qa.modalwindow.MapUserModalWindow;
import io.example.qa.pages.AlertBanner;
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

import static com.codeborne.selenide.Condition.disabled;
import static com.codeborne.selenide.Condition.enabled;
import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Condition.visible;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * EXAMPLE-199 "Map source system users to Dialer users" (AC_2). Seeds a HOST brand, an UNMAPPED
 * source-system user and an unmapped Agent for the read-only form checks; the mutating map tests seed
 * their own fresh source user + Agent so they never interfere. Asserts the form state machine and that
 * a successful map shows the banner and persists via {@code GET /brands/{id}/users} (UI ↔ API oracle).
 */
@Epic("Settings")
@Feature("Brands")
@Story("[Brands page] [Users] EXAMPLE-199 Map source system users to Dialer users")
public class BrandUserMapTest extends BaseBrandUsersUiTest {

    private TestBrand hostBrand;
    private TestBrandUser viewSource;
    private TestUser viewAgent;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        hostBrand = brandFactory.create();
        brandUserFactory.enableIntegration(hostBrand.getId());
        viewSource = brandUserFactory.importUnmapped(hostBrand.getId());
        viewAgent = agentFactory.create(Role.AGENT, UserFactory.uniqueFirstName(), "Agent");
    }

    private static String fullName(TestUser u) {
        return u.getFirstName() + " " + u.getLastName();
    }

    @Test(description = "Map User form opens in the 'not selected' state for an unmapped source user")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("26779")
    public void mapFormOpensNotSelected() {
        MapUserModalWindow modal = new BrandUsersPage(driver)
                .openForBrand(hostBrand.getId())
                .clickMapUser(viewSource.getSourceUserId());
        modal.title().shouldBe(visible);
        // "Not selected" is signalled structurally by the disabled primary (Map) button; the placeholder
        // copy is verified as auxiliary via a waiting Selenide condition (the user list loads async).
        modal.mapButton().shouldBe(disabled);
        modal.detailsPanel().shouldHave(text("Select a Dialer user to see his details"));
    }

    @Test(description = "Map button is inactive until a Dialer user is selected")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26783")
    public void mapInactiveUntilSelected() {
        MapUserModalWindow modal = new BrandUsersPage(driver)
                .openForBrand(hostBrand.getId())
                .clickMapUser(viewSource.getSourceUserId());
        modal.mapButton().shouldBe(disabled);
        modal.search(viewAgent.getFirstName()).selectUser(fullName(viewAgent));
        modal.mapButton().shouldBe(enabled);
    }

    @Test(description = "Selecting a Dialer user reveals its details (User ID / Email / Role)")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26787")
    public void selectShowsDetails() {
        MapUserModalWindow modal = new BrandUsersPage(driver)
                .openForBrand(hostBrand.getId())
                .clickMapUser(viewSource.getSourceUserId());
        modal.search(viewAgent.getFirstName()).selectUser(fullName(viewAgent));
        modal.detailsPanel().shouldHave(text(viewAgent.getEmail())).shouldHave(text("Agent"));
    }

    @Test(description = "Clicking the selected user again reverts to the 'not selected' state")
    @Severity(SeverityLevel.MINOR)
    @AllureId("26789")
    public void deselectReverts() {
        MapUserModalWindow modal = new BrandUsersPage(driver)
                .openForBrand(hostBrand.getId())
                .clickMapUser(viewSource.getSourceUserId());
        modal.search(viewAgent.getFirstName()).selectUser(fullName(viewAgent));
        modal.mapButton().shouldBe(enabled);
        modal.deselectUser(fullName(viewAgent));
        // Reverted to "not selected" — primary button disabled again (structural signal).
        modal.mapButton().shouldBe(disabled);
    }

    @Test(description = "Mapping succeeds — success banner, forms close, mapping persisted (API oracle)")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("26791")
    public void mapSucceeds() {
        TestBrandUser source = brandUserFactory.importUnmapped(hostBrand.getId());
        TestUser agent = agentFactory.create(Role.AGENT, UserFactory.uniqueFirstName(), "Agent");

        MapUserModalWindow modal = new BrandUsersPage(driver)
                .openForBrand(hostBrand.getId())
                .clickMapUser(source.getSourceUserId());
        modal.search(agent.getFirstName()).selectUser(fullName(agent));
        modal.clickMap();

        new AlertBanner(driver).shouldShowSuccess(UiText.BRAND_USER_MAPPED);

        // API oracle: the source user is now mapped to that Agent.
        BrandUserResponse api = brandUserFactory.findBySourceUserId(hostBrand.getId(), source.getSourceUserId());
        SoftAssert softly = new SoftAssert();
        softly.assertNotNull(api, "source user after map");
        softly.assertTrue(api.isMapped(), "now mapped");
        softly.assertEquals((Object) api.getUserId(), agent.getUserId(), "dialer userId == selected agent");
        softly.assertAll();
    }

    @Test(description = "A mapped Dialer user is removed from the search-unmapped results (API oracle)")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26805")
    public void mappedRemovedFromSearchUnmapped() {
        TestBrandUser source = brandUserFactory.importUnmapped(hostBrand.getId());
        TestUser agent = agentFactory.create(Role.AGENT, UserFactory.uniqueFirstName(), "Agent");

        // Before: the Agent is available to map.
        assertThat(brandUserFactory.searchUnmapped(hostBrand.getId(), agent.getFirstName()))
                .as("agent available before map")
                .anyMatch(a -> a.getId() != null && a.getId() == agent.getUserId());

        new BrandUsersPage(driver)
                .openForBrand(hostBrand.getId())
                .clickMapUser(source.getSourceUserId())
                .search(agent.getFirstName())
                .selectUser(fullName(agent))
                .clickMap();
        new AlertBanner(driver).shouldShowSuccess(UiText.BRAND_USER_MAPPED);

        // After: the now-mapped Agent is excluded from search-unmapped.
        assertThat(brandUserFactory.searchUnmapped(hostBrand.getId(), agent.getFirstName()))
                .as("agent excluded after map")
                .noneMatch(a -> a.getId() != null && a.getId() == agent.getUserId());
    }
}
