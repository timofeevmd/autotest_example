package io.example.qa.pages;

import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.SelenideElement;
import io.example.qa.core.BasePage;
import io.example.qa.data.UiText;
import io.qameta.allure.Step;
import org.openqa.selenium.support.FindBy;

/**
 * The chat panel on the right of the Lead Profile (EXAMPLE-2055), rendered by app's
 * {@code CustomerChat} / {@code EmptyChatState}. app owns only the EMPTY state; the live chat is
 * the external {@code crm-dialer-chat} package. app renders exactly ONE empty state, told apart
 * by its title (EXTRACTED, never matched in a selector):
 * <ul>
 *   <li><b>stub</b> — title {@link UiText#CHAT_STUB}: the viewer may not chat;</li>
 *   <li><b>default</b> — title {@link UiText#CHAT_SELECT_MESSENGER} plus a "Chat with {name}" subtitle:
 *       chat available (own lead) or read-only (Manager/Admin viewing another's lead).</li>
 * </ul>
 * The title is a {@code MuiTypography-body2} (so is the unrelated brand-name line — the title is picked
 * by EXTRACTED-text equality against the two known copies); the subtitle is a
 * {@code MuiTypography-subtitleMedium}.
 */
public class ChatPanelPage extends BasePage<ChatPanelPage> {

    @FindBy(xpath = "//*[contains(concat(' ',normalize-space(@class),' '),' MuiTypography-body2 ')]")
    private ElementsCollection body2Lines;

    @FindBy(xpath = "//*[contains(concat(' ',normalize-space(@class),' '),' MuiTypography-subtitleMedium ')]")
    private ElementsCollection subtitleLines;

    public ChatPanelPage(SelenideDriver driver) {
        super(driver);
    }

    /**
     * The visible chat empty-state title — exactly one of {@link UiText#CHAT_STUB} or
     * {@link UiText#CHAT_SELECT_MESSENGER} (the two are mutually exclusive: one {@code EmptyChatState}).
     * Polls for it to render and returns the empty string if neither appears.
     */
    @Step("Read the chat empty-state title")
    public String emptyStateTitle() {
        for (int attempt = 0; attempt < 24; attempt++) {
            for (SelenideElement line : body2Lines) {
                if (line.isDisplayed()) {
                    String text = line.text().trim();
                    if (UiText.CHAT_STUB.equals(text) || UiText.CHAT_SELECT_MESSENGER.equals(text)) {
                        return text;
                    }
                }
            }
            sleepQuietly(250);
        }
        return "";
    }

    /** True iff the default-state "Chat with {name}" subtitle is visible (secondary oracle). */
    public boolean hasChatWithSubtitle() {
        for (SelenideElement line : subtitleLines) {
            if (line.isDisplayed() && line.text().contains(UiText.CHAT_WITH_PREFIX)) {
                return true;
            }
        }
        return false;
    }

    private static void sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }
}
