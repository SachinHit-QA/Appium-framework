package tests;

import drivers.DriverFactory;
import io.appium.java_client.AppiumDriver;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.testng.ITestResult;
import org.testng.annotations.AfterClass;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeClass;
import utils.LogUtils;

/**
 * BaseTest — Abstract base class for all test classes.
 *
 * Responsibilities:
 *  • Manages driver lifecycle (init before tests, quit after).
 *  • Integrates with LogUtils for ExtentReports.
 *  • Auto-captures screenshots on test failure in @AfterMethod.
 *
 * All test classes must extend BaseTest.
 */
public abstract class BaseTest {

    protected final Logger log = LogManager.getLogger(getClass());

    // ------------------------------------------------------------------ //
    //  Lifecycle                                                           //
    // ------------------------------------------------------------------ //

    /**
     * Runs once before all test methods in the class.
     * Initialises ExtentReports and the Appium driver.
     */
    @BeforeClass(alwaysRun = true)
    public void setUpClass() {
        LogUtils.initExtentReports();
        log.info("========== Setting up test class: {} ==========", getClass().getSimpleName());
        DriverFactory.initDriver();
    }

    /**
     * Runs once after all test methods in the class.
     * Quits the driver and flushes the HTML report.
     */
    @AfterClass(alwaysRun = true)
    public void tearDownClass() {
        log.info("========== Tearing down test class: {} ==========", getClass().getSimpleName());
        DriverFactory.quitDriver();
        LogUtils.flushExtentReports();
    }

    /**
     * Runs after each @Test method.
     * If the test failed, captures a screenshot and attaches it to the report.
     *
     * @param result TestNG result object providing test status and name
     */
    @AfterMethod(alwaysRun = true)
    public void afterMethod(ITestResult result) {
        if (result.getStatus() == ITestResult.FAILURE) {
            log.warn("Test FAILED: {}", result.getName());
            try {
                AppiumDriver driver = DriverFactory.getDriver();
                LogUtils.captureAndAttachFailureScreenshot(driver, result.getName());
                LogUtils.logFail(driver, "Test failed: " + result.getThrowable().getMessage());
            } catch (Exception e) {
                log.error("Could not capture failure screenshot: {}", e.getMessage());
            }
        } else if (result.getStatus() == ITestResult.SUCCESS) {
            LogUtils.logPass("Test passed: " + result.getName());
        } else if (result.getStatus() == ITestResult.SKIP) {
            LogUtils.logSkip("Test skipped: " + result.getName());
        }
    }

    // ------------------------------------------------------------------ //
    //  Convenience accessor                                                //
    // ------------------------------------------------------------------ //

    /**
     * Returns the current thread's AppiumDriver.
     * Use this in test methods when direct driver access is needed.
     */
    protected AppiumDriver getDriver() {
        return DriverFactory.getDriver();
    }
}
