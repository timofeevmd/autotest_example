package io.example.qa.ui.brands;

import io.example.qa.BaseBrandsUiTest;
import io.example.qa.data.Role;
import io.example.qa.factory.model.TestUser;
import io.example.qa.pages.BrandsPage;
import io.qameta.allure.AllureId;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import org.testng.annotations.Test;

import static com.codeborne.selenide.Condition.exist;
import static com.codeborne.selenide.WebDriverConditions.urlContaining;

/**
 * EXAMPLE-111 US_1 — role restriction on the Brands page (AC_1: "has the Admin role"). Its session logs
 * in as a UNIQUE Agent, so it runs safely in parallel with the Admin classes. The /brands route is
 * guarded by the AccessSettings permission; an Agent is redirected to /access-denied.
 */
@Epic("Settings")
@Feature("Brands")
@Story("[Brands page] EXAMPLE-111 Get all brands")
public class BrandAccessTest extends BaseBrandsUiTest {

    /** This class's Chrome session authenticates as a unique Agent. */
    @Override
    protected TestUser createSessionUser() {
        return sessionFactory.create(Role.AGENT);
    }

    @Test(description = "Non-admin (Agent) cannot access the Brands page")
    @Severity(SeverityLevel.BLOCKER)
    @AllureId("26402")
    public void agentCannotAccessBrandsPage() {
        BrandsPage brands = new BrandsPage(driver).openByUrl();

        // === Assert: access is denied — the Agent is redirected to /access-denied ===
        driver.webdriver().shouldHave(urlContaining("/access-denied"));
        brands.title().shouldNot(exist);
    }
}
