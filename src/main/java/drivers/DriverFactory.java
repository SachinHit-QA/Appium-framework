package drivers;

import config.ConfigReader;
import io.appium.java_client.AppiumDriver;
import io.appium.java_client.android.AndroidDriver;
import io.appium.java_client.android.options.UiAutomator2Options;
import io.appium.java_client.ios.IOSDriver;
import io.appium.java_client.ios.options.XCUITestOptions;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.File;
import java.net.MalformedURLException;
import java.net.URL;
import java.time.Duration;

/**
 * DriverFactory — Thread-safe Appium driver lifecycle management.
 *
 * Design principles:
 *  • ThreadLocal<AppiumDriver> ensures each parallel test thread gets its own driver instance.
 *  • Factory methods initialise AndroidDriver (UiAutomator2) or IOSDriver (XCUITest)
 *    based on the value of "platform" in config.properties.
 *  • All capability values are driven from ConfigReader (no hard-coded strings).
 *
 * Usage in test base:
 *   DriverFactory.initDriver();
 *   AppiumDriver driver = DriverFactory.getDriver();
 *   DriverFactory.quitDriver();
 */
public class DriverFactory {

    private static final Logger log = LogManager.getLogger(DriverFactory.class);

    /**
     * ThreadLocal ensures each test thread has its own independent driver.
     * Critical for parallel execution — never use a shared static driver.
     */
    private static final ThreadLocal<AppiumDriver> driverThreadLocal = new ThreadLocal<>();

    // ------------------------------------------------------------------ //
    //  Public API                                                          //
    // ------------------------------------------------------------------ //

    /**
     * Initialises a new Appium driver for the current thread.
     * Reads "platform" from config and delegates to the appropriate initialiser.
     *
     * @throws RuntimeException if platform is unrecognised or driver init fails
     */
    public static void initDriver() {
        String platform = ConfigReader.getPlatform();
        log.info("Initialising driver for platform: '{}'", platform);

        AppiumDriver driver;
        switch (platform) {
            case "android":
                driver = createAndroidDriver();
                break;
            case "ios":
                driver = createIOSDriver();
                break;
            default:
                throw new RuntimeException(
                    "Unsupported platform: '" + platform + "'. Use 'android' or 'ios' in config.properties.");
        }

        // Set implicit wait globally (explicit waits override this per-element)
        driver.manage().timeouts()
              .implicitlyWait(Duration.ofSeconds(ConfigReader.getInt("implicit.wait", 10)));

        driverThreadLocal.set(driver);
        log.info("Driver initialised successfully. Thread={}", Thread.currentThread().getId());
    }

    /**
     * Returns the driver for the current thread.
     *
     * @return AppiumDriver instance bound to this thread
     * @throws IllegalStateException if initDriver() was not called first
     */
    public static AppiumDriver getDriver() {
        AppiumDriver driver = driverThreadLocal.get();
        if (driver == null) {
            throw new IllegalStateException(
                "Driver not initialised for thread " + Thread.currentThread().getId() +
                ". Call DriverFactory.initDriver() before getDriver().");
        }
        return driver;
    }

    /**
     * Quits the driver and removes it from the ThreadLocal to prevent memory leaks.
     * Always call this in @AfterClass / @AfterMethod.
     */
    public static void quitDriver() {
        AppiumDriver driver = driverThreadLocal.get();
        if (driver != null) {
            try {
                driver.quit();
                log.info("Driver quit. Thread={}", Thread.currentThread().getId());
            } catch (Exception e) {
                log.warn("Exception while quitting driver: {}", e.getMessage());
            } finally {
                // Always remove from ThreadLocal to avoid stale references
                driverThreadLocal.remove();
            }
        }
    }

    // ------------------------------------------------------------------ //
    //  Android initialisation                                              //
    // ------------------------------------------------------------------ //

    /**
     * Creates an AndroidDriver using UiAutomator2 capabilities.
     * All values sourced from config.properties for easy CI/CD overrides.
     */
    private static AndroidDriver createAndroidDriver() {
        UiAutomator2Options options = new UiAutomator2Options();

        // Device / emulator identification
        options.setDeviceName(ConfigReader.get("android.device.name"));
        options.setPlatformVersion(ConfigReader.get("android.platform.version"));

        // Application under test — resolve absolute path from project root
        String appPath = resolveAppPath(ConfigReader.get("android.app.path"));
        options.setApp(appPath);
        log.info("Android app path resolved: {}", appPath);

        // App launch details
        options.setAppPackage(ConfigReader.get("android.app.package"));
        options.setAppActivity(ConfigReader.get("android.app.activity"));

        // Automation engine
        options.setAutomationName(ConfigReader.get("android.automation.name", "UiAutomator2"));

        // Performance & stability settings
        options.setNewCommandTimeout(Duration.ofSeconds(
            ConfigReader.getInt("new.command.timeout", 300)));
        options.setNoReset(false);           // Fresh app state per test run
        options.setFullReset(false);         // Keep app installed; clear data only
        options.autoGrantPermissions();      // Auto-accept permission dialogs

        try {
            URL serverUrl = new URL(ConfigReader.get("appium.server.url", "http://127.0.0.1:4723"));
            log.info("Connecting to Appium server: {}", serverUrl);
            return new AndroidDriver(serverUrl, options);
        } catch (MalformedURLException e) {
            throw new RuntimeException("Invalid Appium server URL in config.properties", e);
        }
    }

    // ------------------------------------------------------------------ //
    //  iOS initialisation                                                  //
    // ------------------------------------------------------------------ //

    /**
     * Creates an IOSDriver using XCUITest capabilities.
     * Handles both real device (IPA) and simulator (APP bundle) paths.
     */
    private static IOSDriver createIOSDriver() {
        XCUITestOptions options = new XCUITestOptions();

        // Device / simulator identification
        options.setDeviceName(ConfigReader.get("ios.device.name"));
        options.setPlatformVersion(ConfigReader.get("ios.platform.version"));

        // Application under test
        String appPath = resolveAppPath(ConfigReader.get("ios.app.path"));
        options.setApp(appPath);
        log.info("iOS app path resolved: {}", appPath);

        // Bundle identifier (used for app launch control)
        options.setBundleId(ConfigReader.get("ios.bundle.id"));

        // Automation engine
        options.setAutomationName(ConfigReader.get("ios.automation.name", "XCUITest"));

        // Performance & stability settings
        options.setNewCommandTimeout(Duration.ofSeconds(
            ConfigReader.getInt("new.command.timeout", 300)));
        options.setNoReset(false);

        // WDA (WebDriverAgent) settings for stability
        options.setWdaLaunchTimeout(Duration.ofSeconds(60));
        options.setWdaConnectionTimeout(Duration.ofSeconds(60));

        try {
            URL serverUrl = new URL(ConfigReader.get("appium.server.url", "http://127.0.0.1:4723"));
            log.info("Connecting to Appium server: {}", serverUrl);
            return new IOSDriver(serverUrl, options);
        } catch (MalformedURLException e) {
            throw new RuntimeException("Invalid Appium server URL in config.properties", e);
        }
    }

    // ------------------------------------------------------------------ //
    //  Helpers                                                             //
    // ------------------------------------------------------------------ //

    /**
     * Resolves an app file path relative to the project root.
     * If the path is already absolute, it is returned as-is.
     *
     * @param configuredPath path from config.properties
     * @return absolute path string
     */
    private static String resolveAppPath(String configuredPath) {
        File file = new File(configuredPath);
        if (file.isAbsolute()) {
            return configuredPath;
        }
        // Resolve from Maven project base directory
        File resolved = new File(System.getProperty("user.dir"), configuredPath);
        if (!resolved.exists()) {
            log.warn("App file not found at '{}'. Appium will attempt to use the configured path as-is.", resolved.getAbsolutePath());
        }
        return resolved.getAbsolutePath();
    }
}
