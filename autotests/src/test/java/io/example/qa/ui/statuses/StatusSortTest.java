package io.example.qa.ui.statuses;

import io.example.qa.BaseStatusesUiTest;
import io.example.qa.factory.StatusFactory;
import io.example.qa.pages.StatusesPage;
import io.qameta.allure.AllureId;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import static com.codeborne.selenide.CollectionCondition.size;
import static com.codeborne.selenide.Condition.exactText;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * EXAMPLE-390 Requirements 1–2 — the table can be sorted by status name in ascending order and toggled
 * to descending. Three statuses sharing a unique prefix are seeded and isolated via search, so the
 * relative order is asserted independently of any other data on the stand.
 */
@Epic("Settings")
@Feature("Statuses page — EXAMPLE-390 Status management")
@Story("AC_1 View dialer statuses — sorting by name")
public class StatusSortTest extends BaseStatusesUiTest {

    private String prefix;
    private String nameA;
    private String nameB;
    private String nameC;

    @BeforeClass(alwaysRun = true)
    public void seed() {
        prefix = StatusFactory.uniqueName();   // unique → search isolates exactly these three
        nameA = prefix + "a";
        nameB = prefix + "b";
        nameC = prefix + "c";
        statusFactory.create(nameA);
        statusFactory.create(nameB);
        statusFactory.create(nameC);
    }

    @Test(description = "Clicking the Status column sorts by name ascending, then toggles to descending")
    @Severity(SeverityLevel.NORMAL)
    @AllureId("26471")
    public void sortByNameTogglesAscendingDescending() {
        StatusesPage statuses = new StatusesPage(driver).openByUrl().search(prefix);
        statuses.rows().shouldHave(size(3));

        // First click → sort by name ascending.
        statuses.clickSortByName();
        statuses.nameCells().first().shouldHave(exactText(nameA));
        assertThat(statuses.nameCells().texts()).as("ascending by name")
                .containsExactly(nameA, nameB, nameC);

        // Second click → toggle to descending.
        statuses.clickSortByName();
        statuses.nameCells().first().shouldHave(exactText(nameC));
        assertThat(statuses.nameCells().texts()).as("descending by name")
                .containsExactly(nameC, nameB, nameA);
    }
}
