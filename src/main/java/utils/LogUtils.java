package utils;

import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.MediaEntityBuilder;
import com.aventstack.extentreports.reporter.ExtentSparkReporter;
import com.aventstack.extentreports.reporter.configuration.Theme;
import config.ConfigReader;
import io.appium.java_client.AppiumDriver;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * LogUtils — Centralised logging, screenshot capture, and ExtentReports management.
 *
 * Features:
 *  • Log4j2 for structured console/file logging.
 *  • ExtentReports for rich HTML test reports (pass/fail/skip with screenshots).
 *  • Thread-safe ExtentTest via ThreadLocal (one test node per thread).
 *  • Automatic screenshot capture on test failure with timestamped filenames.
 */
public class LogUtils {

    private static final Logger log = LogManager.getLogger(LogUtils.class);

    // ------------------------------------------------------------------ //
    //  ExtentReports Singleton                                             //
    // ------------------------------------------------------------------ //

    /** Global ExtentReports instance — shared across all threads */
    private static ExtentReports extentReports;

    /** Per-thread ExtentTest node — avoids cross-thread report pollution */
    private static final ThreadLocal<ExtentTest> extentTestThreadLocal = new ThreadLocal<>();

    /** Screenshot output directory */
    private static final String SCREENSHOTS_DIR =
        ConfigReader.get("screenshots.dir", "target/screenshots");

    /** HTML report output path */
    private static final String REPORT_PATH =
        ConfigReader.get("extent.report.path", "target/reports/ExtentReport.html");

    /**
     * Initialises the ExtentReports instance. Call once per test suite (e.g., in a Suite listener).
     * Thread-safe via synchronised access.
     */
    public static synchronized void initExtentReports() {
        if (extentReports != null) return; // Already initialised — skip

        // Ensure the reports directory exists
        ensureDirectoryExists(Paths.get(REPORT_PATH).getParent().toString());
        ensureDirectoryExists(SCREENSHOTS_DIR);

        ExtentSparkReporter sparkReporter = new ExtentSparkReporter(REPORT_PATH);
        sparkReporter.config().setDocumentTitle("Mobile Automation Report");
        sparkReporter.config().setReportName("Appium TestNG Framework");
        sparkReporter.config().setTheme(Theme.DARK);
        sparkReporter.config().setTimeStampFormat("dd-MM-yyyy HH:mm:ss");

        extentReports = new ExtentReports();
        extentReports.attachReporter(sparkReporter);
        extentReports.setSystemInfo("Framework", "Appium + TestNG");
        extentReports.setSystemInfo("Platform", ConfigReader.getPlatform());
        extentReports.setSystemInfo("Device",
            ConfigReader.isAndroid()
                ? ConfigReader.get("android.device.name", "N/A")
                : ConfigReader.get("ios.device.name", "N/A"));

        log.info("ExtentReports initialised. Report will be saved at: {}", REPORT_PATH);
    }

    /**
     * Flushes the ExtentReports — writes the HTML report to disk.
     * Call once after all tests complete (e.g., in a Suite listener afterSuite).
     */
    public static synchronized void flushExtentReports() {
        if (extentReports != null) {
            extentReports.flush();
            log.info("ExtentReports flushed. View report at: {}", REPORT_PATH);
        }
    }

    // ------------------------------------------------------------------ //
    //  Test Node Management                                                //
    // ------------------------------------------------------------------ //

    /**
     * Creates a new ExtentTest node for the current thread.
     * Call at the start of each @Test method.
     *
     * @param testName     display name in the HTML report
     * @param description  brief description of what the test validates
     */
    public static void startTest(String testName, String description) {
        if (extentReports == null) initExtentReports();
        ExtentTest test = extentReports.createTest(testName, description);
        extentTestThreadLocal.set(test);
        log.info("▶ Test started: [{}]", testName);
    }

    /**
     * Logs a PASS result for the current test.
     *
     * @param message pass message to display in the report
     */
    public static void logPass(String message) {
        log.info("✔ PASS — {}", message);
        ExtentTest test = extentTestThreadLocal.get();
        if (test != null) test.pass(message);
    }

    /**
     * Logs a FAIL result and attaches a screenshot to the report.
     *
     * @param driver  current AppiumDriver (for screenshot)
     * @param message failure description
     */
    public static void logFail(AppiumDriver driver, String message) {
        log.error("✘ FAIL — {}", message);
        ExtentTest test = extentTestThreadLocal.get();
        if (test != null) {
            try {
                String screenshotBase64 = captureScreenshotAsBase64(driver);
                test.fail(message,
                    MediaEntityBuilder.createScreenCaptureFromBase64String(screenshotBase64).build());
            } catch (Exception e) {
                test.fail(message + " [Screenshot capture failed: " + e.getMessage() + "]");
            }
        }
    }

    /**
     * Logs an INFO step in the current test node.
     */
    public static void logInfo(String message) {
        log.info("ℹ {}", message);
        ExtentTest test = extentTestThreadLocal.get();
        if (test != null) test.info(message);
    }

    /**
     * Logs a SKIP result for the current test (e.g., when precondition not met).
     */
    public static void logSkip(String reason) {
        log.warn("⚠ SKIP — {}", reason);
        ExtentTest test = extentTestThreadLocal.get();
        if (test != null) test.skip(reason);
    }

    // ------------------------------------------------------------------ //
    //  Screenshot Capture                                                  //
    // ------------------------------------------------------------------ //

    /**
     * Captures a screenshot and saves it to SCREENSHOTS_DIR.
     * Returns the absolute path to the saved file.
     *
     * @param driver   current AppiumDriver
     * @param testName used to build the filename
     * @return absolute path to the screenshot file
     */
    public static String captureScreenshot(AppiumDriver driver, String testName) {
        ensureDirectoryExists(SCREENSHOTS_DIR);

        String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss_SSS").format(new Date());
        String sanitised = testName.replaceAll("[^a-zA-Z0-9_\\-]", "_");
        String filename  = sanitised + "_" + timestamp + ".png";
        String destPath  = SCREENSHOTS_DIR + File.separator + filename;

        try {
            File srcFile = ((TakesScreenshot) driver).getScreenshotAs(OutputType.FILE);
            Files.copy(srcFile.toPath(), Paths.get(destPath), StandardCopyOption.REPLACE_EXISTING);
            log.info("Screenshot saved: {}", destPath);
            return destPath;
        } catch (IOException e) {
            log.error("Failed to save screenshot to {}: {}", destPath, e.getMessage());
            return null;
        }
    }

    /**
     * Captures a screenshot and returns it as a Base64-encoded string.
     * Used for embedding inline in ExtentReports.
     *
     * @param driver current AppiumDriver
     * @return Base64 string of the screenshot PNG
     */
    public static String captureScreenshotAsBase64(AppiumDriver driver) {
        try {
            return ((TakesScreenshot) driver).getScreenshotAs(OutputType.BASE64);
        } catch (Exception e) {
            log.error("Failed to capture Base64 screenshot: {}", e.getMessage());
            return "";
        }
    }

    /**
     * Convenience: capture screenshot on test failure and attach to both
     * the report and the filesystem.
     *
     * @param driver   current AppiumDriver
     * @param testName test identifier for the filename
     */
    public static void captureAndAttachFailureScreenshot(AppiumDriver driver, String testName) {
        String path = captureScreenshot(driver, "FAIL_" + testName);
        logInfo("Failure screenshot saved: " + path);
    }

    // ------------------------------------------------------------------ //
    //  Internal helpers                                                    //
    // ------------------------------------------------------------------ //

    private static void ensureDirectoryExists(String dirPath) {
        if (dirPath == null) return;
        File dir = new File(dirPath);
        if (!dir.exists() && !dir.mkdirs()) {
            log.warn("Could not create directory: {}", dirPath);
        }
    }
}
