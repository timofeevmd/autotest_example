package io.example.qa.core;

import com.codeborne.selenide.SelenideDriver;

/**
 * Implemented by every UI test base class so the failure listener can reach the active
 * {@link SelenideDriver} for an on-failure screenshot, regardless of the driver lifecycle
 * (per-method in {@code BaseUiTest}, per-class in {@code BaseUsersUiTest}).
 */
public interface DriverOwner {
    SelenideDriver getDriver();
}
