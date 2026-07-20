package io.example.qa.pages;

import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.SelenideElement;
import io.example.qa.core.BasePage;
import org.openqa.selenium.support.FindBy;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;

import static com.codeborne.selenide.Condition.visible;

/**
 * The Leads LIST page of app at {@code /example} (EXAMPLE-2044). A MUI {@code <table>} whose body rows
 * each carry a {@code leadName} cell ({@code data-column="leadName"}) containing the lead-name link
 * {@code <a href="/example/{...}">name</a>}; clicking it opens that lead's profile. The list is populated
 * by {@code GET /example/example-view} (paginated) and is scoped to the caller — an Agent sees only the
 * leads assigned to them.
 *
 * <p>Locating follows the sanctioned table pattern: the {@code leadName} cells are a {@code @FindBy}
 * collection anchored on {@code @data-column} (structure/attribute only, no text, no index); a specific
 * lead's row is resolved by comparing the cell's EXTRACTED text to the known full name IN CODE, and the
 * row's link is reached with a relative descent constant ({@link #LINK_IN_CELL}). The link's {@code href}
 * id is intentionally NOT used as the key (the list id differs from the profile path id).
 */
public class LeadsListPage extends BasePage<LeadsListPage> {

    /** Relative descent from a {@code leadName} cell to its lead-name link (row-anchored action). */
    private static final String LINK_IN_CELL = ".//a[@href]";

    @FindBy(xpath = "//table")
    private SelenideElement table;

    @FindBy(xpath = "//table//tbody/tr")
    private ElementsCollection rows;

    /** Every row's lead-name cell (stable {@code data-column} anchor). */
    @FindBy(xpath = "//td[@data-column='leadName']")
    private ElementsCollection nameCells;

    public LeadsListPage(SelenideDriver driver) {
        super(driver);
    }

    /** Navigate to the Leads list route. */
    public LeadsListPage open() {
        driver.open("/example");
        return this;
    }

    /** Wait until the leads table is rendered. */
    public LeadsListPage awaitLoaded() {
        table.shouldBe(visible);
        return this;
    }

    /** Extracted full names currently shown in the {@code leadName} column. */
    public List<String> leadNames() {
        List<String> out = new ArrayList<>();
        for (SelenideElement c : nameCells) {
            out.add(c.text().trim());
        }
        return out;
    }

    /** Polls briefly (the list loads async via leads-view) until a row with {@code fullName} appears. */
    public boolean showsLead(String fullName) {
        for (int attempt = 0; attempt < 16; attempt++) {
            if (leadNames().contains(fullName)) {
                return true;
            }
            sleepQuietly(500);
        }
        return false;
    }

    /** Click the name link of the row whose lead name equals {@code fullName}; returns its profile page. */
    public LeadProfilePage openLeadNamed(String fullName) {
        for (int attempt = 0; attempt < 16 && !leadNames().contains(fullName); attempt++) {
            sleepQuietly(500);
        }
        for (SelenideElement c : nameCells) {
            if (fullName.equals(c.text().trim())) {
                c.$x(LINK_IN_CELL).shouldBe(visible).click();
                return new LeadProfilePage(driver);
            }
        }
        throw new NoSuchElementException("No Leads-list row with lead name: " + fullName);
    }

    /** Number of data rows currently rendered. */
    public int rowCount() {
        return rows.size();
    }

    private static void sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }
}
