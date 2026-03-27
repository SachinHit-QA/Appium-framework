package pages;

import drivers.DriverFactory;
import io.appium.java_client.AppiumDriver;
import io.appium.java_client.pagefactory.AppiumFieldDecorator;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.PageFactory;
import utils.GestureUtils;
import utils.WaitUtils;

import java.time.Duration;

/**
 * BasePage — Abstract parent class for all Page Object classes.
 *
 * Responsibilities:
 *  • Initialise PageFactory with AppiumFieldDecorator (cross-platform element resolution).
 *  • Expose the current thread's AppiumDriver via DriverFactory.
 *  • Provide reusable helper methods (click, type, getText, swipe)
 *    so subclasses don't repeat boilerplate.
 */
public abstract class BasePage {

    protected final Logger log = LogManager.getLogger(getClass());

    /** Current thread's AppiumDriver — obtained from the thread-safe DriverFactory */
    protected final AppiumDriver driver;

    /**
     * Constructor — initialises PageFactory elements using AppiumFieldDecorator.
     * AppiumFieldDecorator supports both Android and iOS locator strategies
     * (@AndroidFindBy, @iOSXCUITFindBy, @FindBy) on the same element field.
     */
    public BasePage() {
        this.driver = DriverFactory.getDriver();
        // AppiumFieldDecorator resolves @FindBy / @AndroidFindBy / @iOSXCUITFindBy annotations
        PageFactory.initElements(new AppiumFieldDecorator(driver, Duration.ofSeconds(10)), this);
    }

    // ------------------------------------------------------------------ //
    //  Core Interactions                                                   //
    // ------------------------------------------------------------------ //

    /**
     * Waits for the element to be clickable, then clicks it.
     *
     * @param element target element
     */
    protected void click(WebElement element) {
        log.debug("Click → {}", elementDescription(element));
        WaitUtils.waitForClickability(driver, element).click();
    }

    /**
     * Clears the field and types the given text.
     * Handles null/empty values gracefully (logs and skips).
     *
     * @param element target input field
     * @param text    value to type
     */
    protected void type(WebElement element, String text) {
        if (text == null) {
            log.warn("Attempted to type null into element — skipping.");
            return;
        }
        log.debug("Type '{}' → {}", text, elementDescription(element));
        WaitUtils.waitForVisibility(driver, element);
        element.clear();
        element.sendKeys(text);
    }

    /**
     * Retrieves the visible text of an element.
     *
     * @param element target element
     * @return trimmed text content
     */
    protected String getText(WebElement element) {
        WaitUtils.waitForVisibility(driver, element);
        String text = element.getText();
        // iOS sometimes stores text in the "value" attribute
        if ((text == null || text.isEmpty()) && isIos()) {
            text = element.getAttribute("value");
        }
        log.debug("getText → '{}'", text);
        return text != null ? text.trim() : "";
    }

    /**
     * Returns true when the element is displayed on screen.
     *
     * @param element element to check
     * @return true if visible
     */
    protected boolean isDisplayed(WebElement element) {
        try {
            return element.isDisplayed();
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Returns the value of the given attribute for the element.
     */
    protected String getAttribute(WebElement element, String attribute) {
        WaitUtils.waitForVisibility(driver, element);
        return element.getAttribute(attribute);
    }

    // ------------------------------------------------------------------ //
    //  Gesture Delegates                                                   //
    // ------------------------------------------------------------------ //

    protected void swipeUp()                           { GestureUtils.swipeUp(driver); }
    protected void swipeDown()                         { GestureUtils.swipeDown(driver); }
    protected void swipeLeft()                         { GestureUtils.swipeLeft(driver); }
    protected void swipeRight()                        { GestureUtils.swipeRight(driver); }
    protected void tap(WebElement element)             { GestureUtils.tap(driver, element); }
    protected void longPress(WebElement el, long ms)   { GestureUtils.longPress(driver, el, ms); }

    protected boolean scrollToText(String text) {
        return GestureUtils.scrollToElement(driver, text, 5);
    }

    // ------------------------------------------------------------------ //
    //  Navigation Helpers                                                  //
    // ------------------------------------------------------------------ //

    /** Hides the soft keyboard (no-op if keyboard is not visible) */
    protected void hideKeyboard() {
        try {
            driver.hideKeyboard();
            log.debug("Keyboard hidden");
        } catch (Exception e) {
            log.debug("hideKeyboard had no effect (keyboard may not be visible): {}", e.getMessage());
        }
    }

    /** Navigates back using the device back button */
    protected void navigateBack() {
        log.debug("Navigating back");
        driver.navigate().back();
    }

    // ------------------------------------------------------------------ //
    //  Platform Detection                                                  //
    // ------------------------------------------------------------------ //

    protected boolean isAndroid() {
        return config.ConfigReader.isAndroid();
    }

    protected boolean isIos() {
        return config.ConfigReader.isIos();
    }

    // ------------------------------------------------------------------ //
    //  Internal helpers                                                    //
    // ------------------------------------------------------------------ //

    private String elementDescription(WebElement element) {
        try {
            return element.toString().replaceAll("\\s+", " ");
        } catch (Exception e) {
            return "<unknown element>";
        }
    }
}
