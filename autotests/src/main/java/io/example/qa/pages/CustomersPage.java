package io.example.qa.pages;

import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.SelenideElement;
import io.example.qa.core.BasePage;
import org.openqa.selenium.support.FindBy;

/**
 * Customers list page of app (route /example — the post-login landing reached via the
 * index-route redirect). Renders the "Customers" page title and a paginated MUI data table.
 * <p>
 * This Page Object only OWNS the locators ({@code @FindBy}) and exposes the relevant elements;
 * the assertions about page state live explicitly in the test, not here.
 */
public class CustomersPage extends BasePage<CustomersPage> {

    /** Page heading rendered by {@code <PageName name="Customers"/>} → MUI Typography h4. */
    @FindBy(xpath = "//h4[normalize-space()='Customers']")
    private SelenideElement pageTitle;

    /** The customers data table (MUI {@code <table>}). */
    @FindBy(xpath = "//table")
    private SelenideElement table;

    /** Data rows currently rendered in the table body. */
    @FindBy(xpath = "//table//tbody/tr")
    private ElementsCollection rows;

    public CustomersPage(SelenideDriver driver) {
        super(driver);
    }

    public SelenideElement title() {
        return pageTitle;
    }

    public SelenideElement table() {
        return table;
    }

    public ElementsCollection rows() {
        return rows;
    }
}
