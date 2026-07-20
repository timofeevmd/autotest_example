package io.example.qa.ui.webhooks;

import io.example.qa.BaseWebhooksUiTest;
import io.example.qa.factory.WebhookFactory;
import io.example.qa.factory.model.TestBrand;
import io.example.qa.modalwindow.WebhookFormModalWindow;
import io.example.qa.pages.BrandWebhooksPage;
import io.qameta.allure.Allure;
import io.qameta.allure.AllureId;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import static com.codeborne.selenide.Condition.disabled;
import static com.codeborne.selenide.Condition.exist;
import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Condition.visible;

/**
 * EXAMPLE-347 — field-level validation of the webhook Name and URL inputs. Messages are asserted verbatim
 * against the app Zod schema {@code webhookFormSchema} (the source of truth), not the story
 * copy. No webhook is ever submitted, so only a host brand is seeded and nothing needs cleanup beyond it.
 * <p>
 * The webhook name shares the brand-name rule set (1–16 chars, Latin + digits + space/-/_, no two
 * consecutive identical specials); the URL must be a valid {@code http(s)} URL.
 */
@Epic("Settings")
@Feature("Brands")
@Story("[Webhooks] EXAMPLE-347 US_2 Create a webhook")
public class WebhookValidationTest extends BaseWebhooksUiTest {

    private static final String CHARSET_MSG =
            "The name can include Latin letters, numbers, space, a hyphen (-) or an underscore(_)";
    private static final String CONSECUTIVE_MSG =
            "The webhook name must not contain two consecutive identical special characters";

    private TestBrand hostBrand;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        hostBrand = brandFactory.create();
    }

    private WebhookFormModalWindow openCreateForm() {
        return new BrandWebhooksPage(driver).openForBrand(hostBrand.getId()).clickAddWebhook();
    }

    @DataProvider(name = "invalidNames")
    public static Object[][] invalidNames() {
        return new Object[][]{
                {"a".repeat(17), "Too long"},          // over max (16)
                {"Hook@1", CHARSET_MSG},                // forbidden character '@'
                {"Кир", CHARSET_MSG},                   // non-Latin letters
                {"ab--cd", CONSECUTIVE_MSG},            // two consecutive hyphens
                {"ab__cd", CONSECUTIVE_MSG},            // two consecutive underscores
        };
    }

    @Test(dataProvider = "invalidNames",
            description = "Create form rejects an invalid webhook name with the exact message")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("26587")
    public void invalidNameRejected(String value, String expectedMessage) {
        Allure.parameter("name", value);
        Allure.parameter("expected", expectedMessage);

        WebhookFormModalWindow form = openCreateForm().setName(value);

        form.nameError().shouldBe(visible).shouldHave(text(expectedMessage));
        form.createButton().shouldBe(disabled);
    }

    @DataProvider(name = "validNames")
    public static Object[][] validNames() {
        return new Object[][]{
                {"a"},               // min-length boundary (1)
                {"a".repeat(16)},    // max-length boundary (16)
                {"ab-c_d e"},        // allowed specials, none consecutive
        };
    }

    @Test(dataProvider = "validNames",
            description = "Create form accepts a valid webhook name (no name error)")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26588")
    public void validNameAccepted(String value) {
        Allure.parameter("name", value);

        WebhookFormModalWindow form = openCreateForm().setName(value);

        form.nameError().shouldNot(exist);
    }

    @Test(description = "Emptied mandatory webhook name is flagged")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26589")
    public void emptyNameMandatory() {
        WebhookFormModalWindow form = openCreateForm().setName("a").clearName();

        form.nameError().shouldBe(visible).shouldHave(text("The field is mandatory"));
        form.createButton().shouldBe(disabled);
    }

    @Test(description = "Create form rejects an invalid URL with the exact message")
    @Severity(SeverityLevel.CRITICAL)
    @AllureId("26590")
    public void invalidUrlRejected() {
        // A valid name isolates the URL error. "http://nodot" passes zod's .url() but fails the
        // webhook URL regex (no domain dot/TLD) → the webhook-specific "Please enter a valid URL".
        WebhookFormModalWindow form = openCreateForm()
                .setName(WebhookFactory.uniqueName())
                .setUrl("http://nodot");

        form.urlError().shouldBe(visible).shouldHave(text("Please enter a valid URL"));
    }
}
