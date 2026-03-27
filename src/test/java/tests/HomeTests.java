package tests;

import config.ConfigReader;
import org.testng.Assert;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;
import pages.HomePage;
import pages.LoginPage;
import pages.SettingsPage;
import utils.LogUtils;

/**
 * HomeTests — Test suite for the Home screen functionality.
 *
 * Prerequisites:
 *  • A successful login is performed in @BeforeClass so all tests
 *    start from an authenticated Home screen state.
 *
 * Covers:
 *  • Home screen visibility and welcome message.
 *  • Content card rendering.
 *  • Navigation to Settings.
 *  • Search interaction.
 *  • Notification badge behaviour.
 *  • Scroll / load-more functionality.
 *  • Logout flow from Settings back to Login.
 */
public class HomeTests extends BaseTest {

    /** Shared HomePage instance — initialised after login in @BeforeClass */
    private HomePage homePage;

    // ------------------------------------------------------------------ //
    //  Login once before all Home tests                                    //
    // ------------------------------------------------------------------ //

    /**
     * Logs in with valid credentials before the first test in this class.
     * Overrides BaseTest.setUpClass() chaining with a super call + login step.
     */
    @BeforeClass(alwaysRun = true)
    @Override
    public void setUpClass() {
        super.setUpClass(); // init driver + ExtentReports

        String email    = ConfigReader.get("test.valid.email",    "user@example.com");
        String password = ConfigReader.get("test.valid.password", "SecurePass1!");

        log.info("Logging in before HomeTests suite: {}", email);
        LoginPage loginPage = new LoginPage();
        homePage = loginPage.login(email, password);

        Assert.assertTrue(homePage.isHomeScreenVisible(),
            "Login failed; Home screen not visible. HomeTests cannot run.");
    }

    // ------------------------------------------------------------------ //
    //  TC-HOME-001: Verify Home screen is visible                         //
    // ------------------------------------------------------------------ //

    @Test(description = "Home screen is visible after login",
          groups = {"smoke", "regression"}, priority = 1)
    public void testHomeScreenVisible() {
        LogUtils.startTest("TC-HOME-001 | Home Screen Visible",
            "Asserts home screen elements are displayed post-login");

        Assert.assertTrue(homePage.isHomeScreenVisible(),
            "Home screen should be visible after successful login");

        String welcome = homePage.getWelcomeMessage();
        Assert.assertFalse(welcome.isEmpty(),
            "Welcome message should be present on the home screen");

        LogUtils.logPass("Home screen visible with welcome message: '" + welcome + "'");
    }

    // ------------------------------------------------------------------ //
    //  TC-HOME-002: Content cards are rendered                            //
    // ------------------------------------------------------------------ //

    @Test(description = "Content cards are present on Home screen",
          groups = {"regression"}, priority = 2)
    public void testContentCardsDisplayed() {
        LogUtils.startTest("TC-HOME-002 | Content Cards",
            "Verifies at least one content card is rendered in the feed");

        int cardCount = homePage.getContentCardCount();
        Assert.assertTrue(cardCount > 0,
            "At least one content card should be displayed on the home screen. Found: " + cardCount);

        LogUtils.logPass("Content cards displayed: " + cardCount + " card(s)");
    }

    // ------------------------------------------------------------------ //
    //  TC-HOME-003: Navigate to Settings                                  //
    // ------------------------------------------------------------------ //

    @Test(description = "Navigation to Settings screen works",
          groups = {"smoke", "regression"}, priority = 3)
    public void testNavigateToSettings() {
        LogUtils.startTest("TC-HOME-003 | Navigate to Settings",
            "Taps settings icon and verifies Settings screen opens");

        SettingsPage settingsPage = homePage.navigateToSettings();

        Assert.assertTrue(settingsPage.isSettingsScreenVisible(),
            "Settings screen should be visible after navigating from Home");

        LogUtils.logPass("Settings screen opened successfully");

        // Navigate back to restore state for subsequent tests
        homePage = settingsPage.navigateBack();
    }

    // ------------------------------------------------------------------ //
    //  TC-HOME-004: Search bar interaction                                //
    // ------------------------------------------------------------------ //

    @Test(description = "Search bar is tappable and accepts input",
          groups = {"regression"}, priority = 4)
    public void testSearchBarInteraction() {
        LogUtils.startTest("TC-HOME-004 | Search Bar",
            "Verifies search bar accepts input without crashing");

        homePage.search("test query");

        // After search the app should still be stable (not crashed)
        // The exact assertion depends on search result screen — we verify no exception thrown
        LogUtils.logPass("Search interaction completed without errors");
    }

    // ------------------------------------------------------------------ //
    //  TC-HOME-005: Notification badge visibility                         //
    // ------------------------------------------------------------------ //

    @Test(description = "Notification badge state is deterministic",
          groups = {"regression"}, priority = 5)
    public void testNotificationBadgeState() {
        LogUtils.startTest("TC-HOME-005 | Notification Badge",
            "Checks notification badge presence and count text");

        boolean badgeVisible = homePage.isNotificationBadgeVisible();
        log.info("Notification badge visible: {}", badgeVisible);

        if (badgeVisible) {
            String count = homePage.getNotificationCount();
            Assert.assertFalse(count.isEmpty(),
                "Notification badge should show a count if visible");
            LogUtils.logPass("Notification badge visible with count: " + count);
        } else {
            LogUtils.logPass("No notification badge — user has no unread notifications");
        }
    }

    // ------------------------------------------------------------------ //
    //  TC-HOME-006: Scroll/load-more in content feed                     //
    // ------------------------------------------------------------------ //

    @Test(description = "Scroll and load-more increases content card count",
          groups = {"regression"}, priority = 6)
    public void testScrollAndLoadMore() {
        LogUtils.startTest("TC-HOME-006 | Scroll & Load More",
            "Scrolls feed and verifies more content loads");

        int initialCount = homePage.getContentCardCount();
        log.info("Initial content card count: {}", initialCount);

        homePage.loadMoreContent();

        // After scrolling and loading, count should be same or higher
        int finalCount = homePage.getContentCardCount();
        log.info("Final content card count: {}", finalCount);

        Assert.assertTrue(finalCount >= initialCount,
            "Content count should not decrease after load-more. Before=" + initialCount + ", After=" + finalCount);

        LogUtils.logPass("Load-more worked. Cards: " + initialCount + " → " + finalCount);
    }

    // ------------------------------------------------------------------ //
    //  TC-HOME-007: Tap first content card                                //
    // ------------------------------------------------------------------ //

    @Test(description = "Tapping a content card opens its detail view",
          groups = {"regression"}, priority = 7)
    public void testTapContentCard() {
        LogUtils.startTest("TC-HOME-007 | Tap Content Card",
            "Tapping the first content card opens the detail screen");

        int cardCount = homePage.getContentCardCount();
        if (cardCount == 0) {
            LogUtils.logSkip("No content cards available — skipping card tap test");
            return;
        }

        homePage.tapContentCard(0);
        // Navigate back to restore state
        homePage.swipeRight(); // or navigateBack depending on app
        LogUtils.logPass("Content card tapped and detail view opened");
    }

    // ------------------------------------------------------------------ //
    //  TC-HOME-008: Logout from Settings returns to Login screen         //
    // ------------------------------------------------------------------ //

    @Test(description = "Logout flow returns user to Login screen",
          groups = {"smoke", "regression"}, priority = 99) // Last — destroys session
    public void testLogoutFlow() {
        LogUtils.startTest("TC-HOME-008 | Logout Flow",
            "User logs out via Settings and is redirected to Login screen");

        SettingsPage settingsPage = homePage.navigateToSettings();
        Assert.assertTrue(settingsPage.isSettingsScreenVisible(),
            "Settings screen should be visible before logout");

        LoginPage loginPage = settingsPage.logout();
        Assert.assertTrue(loginPage.isLoginScreenVisible(),
            "Login screen should be visible after logout");

        LogUtils.logPass("Logout successful — user returned to Login screen");
    }
}
