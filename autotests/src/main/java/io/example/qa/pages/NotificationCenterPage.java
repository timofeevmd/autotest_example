package io.example.qa.pages;

import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.Selenide;
import com.codeborne.selenide.SelenideDriver;
import com.codeborne.selenide.SelenideElement;
import io.example.qa.core.BasePage;
import io.qameta.allure.Step;
import org.openqa.selenium.WebDriverException;
import org.openqa.selenium.support.FindBy;

import static com.codeborne.selenide.CollectionCondition.sizeGreaterThanOrEqual;
import static com.codeborne.selenide.Condition.visible;

/**
 * The app Notification Center (EXAMPLE-1399 / EXAMPLE-1461): the bell {@code IconButton} in the top Navbar
 * and the {@code MuiPopover} it opens. The popover has a header, four tabs (All / System / WhatsApp /
 * Telegram — each an MUI {@code Tab} with {@code role='tab'} and a count {@code Chip}), a scrollable list
 * of notification rows, and a "Clear all" outlined button shown when the list is non-empty. The bell
 * badge (unread count) is a separate Navbar {@code Chip} rendered only when {@code unread > 0}.
 *
 * <p>app sets NO {@code data-testid} on these controls, so locators anchor on attributes/structure
 * only (no text, no positional index):
 * <ul>
 *   <li>the bell is the {@code <button>} whose descendant {@code <path>} carries the bell icon's unique
 *       {@code d} geometry — the only stable attribute distinguishing it from the other Navbar icons;</li>
 *   <li>the popover is scoped by its MUI {@code MuiPopover-paper} class; tabs by {@code role='tab'},
 *       rows by the {@code data-notification-id} attribute the FE puts on each row;</li>
 *   <li>a specific tab is resolved in code by comparing its EXTRACTED text (a cell-matching pattern),
 *       never by a text locator — MUI uppercases the label via CSS, so the match is case-insensitive.</li>
 * </ul>
 * The unread count is asserted against the API oracle ({@code GET /notifications/unread-count}); the badge
 * is the UI anchor. The list updates on a 15&nbsp;s poll, so tests SEED via API then reload the page (a
 * fresh mount refetches immediately) rather than waiting for the interval.
 */
public class NotificationCenterPage extends BasePage<NotificationCenterPage> {

    // The bell icon's unique SVG path geometry (the app UI) — anchors the bell button.
    private static final String BELL_PATH_PREFIX = "M4 19V17";
    // Relative descent (sanctioned exception): the count Chip inside a given tab element.
    private static final String CHIP_IN_TAB =
            ".//*[contains(concat(' ',normalize-space(@class),' '),' MuiChip-root ')]";
    // Relative descent: the time caption inside a notification row (relative/absolute event time).
    private static final String CAPTION_IN_ROW =
            ".//*[contains(concat(' ',normalize-space(@class),' '),' MuiTypography-caption ')]";

    @FindBy(xpath = "//button[.//*[local-name()='path' and starts-with(@d,'" + BELL_PATH_PREFIX + "')]]")
    private SelenideElement bellButton;

    // The unread-count badge: the Navbar Chip immediately following the bell button (present only when > 0).
    @FindBy(xpath = "//button[.//*[local-name()='path' and starts-with(@d,'" + BELL_PATH_PREFIX + "')]]"
            + "/following-sibling::div[contains(concat(' ',normalize-space(@class),' '),' MuiChip-root ')]")
    private SelenideElement unreadBadge;

    @FindBy(xpath = "//div[contains(concat(' ',normalize-space(@class),' '),' MuiPopover-paper ')]")
    private SelenideElement popover;

    @FindBy(xpath = "//div[contains(concat(' ',normalize-space(@class),' '),' MuiPopover-paper ')]"
            + "//*[@role='tablist']")
    private SelenideElement tabList;

    @FindBy(xpath = "//div[contains(concat(' ',normalize-space(@class),' '),' MuiPopover-paper ')]"
            + "//*[@role='tab']")
    private ElementsCollection tabs;

    @FindBy(xpath = "//div[contains(concat(' ',normalize-space(@class),' '),' MuiPopover-paper ')]"
            + "//div[@data-notification-id]")
    private ElementsCollection rows;

    @FindBy(xpath = "//div[contains(concat(' ',normalize-space(@class),' '),' MuiPopover-paper ')]"
            + "//button[contains(concat(' ',normalize-space(@class),' '),' MuiButton-outlined ')]")
    private SelenideElement clearAllButton;

    public NotificationCenterPage(SelenideDriver driver) {
        super(driver);
    }

    // --- navigation ---

    /** Land on a page that renders the Navbar bell; a fresh mount refetches the notifications immediately. */
    @Step("Open the app home (Customers) to render the Navbar bell")
    public NotificationCenterPage home() {
        driver.open("/example");
        return this;
    }

    @Step("Open the notification center (click the bell)")
    public NotificationCenterPage openBell() {
        bellButton.shouldBe(visible).click();
        popover.shouldBe(visible);
        return this;
    }

    // --- exposed elements (assertions live in the test) ---

    public SelenideElement popover() {
        return popover;
    }

    public SelenideElement tabList() {
        return tabList;
    }

    public ElementsCollection tabs() {
        return tabs;
    }

    public ElementsCollection rows() {
        return rows;
    }

    public SelenideElement unreadBadge() {
        return unreadBadge;
    }

    public SelenideElement clearAllButton() {
        return clearAllButton;
    }

    /**
     * The tab whose EXTRACTED label matches {@code label} (case-insensitive — MUI CSS-uppercases it).
     * Resolved in code from the {@code role='tab'} collection, never via a text locator.
     */
    public SelenideElement tab(String label) {
        tabs.shouldHave(com.codeborne.selenide.CollectionCondition.sizeGreaterThanOrEqual(1));
        for (SelenideElement t : tabs) {
            String text = t.text().trim();
            // The label node sits beside the count Chip; strip the trailing count so "System 1" matches "System".
            String name = text.split("\\s")[0];
            if (name.equalsIgnoreCase(label)) {
                return t;
            }
        }
        throw new AssertionError("Notification tab not found by label: " + label
                + " (tabs present: " + tabs.texts() + ")");
    }

    @Step("Open the {label} notifications tab")
    public NotificationCenterPage clickTab(String label) {
        clickWhenInteractable(tab(label));
        return this;
    }

    /**
     * Click an element once it is genuinely clickable, retrying past the brief window where the MUI
     * Popover's enter transition (the invisible Modal backdrop fading in over ~225 ms) intercepts the
     * click. This waits for the real element to become interactable — it is NOT a blanket swallow: after
     * the bounded window it rethrows, so a genuinely-obscured control still fails the test.
     */
    private void clickWhenInteractable(SelenideElement el) {
        el.shouldBe(visible);
        WebDriverException last = null;
        for (int attempt = 0; attempt < 12; attempt++) {
            try {
                el.click();
                return;
            } catch (WebDriverException e) {
                last = e;            // transient: backdrop still animating / element re-laid-out
                Selenide.sleep(150);
            }
        }
        throw last;
    }

    /** The count shown on a tab's Chip (e.g. System tab count). Returns 0 when the chip reads non-numeric. */
    public int tabCount(String label) {
        String raw = tab(label).$x(CHIP_IN_TAB).shouldBe(visible).text().trim();
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    @Step("Click 'Clear all' in the notification center")
    public NotificationCenterPage clickClearAll() {
        clickWhenInteractable(clearAllButton);
        return this;
    }

    /**
     * The bell row whose {@code data-notification-id} equals {@code id} — the FE renders that attribute
     * straight from the backend notification's id, so this is the exact bridge from the API oracle to the
     * displayed row. Resolved in code from the rows collection by its extracted attribute (not a text
     * locator, not an index); fails the test if the backend notification is not on screen.
     */
    public SelenideElement rowById(long id) {
        rows.shouldHave(sizeGreaterThanOrEqual(1));
        String key = String.valueOf(id);
        for (SelenideElement row : rows) {
            if (key.equals(row.getAttribute("data-notification-id"))) {
                return row;
            }
        }
        throw new AssertionError("Backend notification id=" + id
                + " is not shown in the bell (" + rows.size() + " row(s) rendered)");
    }

    /** The whole rendered text of a notification row (title + body/counter + time) — read to verify content. */
    public String rowText(SelenideElement row) {
        return row.shouldBe(visible).text();
    }

    /** The event-time text shown on a notification row (e.g. "Now", "5 min ago", "10:00 AM"). */
    public String rowTimeText(SelenideElement row) {
        return row.$x(CAPTION_IN_ROW).shouldBe(visible).text().trim();
    }
}
