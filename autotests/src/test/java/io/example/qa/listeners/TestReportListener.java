package io.example.qa.listeners;

import com.codeborne.selenide.SelenideDriver;
import io.example.qa.ReproducibleTest;
import io.example.qa.core.DriverOwner;
import io.qameta.allure.Allure;
import org.openqa.selenium.OutputType;
import org.testng.ITestListener;
import org.testng.ITestResult;

import java.io.ByteArrayInputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.Arrays;

/**
 * On any test failure (missing selector, failed assertion, etc.) enriches the Allure report with:
 * a human-readable explanation, the full stack trace, a screenshot of the page at failure time, and
 * — for any {@link ReproducibleTest} — the reproduction data (accounts + entity ids). Marking the
 * test "bug found" also makes its {@code @AfterClass} retain the test data on the stand for
 * investigation. The listener depends only on the {@link ReproducibleTest} capability, so it stays
 * decoupled from any concrete feature base.
 */
public class TestReportListener implements ITestListener {

    @Override
    public void onTestFailure(ITestResult result) {
        Throwable error = result.getThrowable();

        attachExplanation(result, error);
        attachStackTrace(error);
        attachScreenshot(result);
        attachReproductionDataAndRetain(result);
    }

    private void attachReproductionDataAndRetain(ITestResult result) {
        Object instance = result.getInstance();
        if (!(instance instanceof ReproducibleTest)) {
            return;
        }
        ReproducibleTest test = (ReproducibleTest) instance;
        // Keep the data on the stand (afterClass will not delete it) and surface how to reproduce.
        test.markBugFound();
        try {
            Allure.addAttachment("Reproduction data (test data kept on stand)",
                    "text/plain", test.reproductionData(), ".txt");
        } catch (RuntimeException ignored) {
            // never let reporting mask the original failure
        }
    }

    private void attachExplanation(ITestResult result, Throwable error) {
        String params = result.getParameters().length > 0
                ? " | params: " + Arrays.toString(result.getParameters())
                : "";
        String reason = error != null ? error.getClass().getSimpleName() + ": " + error.getMessage()
                : "unknown failure";
        String explanation = "Test FAILED: "
                + result.getTestClass().getName() + "#" + result.getName() + params
                + System.lineSeparator() + "Reason: " + reason;
        Allure.addAttachment("Failure explanation", "text/plain", explanation, ".txt");
    }

    private void attachStackTrace(Throwable error) {
        if (error == null) {
            return;
        }
        StringWriter sw = new StringWriter();
        error.printStackTrace(new PrintWriter(sw));
        Allure.addAttachment("Stack trace", "text/plain", sw.toString(), ".txt");
    }

    private void attachScreenshot(ITestResult result) {
        Object instance = result.getInstance();
        if (!(instance instanceof DriverOwner)) {
            return;
        }
        SelenideDriver driver = ((DriverOwner) instance).getDriver();
        if (driver == null || !driver.hasWebDriverStarted()) {
            return;
        }
        try {
            byte[] png = driver.screenshot(OutputType.BYTES);
            if (png != null && png.length > 0) {
                Allure.addAttachment("Screenshot", "image/png", new ByteArrayInputStream(png), "png");
            }
        } catch (RuntimeException ignored) {
            // a screenshot must never mask the original test failure
        }
    }
}
