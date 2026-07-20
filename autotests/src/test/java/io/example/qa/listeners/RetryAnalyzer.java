package io.example.qa.listeners;

import io.example.qa.config.Config;
import org.testng.IRetryAnalyzer;
import org.testng.ITestResult;

/**
 * Retries a failed test up to {@link Config#retryCount()} times (default 1) before reporting it
 * failed. UI tests at high parallelism occasionally hit transient failures (a slow CDP handshake, a
 * one-off network blip); a single retry keeps CI from going red on noise WITHOUT masking a genuinely
 * broken test — a real failure fails again on the retry. Set {@code -DretryCount=0} to disable.
 * <p>
 * Wired onto every {@code @Test} automatically by {@link RetryTransformer}, so individual tests need
 * no annotation. The retry budget is read once per analyzer instance (one per test method).
 */
public class RetryAnalyzer implements IRetryAnalyzer {

    private final int maxRetries = Config.retryCount();
    private int attempts;

    @Override
    public boolean retry(ITestResult result) {
        if (attempts < maxRetries) {
            attempts++;
            return true;
        }
        return false;
    }
}
