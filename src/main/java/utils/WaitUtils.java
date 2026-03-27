package utils;

import config.ConfigReader;
import io.appium.java_client.AppiumDriver;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.By;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedCondition;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.FluentWait;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;

/**
 * WaitUtils — Centralised explicit wait strategies for Appium elements.
 *
 * Why explicit over implicit?
 *  • Implicit waits apply globally; explicit waits target specific elements.
 *  • Mixing both can cause unpredictable wait durations — use explicit everywhere.
 *  • FluentWait allows polling intervals and ignored exception types.
 */
public class WaitUtils {

    private static final Logger log = LogManager.getLogger(WaitUtils.class);

    /** Default timeout from config (fallback 20 s) */
    private static final int DEFAULT_TIMEOUT =
        ConfigReader.getInt("explicit.wait", 20);

    /** Polling interval for FluentWait */
    private static final int POLL_INTERVAL_MILLIS = 500;

    // ------------------------------------------------------------------ //
    //  Core Wait Builders                                                  //
    // ------------------------------------------------------------------ //

    /**
     * Returns a WebDriverWait configured with the default timeout.
     */
    public static WebDriverWait defaultWait(AppiumDriver driver) {
        return new WebDriverWait(driver, Duration.ofSeconds(DEFAULT_TIMEOUT));
    }

    /**
     * Returns a WebDriverWait configured with a custom timeout.
     */
    public static WebDriverWait customWait(AppiumDriver driver, int seconds) {
        return new WebDriverWait(driver, Duration.ofSeconds(seconds));
    }

    /**
     * Returns a FluentWait that ignores transient exceptions and polls
     * every POLL_INTERVAL_MILLIS milliseconds.
     */
    public static FluentWait<AppiumDriver> fluentWait(AppiumDriver driver, int seconds) {
        return new FluentWait<>(driver)
            .withTimeout(Duration.ofSeconds(seconds))
            .pollingEvery(Duration.ofMillis(POLL_INTERVAL_MILLIS))
            .ignoring(NoSuchElementException.class)
            .ignoring(StaleElementReferenceException.class);
    }

    // ------------------------------------------------------------------ //
    //  Element Visibility & Clickability                                   //
    // ------------------------------------------------------------------ //

    /**
     * Waits until the element is visible on screen.
     *
     * @param driver  current AppiumDriver
     * @param element WebElement to wait for
     * @return the element once visible
     */
    public static WebElement waitForVisibility(AppiumDriver driver, WebElement element) {
        log.debug("Waiting for element visibility (timeout={}s)", DEFAULT_TIMEOUT);
        return defaultWait(driver).until(ExpectedConditions.visibilityOf(element));
    }

    /**
     * Waits until the element located by the given By is visible.
     */
    public static WebElement waitForVisibility(AppiumDriver driver, By locator) {
        log.debug("Waiting for element by locator: {}", locator);
        return defaultWait(driver).until(ExpectedConditions.visibilityOfElementLocated(locator));
    }

    /**
     * Waits until the element is clickable (visible + enabled).
     *
     * @param driver  current AppiumDriver
     * @param element WebElement to wait for
     * @return the element once clickable
     */
    public static WebElement waitForClickability(AppiumDriver driver, WebElement element) {
        log.debug("Waiting for element to be clickable");
        return defaultWait(driver).until(ExpectedConditions.elementToBeClickable(element));
    }

    /**
     * Waits until the element located by the given By is clickable.
     */
    public static WebElement waitForClickability(AppiumDriver driver, By locator) {
        return defaultWait(driver).until(ExpectedConditions.elementToBeClickable(locator));
    }

    // ------------------------------------------------------------------ //
    //  Presence & Invisibility                                             //
    // ------------------------------------------------------------------ //

    /**
     * Waits until the element is present in DOM (not necessarily visible).
     */
    public static WebElement waitForPresence(AppiumDriver driver, By locator) {
        log.debug("Waiting for element presence: {}", locator);
        return defaultWait(driver).until(ExpectedConditions.presenceOfElementLocated(locator));
    }

    /**
     * Waits until all elements matching the locator are present.
     */
    public static List<WebElement> waitForAllPresent(AppiumDriver driver, By locator) {
        return defaultWait(driver).until(ExpectedConditions.presenceOfAllElementsLocatedBy(locator));
    }

    /**
     * Waits until the element is no longer visible (useful after dismissals/animations).
     */
    public static boolean waitForInvisibility(AppiumDriver driver, WebElement element) {
        log.debug("Waiting for element to disappear");
        return defaultWait(driver).until(ExpectedConditions.invisibilityOf(element));
    }

    /**
     * Waits until the element located by locator is invisible.
     */
    public static boolean waitForInvisibility(AppiumDriver driver, By locator) {
        return defaultWait(driver).until(ExpectedConditions.invisibilityOfElementLocated(locator));
    }

    // ------------------------------------------------------------------ //
    //  Text & Attribute Conditions                                         //
    // ------------------------------------------------------------------ //

    /**
     * Waits until the element contains the expected text.
     */
    public static boolean waitForText(AppiumDriver driver, WebElement element, String text) {
        log.debug("Waiting for element text: '{}'", text);
        return defaultWait(driver).until(
            ExpectedConditions.textToBePresentInElement(element, text));
    }

    /**
     * Waits until the element's given attribute contains the expected value.
     */
    public static boolean waitForAttributeContains(AppiumDriver driver,
                                                    WebElement element,
                                                    String attribute,
                                                    String value) {
        log.debug("Waiting for attribute '{}' to contain '{}'", attribute, value);
        return defaultWait(driver).until(
            ExpectedConditions.attributeContains(element, attribute, value));
    }

    // ------------------------------------------------------------------ //
    //  Custom FluentWait Conditions                                        //
    // ------------------------------------------------------------------ //

    /**
     * Waits until a custom ExpectedCondition is satisfied, with configurable timeout.
     *
     * @param driver    current AppiumDriver
     * @param condition custom condition
     * @param seconds   timeout in seconds
     * @param <T>       return type of the condition
     * @return result of the condition
     */
    public static <T> T waitUntil(AppiumDriver driver,
                                   ExpectedCondition<T> condition,
                                   int seconds) {
        return customWait(driver, seconds).until(condition);
    }

    // ------------------------------------------------------------------ //
    //  Convenience: Static Pause (use sparingly)                          //
    // ------------------------------------------------------------------ //

    /**
     * Hard pause — only use when no event-driven alternative exists
     * (e.g., waiting for animations with no detectable state change).
     *
     * @param milliseconds time to sleep
     */
    public static void hardPause(long milliseconds) {
        log.warn("Hard pause invoked for {}ms. Consider replacing with explicit wait.", milliseconds);
        try {
            Thread.sleep(milliseconds);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("Thread interrupted during hard pause", e);
        }
    }
}
