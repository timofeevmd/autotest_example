package io.example.qa.core;

import com.codeborne.selenide.SelenideDriver;

/**
 * Semantic base for a <b>modal / dialog component</b> — a piece of UI rendered ON TOP of a page
 * (an MUI {@code Paper} in a portal), not a navigable screen in its own right.
 * <p>
 * Per the architecture documented on {@link BasePage}, a page <em>contains</em> components such as
 * tables and modals. Modals therefore get their own type so they are never modelled — or named — as
 * pages. The app source itself names these components {@code UserProfileDialog},
 * {@code ChangePasswordDialog}, {@code AddUserDialog}; the Page Objects mirror that vocabulary.
 * <p>
 * A modal reuses the exact same locator and driver-injection rules as {@link BasePage}:
 * one injected {@link SelenideDriver}, {@code @FindBy} fields only, one unique action per method.
 *
 * @param <T> the concrete modal type, enabling typed fluent chains.
 */
public abstract class BaseModal<T extends BaseModal<T>> extends BasePage<T> {

    protected BaseModal(SelenideDriver driver) {
        super(driver);
    }
}
