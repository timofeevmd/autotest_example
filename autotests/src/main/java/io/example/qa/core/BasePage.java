package io.example.qa.core;

import com.codeborne.selenide.SelenideDriver;

/**
 * Architectural core of the framework: EVERY screen is a Page Object that extends this class.
 * <p>
 * Hard rules enforced project-wide:
 * <ul>
 *   <li>One {@link SelenideDriver} instance is created per test and passed down the whole chain —
 *       Page Objects never reach for a global/static driver.</li>
 *   <li>Locators are declared <b>only</b> as {@code @FindBy} annotations on {@code SelenideElement}
 *       fields. There is NEVER a top-level element-lookup call ({@code $x}, {@code $}, {@code find})
 *       in a method or field initializer — PageFactory wires the fields to this driver.<br>
 *       <b>One sanctioned exception — row-anchored actions:</b> a per-row/per-card action MAY descend
 *       from an element already located by a {@code @FindBy} field, using a RELATIVE selector that is
 *       declared once as a {@code private static final String} constant (e.g.
 *       {@code rowByName(n).closest("tr").$(byXpath(EDIT_BTN_IN_ROW))}). This is required to bind a
 *       row's name cell to that SAME row's buttons, and is strictly preferred over two lockstep-indexed
 *       parallel {@code @FindBy} collections (which silently misalign the day a row renders without an
 *       action). Never use this exception to inline an ad-hoc absolute locator.</li>
 *   <li>Page Object methods express business actions and return the next Page Object (chain),
 *       handing on the same {@code driver}.</li>
 *   <li>Composition over inheritance: a page <em>contains</em> components (tables, modals).</li>
 * </ul>
 *
 * @param <T> the concrete page type, enabling typed fluent chains via {@link #self()}.
 */
public abstract class BasePage<T extends BasePage<T>> {

    protected final SelenideDriver driver;

    protected BasePage(SelenideDriver driver) {
        this.driver = driver;
        // Bind this page's @FindBy SelenideElement fields to the single injected driver.
        driver.page(this);
    }

    @SuppressWarnings("unchecked")
    protected T self() {
        return (T) this;
    }
}
