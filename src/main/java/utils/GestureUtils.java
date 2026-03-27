package utils;

import config.ConfigReader;
import io.appium.java_client.AppiumDriver;
import io.appium.java_client.PerformsTouchActions;
import io.appium.java_client.TouchAction;
import io.appium.java_client.touch.WaitOptions;
import io.appium.java_client.touch.offset.PointOption;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.Dimension;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.PointerInput;
import org.openqa.selenium.interactions.Sequence;

import java.time.Duration;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * GestureUtils — Cross-platform gesture library (swipe, scroll, tap, long press, pinch).
 *
 * Supports both W3C Actions API (preferred, Appium 2.x) and legacy TouchAction API.
 * All coordinates are computed relative to screen dimensions for device-agnostic behaviour.
 */
public class GestureUtils {

    private static final Logger log = LogManager.getLogger(GestureUtils.class);

    /** Swipe animation duration in milliseconds */
    private static final int SWIPE_DURATION_MS = 800;

    /** Fraction of screen used for swipe anchors */
    private static final double SWIPE_EDGE_FRACTION = 0.15;
    private static final double SWIPE_CENTER_FRACTION = 0.5;

    // ------------------------------------------------------------------ //
    //  Tap                                                                 //
    // ------------------------------------------------------------------ //

    /**
     * Taps on a WebElement using W3C Pointer Input (Appium 2.x compatible).
     *
     * @param driver  current AppiumDriver
     * @param element target element
     */
    public static void tap(AppiumDriver driver, WebElement element) {
        log.debug("Tapping element: {}", element);
        int x = element.getLocation().getX() + element.getSize().getWidth() / 2;
        int y = element.getLocation().getY() + element.getSize().getHeight() / 2;
        tapAtCoordinates(driver, x, y);
    }

    /**
     * Taps at absolute screen coordinates.
     */
    public static void tapAtCoordinates(AppiumDriver driver, int x, int y) {
        log.debug("Tapping at ({}, {})", x, y);
        PointerInput finger = new PointerInput(PointerInput.Kind.TOUCH, "finger");
        Sequence sequence = new Sequence(finger, 1)
            .addAction(finger.createPointerMove(Duration.ZERO, PointerInput.Origin.viewport(), x, y))
            .addAction(finger.createPointerDown(PointerInput.MouseButton.LEFT.asArg()))
            .addAction(finger.createPointerUp(PointerInput.MouseButton.LEFT.asArg()));
        driver.perform(Arrays.asList(sequence));
    }

    // ------------------------------------------------------------------ //
    //  Long Press                                                          //
    // ------------------------------------------------------------------ //

    /**
     * Long-presses on an element for the specified duration.
     *
     * @param driver         current AppiumDriver
     * @param element        target element
     * @param durationMillis press duration in milliseconds
     */
    public static void longPress(AppiumDriver driver, WebElement element, long durationMillis) {
        log.debug("Long-pressing element for {}ms", durationMillis);
        int x = element.getLocation().getX() + element.getSize().getWidth() / 2;
        int y = element.getLocation().getY() + element.getSize().getHeight() / 2;

        PointerInput finger = new PointerInput(PointerInput.Kind.TOUCH, "finger");
        Sequence sequence = new Sequence(finger, 1)
            .addAction(finger.createPointerMove(Duration.ZERO, PointerInput.Origin.viewport(), x, y))
            .addAction(finger.createPointerDown(PointerInput.MouseButton.LEFT.asArg()))
            .addAction(finger.createPointerMove(Duration.ofMillis(durationMillis),
                                                PointerInput.Origin.viewport(), x, y))
            .addAction(finger.createPointerUp(PointerInput.MouseButton.LEFT.asArg()));
        driver.perform(Arrays.asList(sequence));
    }

    // ------------------------------------------------------------------ //
    //  Swipe                                                               //
    // ------------------------------------------------------------------ //

    /**
     * Swipes UP (scroll down to see more content below).
     */
    public static void swipeUp(AppiumDriver driver) {
        Dimension size = driver.manage().window().getSize();
        int startX = (int) (size.width * SWIPE_CENTER_FRACTION);
        int startY = (int) (size.height * (1 - SWIPE_EDGE_FRACTION));
        int endY   = (int) (size.height * SWIPE_EDGE_FRACTION);
        log.debug("Swiping UP: ({},{}) → ({},{})", startX, startY, startX, endY);
        swipe(driver, startX, startY, startX, endY);
    }

    /**
     * Swipes DOWN (scroll up to see content above).
     */
    public static void swipeDown(AppiumDriver driver) {
        Dimension size = driver.manage().window().getSize();
        int startX = (int) (size.width * SWIPE_CENTER_FRACTION);
        int startY = (int) (size.height * SWIPE_EDGE_FRACTION);
        int endY   = (int) (size.height * (1 - SWIPE_EDGE_FRACTION));
        log.debug("Swiping DOWN: ({},{}) → ({},{})", startX, startY, startX, endY);
        swipe(driver, startX, startY, startX, endY);
    }

    /**
     * Swipes LEFT (reveal content to the right / dismiss drawers).
     */
    public static void swipeLeft(AppiumDriver driver) {
        Dimension size = driver.manage().window().getSize();
        int startX = (int) (size.width * (1 - SWIPE_EDGE_FRACTION));
        int endX   = (int) (size.width * SWIPE_EDGE_FRACTION);
        int startY = (int) (size.height * SWIPE_CENTER_FRACTION);
        log.debug("Swiping LEFT: ({},{}) → ({},{})", startX, startY, endX, startY);
        swipe(driver, startX, startY, endX, startY);
    }

    /**
     * Swipes RIGHT (reveal content to the left / open drawers).
     */
    public static void swipeRight(AppiumDriver driver) {
        Dimension size = driver.manage().window().getSize();
        int startX = (int) (size.width * SWIPE_EDGE_FRACTION);
        int endX   = (int) (size.width * (1 - SWIPE_EDGE_FRACTION));
        int startY = (int) (size.height * SWIPE_CENTER_FRACTION);
        log.debug("Swiping RIGHT: ({},{}) → ({},{})", startX, startY, endX, startY);
        swipe(driver, startX, startY, endX, startY);
    }

    /**
     * Swipes within a specific container element (e.g., a list or carousel).
     *
     * @param driver    current AppiumDriver
     * @param container the scrollable container element
     * @param direction "up" | "down" | "left" | "right"
     */
    public static void swipeWithinElement(AppiumDriver driver, WebElement container, String direction) {
        int startX = container.getLocation().getX() + container.getSize().getWidth() / 2;
        int startY = container.getLocation().getY() + container.getSize().getHeight() / 2;
        int endX = startX;
        int endY = startY;

        switch (direction.toLowerCase()) {
            case "up":
                endY = container.getLocation().getY() + (int)(container.getSize().getHeight() * 0.1);
                break;
            case "down":
                endY = container.getLocation().getY() + (int)(container.getSize().getHeight() * 0.9);
                break;
            case "left":
                endX = container.getLocation().getX() + (int)(container.getSize().getWidth() * 0.1);
                break;
            case "right":
                endX = container.getLocation().getX() + (int)(container.getSize().getWidth() * 0.9);
                break;
        }
        swipe(driver, startX, startY, endX, endY);
    }

    /**
     * Core W3C swipe implementation using PointerInput.
     * Used by all higher-level swipe methods.
     */
    public static void swipe(AppiumDriver driver, int startX, int startY, int endX, int endY) {
        PointerInput finger = new PointerInput(PointerInput.Kind.TOUCH, "finger");
        Sequence swipeSeq = new Sequence(finger, 1)
            .addAction(finger.createPointerMove(Duration.ZERO, PointerInput.Origin.viewport(), startX, startY))
            .addAction(finger.createPointerDown(PointerInput.MouseButton.LEFT.asArg()))
            .addAction(finger.createPointerMove(Duration.ofMillis(SWIPE_DURATION_MS),
                                                PointerInput.Origin.viewport(), endX, endY))
            .addAction(finger.createPointerUp(PointerInput.MouseButton.LEFT.asArg()));
        driver.perform(Arrays.asList(swipeSeq));
    }

    // ------------------------------------------------------------------ //
    //  Scroll to Element                                                   //
    // ------------------------------------------------------------------ //

    /**
     * Scrolls until the element with the given accessibility ID text is visible.
     * Uses the UiScrollable strategy for Android; falls back to swipe-until-visible for iOS.
     *
     * @param driver      current AppiumDriver
     * @param elementText exact text / accessibility ID to scroll to
     * @param maxSwipes   maximum number of swipes before giving up
     * @return true if element found and now visible
     */
    public static boolean scrollToElement(AppiumDriver driver, String elementText, int maxSwipes) {
        log.debug("Scrolling to element with text: '{}'", elementText);

        if (ConfigReader.isAndroid()) {
            // Android: use UiScrollable for efficient native scroll
            return scrollAndroid(driver, elementText);
        } else {
            // iOS: swipe up repeatedly until element appears
            return swipeUntilVisible(driver, elementText, maxSwipes);
        }
    }

    /**
     * Android-specific scroll using UiScrollable (most reliable on Android).
     */
    private static boolean scrollAndroid(AppiumDriver driver, String text) {
        try {
            Map<String, Object> scrollObject = new HashMap<>();
            scrollObject.put("strategy", "-android uiautomator");
            scrollObject.put("selector",
                "new UiScrollable(new UiSelector().scrollable(true)).scrollIntoView(" +
                "new UiSelector().text(\"" + text + "\"))");
            driver.findElement(
                io.appium.java_client.MobileBy.AndroidUIAutomator(
                    "new UiScrollable(new UiSelector().scrollable(true)).scrollIntoView(" +
                    "new UiSelector().text(\"" + text + "\"))"));
            log.info("Scrolled to element: '{}'", text);
            return true;
        } catch (Exception e) {
            log.warn("UiScrollable could not find element: '{}'. Error: {}", text, e.getMessage());
            return false;
        }
    }

    /**
     * iOS (and Android fallback): repeatedly swipe up until element is visible.
     */
    private static boolean swipeUntilVisible(AppiumDriver driver, String accessibilityId, int maxSwipes) {
        for (int i = 0; i < maxSwipes; i++) {
            try {
                WebElement element = driver.findElement(
                    io.appium.java_client.MobileBy.AccessibilityId(accessibilityId));
                if (element.isDisplayed()) {
                    log.info("Element '{}' found after {} swipe(s)", accessibilityId, i);
                    return true;
                }
            } catch (Exception ignored) {
                // Element not yet in view — keep swiping
            }
            swipeUp(driver);
        }
        log.warn("Element '{}' not found after {} swipes", accessibilityId, maxSwipes);
        return false;
    }

    // ------------------------------------------------------------------ //
    //  Double Tap                                                          //
    // ------------------------------------------------------------------ //

    /**
     * Double-taps an element (useful for zoom-in gestures).
     */
    public static void doubleTap(AppiumDriver driver, WebElement element) {
        log.debug("Double-tapping element");
        tap(driver, element);
        WaitUtils.hardPause(100);
        tap(driver, element);
    }
}
