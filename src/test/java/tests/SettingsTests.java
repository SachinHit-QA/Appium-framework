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
 * SettingsTests — Test suite for the Settings / Profile screen.
 *
 * Prerequisites:
 *  • Login is performed in @BeforeClass.
 *  • Navigation to Settings is performed in @BeforeClass so all tests
 *    begin on the Settings screen.
 */
public class SettingsTests extends BaseTest {

    private SettingsPage settingsPage;

    @BeforeClass(alwaysRun = true)
    @Override
    public void setUpClass() {
        super.setUpClass();

        String email    = ConfigReader.get("test.valid.email",    "user@example.com");
        String password = ConfigReader.get("test.valid.password", "SecurePass1!");

        log.info("Logging in and navigating to Settings before SettingsTests");
        LoginPage loginPage = new LoginPage();
        HomePage  homePage  = loginPage.login(email, password);
        Assert.assertTrue(homePage.isHomeScreenVisible(), "Login failed — SettingsTests cannot proceed");

        settingsPage = homePage.navigateToSettings();
        Assert.assertTrue(settingsPage.isSettingsScreenVisible(),
            "Settings screen not visible — SettingsTests cannot proceed");
    }

    // ------------------------------------------------------------------ //
    //  TC-SETTINGS-001: Settings screen visibility                        //
    // ------------------------------------------------------------------ //

    @Test(description = "Settings screen opens and key elements are visible",
          groups = {"smoke", "regression"}, priority = 1)
    public void testSettingsScreenVisible() {
        LogUtils.startTest("TC-SETTINGS-001 | Settings Screen Visible",
            "Verifies the settings screen is properly rendered");

        Assert.assertTrue(settingsPage.isSettingsScreenVisible(),
            "Settings screen should be visible with key elements present");

        LogUtils.logPass("Settings screen visible and all key elements present");
    }

    // ------------------------------------------------------------------ //
    //  TC-SETTINGS-002: Profile email is displayed                        //
    // ------------------------------------------------------------------ //

    @Test(description = "Profile email is shown on Settings screen",
          groups = {"regression"}, priority = 2)
    public void testProfileEmailDisplayed() {
        LogUtils.startTest("TC-SETTINGS-002 | Profile Email",
            "Profile email should match the logged-in user's email");

        String email = settingsPage.getProfileEmail();
        Assert.assertFalse(email.isEmpty(), "Profile email should not be empty on Settings screen");
        LogUtils.logPass("Profile email displayed: '" + email + "'");
    }

    // ------------------------------------------------------------------ //
    //  TC-SETTINGS-003: Update display name                               //
    // ------------------------------------------------------------------ //

    @Test(description = "Display name can be updated and saved",
          groups = {"regression"}, priority = 3)
    public void testUpdateDisplayName() {
        LogUtils.startTest("TC-SETTINGS-003 | Update Display Name",
            "User updates display name and saves successfully");

        String newName = "Automation Tester " + System.currentTimeMillis();
        settingsPage.updateDisplayName(newName)
                    .saveChanges();

        Assert.assertTrue(settingsPage.isSavedBannerVisible(),
            "Success banner should appear after saving changes");

        LogUtils.logPass("Display name updated to: '" + newName + "'");
    }

    // ------------------------------------------------------------------ //
    //  TC-SETTINGS-004: Toggle notifications                              //
    // ------------------------------------------------------------------ //

    @Test(description = "Notifications toggle changes state on tap",
          groups = {"regression"}, priority = 4)
    public void testNotificationsToggle() {
        LogUtils.startTest("TC-SETTINGS-004 | Notifications Toggle",
            "Toggling notifications changes the switch state");

        boolean before = settingsPage.areNotificationsEnabled();
        settingsPage.toggleNotifications();
        boolean after = settingsPage.areNotificationsEnabled();

        Assert.assertNotEquals(before, after,
            "Notifications toggle state should change after tapping. Before=" + before + ", After=" + after);

        // Restore original state
        settingsPage.toggleNotifications();

        LogUtils.logPass("Notifications toggled: " + before + " → " + after + " (restored)");
    }

    // ------------------------------------------------------------------ //
    //  TC-SETTINGS-005: Toggle dark mode                                  //
    // ------------------------------------------------------------------ //

    @Test(description = "Dark mode toggle changes state on tap",
          groups = {"regression"}, priority = 5)
    public void testDarkModeToggle() {
        LogUtils.startTest("TC-SETTINGS-005 | Dark Mode Toggle",
            "Dark mode toggle changes the switch state");

        boolean before = settingsPage.isDarkModeEnabled();
        settingsPage.toggleDarkMode();
        boolean after = settingsPage.isDarkModeEnabled();

        Assert.assertNotEquals(before, after,
            "Dark mode toggle state should change. Before=" + before + ", After=" + after);

        // Restore original state
        settingsPage.toggleDarkMode();

        LogUtils.logPass("Dark mode toggled: " + before + " → " + after + " (restored)");
    }

    // ------------------------------------------------------------------ //
    //  TC-SETTINGS-006: Cancel logout stays on Settings                   //
    // ------------------------------------------------------------------ //

    @Test(description = "Cancelling logout keeps user on Settings screen",
          groups = {"regression"}, priority = 6)
    public void testCancelLogoutRemainsOnSettings() {
        LogUtils.startTest("TC-SETTINGS-006 | Cancel Logout",
            "Tapping Cancel on logout dialog keeps user logged in");

        settingsPage.cancelLogout();

        Assert.assertTrue(settingsPage.isSettingsScreenVisible(),
            "Settings screen should still be visible after cancelling logout");

        LogUtils.logPass("Cancel logout confirmed — user remains on Settings screen");
    }
}
