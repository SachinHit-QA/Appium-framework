package runners;

import config.ConfigReader;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.testng.IRetryAnalyzer;
import org.testng.ITestResult;

/**
 * RetryAnalyzer — Automatically retries flaky tests up to a configurable maximum.
 *
 * Usage:
 *   @Test(retryAnalyzer = RetryAnalyzer.class)
 *   public void myFlakyTest() { ... }
 *
 * Config key: "retry.max.count" in config.properties (default = 1).
 *
 * Why retry?
 *   Mobile automation is inherently flaky due to network latency, device
 *   animations, and Appium timing issues. One retry catches transient failures
 *   without masking real bugs (max 1–2 retries is the recommended ceiling).
 */
public class RetryAnalyzer implements IRetryAnalyzer {

    private static final Logger log = LogManager.getLogger(RetryAnalyzer.class);

    /** Maximum number of retry attempts per test */
    private static final int MAX_RETRY_COUNT =
        ConfigReader.getInt("retry.max.count", 1);

    /** Per-instance retry counter (TestNG creates one instance per @Test method) */
    private int retryCount = 0;

    /**
     * Called by TestNG when a test fails.
     *
     * @param result the result of the failing test
     * @return true → retry the test; false → mark as failed
     */
    @Override
    public boolean retry(ITestResult result) {
        if (retryCount < MAX_RETRY_COUNT) {
            retryCount++;
            log.warn("Retrying test '{}' — attempt {}/{} | Failure: {}",
                result.getName(),
                retryCount,
                MAX_RETRY_COUNT,
                result.getThrowable() != null ? result.getThrowable().getMessage() : "unknown");
            return true;  // Signal TestNG to run the test again
        }
        log.error("Test '{}' failed after {} retry attempt(s). Marking as FAILED.",
            result.getName(), MAX_RETRY_COUNT);
        return false;
    }
}
