package io.example.qa.pages;

import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.SelenideElement;
import io.example.qa.core.BasePage;
import io.example.qa.modalwindow.BrandFormModalWindow;
import io.example.qa.modalwindow.DeleteBrandModalWindow;
import io.qameta.allure.Step;
import org.openqa.selenium.support.FindBy;

import java.util.NoSuchElementException;

import static com.codeborne.selenide.CollectionCondition.sizeGreaterThan;
import static com.codeborne.selenide.Condition.visible;
import static com.codeborne.selenide.Selectors.byXpath;

/**
 * Settings → Brands page of app (EXAMPLE-111 / 112 / 125 / 219). Renders the page sub-header
 * ("Brands" title + "Add Brand" button) and the list of brands as clickable cards. Per the front-end
 * source (the app UI) each card is
 * {@code <a href="/example/{id}"><Paper><Typography subtitle1>{name}</Typography><Box><IconButton/>(Edit)
 * <IconButton/>(Delete)</Box></Paper></a>}.
 * <p>
 * Modelled as a table/list COMPONENT (mirroring a table-component pattern):
 * the card collection is located purely by STRUCTURE (relative XPath on attributes/classes — never text,
 * never DOM-tree indices), and a specific card is resolved in CODE by EXTRACTING its name-label text and
 * comparing — the name never enters a selector. A card's OWN Edit / Delete button is selected via a
 * collection terminal ({@code .first()} / {@code .last()}),
 * not a positional {@code button[1]} predicate, so a card that renders without a button can never shift
 * another card's buttons. See references/xpath-locators-cheatsheet.md.
 */
public class BrandsPage extends BasePage<BrandsPage> {

    // Relative, attribute-anchored descenders from a located card (the sanctioned row-anchored exception).
    // The brand-name label — text is EXTRACTED here for matching/verification, never put into a selector.
    private static final String CARD_NAME =
            ".//*[contains(concat(' ',normalize-space(@class),' '),' MuiTypography-subtitle1 ')]";
    // The card's icon buttons (Edit then Delete); a specific one is taken by collection terminal in code.
    private static final String BUTTONS_IN_CARD = ".//button";

    // --- sidebar navigation: Settings (expandable) → Brands link ---
    @FindBy(xpath = "//div[contains(@class,'MuiListItemButton-root')][.//span[normalize-space()='Settings']]")
    private SelenideElement settingsNavToggle;

    @FindBy(xpath = "//a[@href='/example']")
    private SelenideElement brandsNavLink;

    // --- page sub-header ---
    @FindBy(xpath = "//h4[normalize-space()='Brands']")
    private SelenideElement pageTitle;

    @FindBy(xpath = "//button[normalize-space()='Add Brand']")
    private SelenideElement addBrandButton;

    @FindBy(xpath = "//*[contains(normalize-space(),'No brands have been created yet')]")
    private SelenideElement emptyStateMessage;

    // --- list of brand cards (anchor = the /example/{id} link; its subtitle1 label = the brand name) ---
    @FindBy(xpath = "//a[contains(@href,'/example/')]")
    private ElementsCollection brandCards;

    public BrandsPage(SelenideDriver driver) {
        super(driver);
    }

    // --- exposed elements (assertions live in the test) ---

    public SelenideElement title() {
        return pageTitle;
    }

    public SelenideElement addBrandButton() {
        return addBrandButton;
    }

    public SelenideElement emptyState() {
        return emptyStateMessage;
    }

    public ElementsCollection cards() {
        return brandCards;
    }

    /**
     * The card (anchor) whose EXTRACTED name label equals {@code name}, resolved by iterating the
     * structural card collection and comparing text in code (the table-component pattern). The name
     * never enters a locator. Throws if no card on the current page carries that name.
     */
    public SelenideElement cardByName(String name) {
        brandCards.shouldHave(sizeGreaterThan(0));
        for (SelenideElement card : brandCards) {
            if (name.equals(card.$(byXpath(CARD_NAME)).text().trim())) {
                return card;
            }
        }
        throw new NoSuchElementException("Brand card with name=" + name);
    }

    /**
     * Whether a card with {@code name} is currently rendered — the no-throw variant used for absence
     * assertions (the UI half of a delete oracle; the API check is primary). Reads the same extracted
     * name labels; no text ever enters a selector.
     */
    public boolean isCardPresent(String name) {
        for (SelenideElement card : brandCards) {
            if (name.equals(card.$(byXpath(CARD_NAME)).text().trim())) {
                return true;
            }
        }
        return false;
    }

    public String firstCardName() {
        return brandCards.shouldHave(sizeGreaterThan(0)).first()
                .$(byXpath(CARD_NAME)).shouldBe(visible).text().trim();
    }

    // --- atomic navigation actions ---

    @Step("Open the Settings menu in the sidebar")
    public BrandsPage clickSettingsMenu() {
        settingsNavToggle.shouldBe(visible).click();
        return this;
    }

    @Step("Open the Brands link in the sidebar")
    public BrandsPage clickBrandsNavLink() {
        brandsNavLink.shouldBe(visible).click();
        return this;
    }

    @Step("Open the Brands page directly by URL")
    public BrandsPage openByUrl() {
        // Request the max page size; NOTE the api clamps perPage to 50 for /example (verified on
        // pre-prod: pageInfo.perPage stays 50 for any larger request), so a brand is only guaranteed on
        // page 1 when the stand holds <= 50 brands. Tests rely on factory cleanup keeping the stand small;
        // accumulated test brands must be purged out-of-band (the FE list has no search box).
        driver.open("/example?perPage=100");
        return this;
    }

    // --- atomic actions on the sub-header / cards ---

    @Step("Click Add Brand")
    public BrandFormModalWindow clickAddBrand() {
        addBrandButton.shouldBe(visible).click();
        return new BrandFormModalWindow(driver);
    }

    @Step("Click Edit on the brand {name}")
    public BrandFormModalWindow clickEditByName(String name) {
        // Edit is the FIRST icon button of the card (collection terminal, not a positional index).
        // Centre it first: the sticky Pagination footer overlaps cards near the end of a long list, so a
        // raw click is intercepted unless the button is scrolled clear of the footer.
        cardByName(name).$$(byXpath(BUTTONS_IN_CARD)).first()
                .scrollIntoView("{block: \"center\"}").shouldBe(visible).click();
        return new BrandFormModalWindow(driver);
    }

    @Step("Click Delete on the brand {name}")
    public DeleteBrandModalWindow clickDeleteByName(String name) {
        // Delete is the LAST icon button of the card (collection terminal, not a positional index).
        cardByName(name).$$(byXpath(BUTTONS_IN_CARD)).last()
                .scrollIntoView("{block: \"center\"}").shouldBe(visible).click();
        return new DeleteBrandModalWindow(driver);
    }
}
