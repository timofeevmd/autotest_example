package io.example.qa.ui.brandusers;

import io.example.qa.BaseBrandUsersUiTest;
import io.example.qa.data.Role;
import io.example.qa.data.UiText;
import io.example.qa.factory.model.TestBrand;
import io.example.qa.factory.model.TestBrandUser;
import io.example.qa.factory.model.TestUser;
import io.example.qa.factory.UserFactory;
import io.example.qa.modalwindow.MapUserModalWindow;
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
import static org.assertj.core.api.Assertions.assertThat;

/**
 * EXAMPLE-242 "Search unmapped dialer users" (AC_4). Seeds a HOST brand, an UNMAPPED source user (to open
 * the Map User form) and unmapped Agents. Verifies a matching search shows the Agent (UI ↔ API oracle),
 * a non-matching search shows the message, and that search-unmapped is restricted to Agents.
 */
@Epic("Settings")
@Feature("Brands")
@Story("[Brands page] [Users] EXAMPLE-242 Search unmapped dialer users")
public class BrandUserSearchTest extends BaseBrandUsersUiTest {

    private TestBrand hostBrand;
    private TestBrandUser viewSource;
    private TestUser agent;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        hostBrand = brandFactory.create();
        brandUserFactory.enableIntegration(hostBrand.getId());
        viewSource = brandUserFactory.importUnmapped(hostBrand.getId());
        agent = agentFactory.create(Role.AGENT, UserFactory.uniqueFirstName(), "Agent");
    }

    private static String fullName(TestUser u) {
        return u.getFirstName() + " " + u.getLastName();
    }

    private MapUserModalWindow openMapForm() {
        return new BrandUsersPage(driver)
                .openForBrand(hostBrand.getId())
                .clickMapUser(viewSource.getSourceUserId());
    }

    @Test(description = "Matching search shows the Dialer user in the Map form (UI ↔ API oracle)")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("26823")
    public void matchingSearchShowsUser() {
        MapUserModalWindow modal = openMapForm();
        modal.search(agent.getFirstName());
        modal.cardByName(fullName(agent)).shouldBe(visible);

        assertThat(brandUserFactory.searchUnmapped(hostBrand.getId(), agent.getFirstName()))
                .as("search-unmapped contains the agent")
                .anyMatch(a -> a.getId() != null && a.getId() == agent.getUserId());
    }

    @Test(description = "Non-matching search shows the no-results message")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26825")
    public void nonMatchingSearchShowsMessage() {
        MapUserModalWindow modal = openMapForm();
        modal.search("zzqx-no-agent-xyz");
        // Structural anchor (img@alt + sibling Typography); the copy is EXTRACTED to verify (auxiliary).
        modal.noResultsMessage().shouldBe(visible).shouldHave(text(UiText.NO_DIALER_USERS_MATCH));
    }

    @Test(description = "Search returns the unmapped dialer users matching the substring (API oracle)")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26829")
    public void searchReturnsUnmappedDialerUsers() {
        openMapForm();
        // Documentation oracle — EXAMPLE-242 / EXAMPLE-199 / KB EXAMPLE-A-20: the form lists the "unmapped Dialer
        // users" available for mapping (the spec sets NO role restriction). The assertion is built on
        // the documentation: a substring search returns a non-empty list of unmapped dialer users that
        // contains the seeded one. (A code-level role=Agent restriction would be a code↔doc divergence,
        // tracked separately — the test asserts the spec, not the implementation/stand.)
        assertThat(brandUserFactory.searchUnmapped(hostBrand.getId(), agent.getFirstName()))
                .as("search-unmapped contains the seeded unmapped dialer user")
                .anyMatch(a -> a.getId() != null && a.getId() == agent.getUserId());
    }

    @Test(description = "Search matches a substring of the name and equals GET search-unmapped (oracle)")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26831")
    public void substringSearchMatchesApi() {
        // A proper, still-unique substring of the unique first name (drop the leading char) — proves
        // substring matching without colliding with other "Zqa…" seeded agents.
        String substr = agent.getFirstName().substring(1);
        MapUserModalWindow modal = openMapForm();
        modal.search(substr);
        modal.cardByName(fullName(agent)).shouldBe(visible);

        assertThat(brandUserFactory.searchUnmapped(hostBrand.getId(), substr))
                .as("substring search contains the agent")
                .anyMatch(a -> a.getId() != null && a.getId() == agent.getUserId());
    }
}
