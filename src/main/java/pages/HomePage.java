package pages;

import io.appium.java_client.pagefactory.AndroidFindBy;
import io.appium.java_client.pagefactory.iOSXCUITFindBy;
import org.openqa.selenium.WebElement;

import java.util.List;

/**
 * HomePage — Page Object for the main home/dashboard screen shown after login.
 *
 * Covers:
 *  • Header greeting / user avatar.
 *  • Navigation items (bottom tab bar or side drawer).
 *  • Primary content area (feed, cards, list).
 *  • Floating Action Button (FAB) for create actions.
 */
public class HomePage extends BasePage {

    // ------------------------------------------------------------------ //
    //  Element declarations                                                //
    // ------------------------------------------------------------------ //

    /** Welcome / greeting text at the top of the home screen */
    @AndroidFindBy(accessibility = "welcome_message")
    @iOSXCUITFindBy(accessibility = "welcome_message")
    private WebElement welcomeMessage;

    /** User avatar / profile picture in the header */
    @AndroidFindBy(accessibility = "user_avatar")
    @iOSXCUITFindBy(accessibility = "user_avatar")
    private WebElement userAvatar;

    /** Settings navigation icon (top-right or bottom tab) */
    @AndroidFindBy(accessibility = "settings_nav_item")
    @iOSXCUITFindBy(accessibility = "settings_nav_item")
    private WebElement settingsNavItem;

    /** Search bar / icon */
    @AndroidFindBy(accessibility = "search_bar")
    @iOSXCUITFindBy(accessibility = "search_bar")
    private WebElement searchBar;

    /** Floating Action Button (create new item) */
    @AndroidFindBy(accessibility = "fab_create")
    @iOSXCUITFindBy(accessibility = "fab_create")
    private WebElement fabCreateButton;

    /** Notification bell icon */
    @AndroidFindBy(accessibility = "notification_icon")
    @iOSXCUITFindBy(accessibility = "notification_icon")
    private WebElement notificationIcon;

    /** Notification badge (unread count indicator) */
    @AndroidFindBy(accessibility = "notification_badge")
    @iOSXCUITFindBy(accessibility = "notification_badge")
    private WebElement notificationBadge;

    /** List/feed of content cards on the home screen */
    @AndroidFindBy(accessibility = "content_card")
    @iOSXCUITFindBy(accessibility = "content_card")
    private List<WebElement> contentCards;

    /** "Load More" / pagination button at the bottom of the feed */
    @AndroidFindBy(accessibility = "load_more_button")
    @iOSXCUITFindBy(accessibility = "load_more_button")
    private WebElement loadMoreButton;

    /** Bottom navigation: Home tab */
    @AndroidFindBy(accessibility = "bottom_nav_home")
    @iOSXCUITFindBy(accessibility = "bottom_nav_home")
    private WebElement bottomNavHome;

    /** Bottom navigation: Profile tab */
    @AndroidFindBy(accessibility = "bottom_nav_profile")
    @iOSXCUITFindBy(accessibility = "bottom_nav_profile")
    private WebElement bottomNavProfile;

    // ------------------------------------------------------------------ //
    //  Page Actions                                                        //
    // ------------------------------------------------------------------ //

    /**
     * Navigates to the Settings screen via the settings nav item.
     *
     * @return new SettingsPage instance
     */
    public SettingsPage navigateToSettings() {
        log.info("Navigating to Settings");
        click(settingsNavItem);
        return new SettingsPage();
    }

    /**
     * Taps the search bar to open the search screen.
     *
     * @return this HomePage (search is inline or overlay)
     */
    public HomePage tapSearchBar() {
        log.info("Tapping Search bar");
        click(searchBar);
        return this;
    }

    /**
     * Types a query into the search bar.
     *
     * @param query search text
     * @return this HomePage (fluent chaining)
     */
    public HomePage search(String query) {
        log.info("Searching for: '{}'", query);
        click(searchBar);
        type(searchBar, query);
        hideKeyboard();
        return this;
    }

    /**
     * Taps the Floating Action Button to create a new item.
     *
     * @return this HomePage (actual navigation depends on app)
     */
    public HomePage tapCreateButton() {
        log.info("Tapping FAB create button");
        click(fabCreateButton);
        return this;
    }

    /**
     * Taps the notification icon to open notifications panel.
     *
     * @return this HomePage (fluent chaining)
     */
    public HomePage tapNotificationIcon() {
        log.info("Tapping notification icon");
        click(notificationIcon);
        return this;
    }

    /**
     * Taps the user avatar to open the profile screen.
     *
     * @return this HomePage (fluent chaining)
     */
    public HomePage tapUserAvatar() {
        log.info("Tapping user avatar");
        click(userAvatar);
        return this;
    }

    /**
     * Scrolls down the content feed and taps "Load More" if available.
     *
     * @return this HomePage
     */
    public HomePage loadMoreContent() {
        log.info("Scrolling to load more content");
        swipeUp();
        try {
            if (isDisplayed(loadMoreButton)) {
                click(loadMoreButton);
                log.info("Tapped Load More button");
            }
        } catch (Exception e) {
            log.debug("Load More button not visible: {}", e.getMessage());
        }
        return this;
    }

    /**
     * Taps the content card at the given index.
     *
     * @param index 0-based index into the content card list
     * @return this HomePage
     */
    public HomePage tapContentCard(int index) {
        log.info("Tapping content card at index {}", index);
        if (contentCards == null || contentCards.isEmpty()) {
            throw new RuntimeException("No content cards found on HomePage");
        }
        if (index >= contentCards.size()) {
            throw new IndexOutOfBoundsException(
                "Content card index " + index + " out of bounds (size=" + contentCards.size() + ")");
        }
        click(contentCards.get(index));
        return this;
    }

    // ------------------------------------------------------------------ //
    //  State Queries                                                       //
    // ------------------------------------------------------------------ //

    /**
     * Returns true when the home screen is visible (greeting and FAB both present).
     */
    public boolean isHomeScreenVisible() {
        return isDisplayed(welcomeMessage) && isDisplayed(fabCreateButton);
    }

    /**
     * Returns the welcome/greeting text shown to the logged-in user.
     *
     * @return greeting string (e.g. "Welcome back, Alice!")
     */
    public String getWelcomeMessage() {
        return getText(welcomeMessage);
    }

    /**
     * Returns the number of content cards currently visible.
     */
    public int getContentCardCount() {
        return contentCards != null ? contentCards.size() : 0;
    }

    /**
     * Returns true if the notification badge (unread indicator) is displayed.
     */
    public boolean isNotificationBadgeVisible() {
        return isDisplayed(notificationBadge);
    }

    /**
     * Returns the notification badge count text (e.g. "3" or "99+").
     */
    public String getNotificationCount() {
        try {
            return getText(notificationBadge);
        } catch (Exception e) {
            return "0";
        }
    }
}
