package pages;

import io.appium.java_client.pagefactory.AndroidFindBy;
import io.appium.java_client.pagefactory.iOSXCUITFindBy;
import org.openqa.selenium.WebElement;

/**
 * SettingsPage — Page Object for the app Settings / Profile screen.
 *
 * Covers:
 *  • Profile information (display name, email).
 *  • Notification preferences toggle.
 *  • Theme selection (light / dark mode).
 *  • Logout action.
 *  • Account deletion.
 */
public class SettingsPage extends BasePage {

    // ------------------------------------------------------------------ //
    //  Element declarations                                                //
    // ------------------------------------------------------------------ //

    /** Back/close button at the top of Settings */
    @AndroidFindBy(accessibility = "settings_back_button")
    @iOSXCUITFindBy(accessibility = "settings_back_button")
    private WebElement backButton;

    /** Profile display name field */
    @AndroidFindBy(accessibility = "profile_display_name")
    @iOSXCUITFindBy(accessibility = "profile_display_name")
    private WebElement displayNameField;

    /** Profile email (read-only text, not input) */
    @AndroidFindBy(accessibility = "profile_email_label")
    @iOSXCUITFindBy(accessibility = "profile_email_label")
    private WebElement emailLabel;

    /** Push notifications toggle */
    @AndroidFindBy(accessibility = "notifications_toggle")
    @iOSXCUITFindBy(accessibility = "notifications_toggle")
    private WebElement notificationsToggle;

    /** Dark mode toggle */
    @AndroidFindBy(accessibility = "dark_mode_toggle")
    @iOSXCUITFindBy(accessibility = "dark_mode_toggle")
    private WebElement darkModeToggle;

    /** Language selector */
    @AndroidFindBy(accessibility = "language_selector")
    @iOSXCUITFindBy(accessibility = "language_selector")
    private WebElement languageSelector;

    /** "Save Changes" button */
    @AndroidFindBy(accessibility = "save_changes_button")
    @iOSXCUITFindBy(accessibility = "save_changes_button")
    private WebElement saveChangesButton;

    /** "Log Out" button */
    @AndroidFindBy(accessibility = "logout_button")
    @iOSXCUITFindBy(accessibility = "logout_button")
    private WebElement logoutButton;

    /** Logout confirmation dialog — Confirm button */
    @AndroidFindBy(accessibility = "logout_confirm_button")
    @iOSXCUITFindBy(accessibility = "logout_confirm_button")
    private WebElement logoutConfirmButton;

    /** Logout confirmation dialog — Cancel button */
    @AndroidFindBy(accessibility = "logout_cancel_button")
    @iOSXCUITFindBy(accessibility = "logout_cancel_button")
    private WebElement logoutCancelButton;

    /** "Delete Account" option */
    @AndroidFindBy(accessibility = "delete_account_option")
    @iOSXCUITFindBy(accessibility = "delete_account_option")
    private WebElement deleteAccountOption;

    /** Success/saved banner */
    @AndroidFindBy(accessibility = "settings_saved_banner")
    @iOSXCUITFindBy(accessibility = "settings_saved_banner")
    private WebElement savedBanner;

    // ------------------------------------------------------------------ //
    //  Page Actions                                                        //
    // ------------------------------------------------------------------ //

    /**
     * Navigates back to the previous screen (Home).
     *
     * @return new HomePage instance
     */
    public HomePage navigateBack() {
        log.info("Navigating back from Settings");
        click(backButton);
        return new HomePage();
    }

    /**
     * Updates the profile display name.
     *
     * @param name new display name
     * @return this SettingsPage (fluent chaining)
     */
    public SettingsPage updateDisplayName(String name) {
        log.info("Updating display name to '{}'", name);
        type(displayNameField, name);
        hideKeyboard();
        return this;
    }

    /**
     * Toggles push notifications on or off.
     *
     * @return this SettingsPage (fluent chaining)
     */
    public SettingsPage toggleNotifications() {
        log.info("Toggling notifications");
        click(notificationsToggle);
        return this;
    }

    /**
     * Toggles dark mode on or off.
     *
     * @return this SettingsPage (fluent chaining)
     */
    public SettingsPage toggleDarkMode() {
        log.info("Toggling dark mode");
        click(darkModeToggle);
        return this;
    }

    /**
     * Taps Save Changes to persist settings.
     *
     * @return this SettingsPage (fluent chaining)
     */
    public SettingsPage saveChanges() {
        log.info("Saving settings changes");
        click(saveChangesButton);
        return this;
    }

    /**
     * Initiates logout: taps Logout, then confirms on the dialog.
     * Returns LoginPage because a successful logout navigates back to login.
     *
     * @return new LoginPage instance
     */
    public LoginPage logout() {
        log.info("Initiating logout");
        click(logoutButton);
        // Wait for confirmation dialog and confirm
        try {
            utils.WaitUtils.waitForClickability(driver, logoutConfirmButton).click();
            log.info("Logout confirmed");
        } catch (Exception e) {
            log.warn("Logout confirmation dialog not detected; proceeding. {}", e.getMessage());
        }
        return new LoginPage();
    }

    /**
     * Cancels the logout dialog (tests that "Cancel" keeps the user logged in).
     *
     * @return this SettingsPage
     */
    public SettingsPage cancelLogout() {
        log.info("Cancelling logout");
        click(logoutButton);
        click(logoutCancelButton);
        return this;
    }

    /**
     * Scrolls to and taps the Delete Account option (destructive action — use in isolated tests).
     *
     * @return this SettingsPage
     */
    public SettingsPage tapDeleteAccount() {
        log.info("Tapping Delete Account");
        scrollToText("Delete Account");
        click(deleteAccountOption);
        return this;
    }

    // ------------------------------------------------------------------ //
    //  State Queries                                                       //
    // ------------------------------------------------------------------ //

    /** Returns true when the Settings screen is visible */
    public boolean isSettingsScreenVisible() {
        return isDisplayed(notificationsToggle) && isDisplayed(logoutButton);
    }

    /** Returns the email currently shown in the profile section */
    public String getProfileEmail() {
        return getText(emailLabel);
    }

    /** Returns the current display name shown in the profile name field */
    public String getDisplayName() {
        return getAttribute(displayNameField, "text");
    }

    /** Returns true if notifications toggle is currently enabled */
    public boolean areNotificationsEnabled() {
        return "true".equalsIgnoreCase(getAttribute(notificationsToggle, "checked"));
    }

    /** Returns true if dark mode toggle is currently enabled */
    public boolean isDarkModeEnabled() {
        return "true".equalsIgnoreCase(getAttribute(darkModeToggle, "checked"));
    }

    /** Returns true if the "Settings saved" success banner is visible */
    public boolean isSavedBannerVisible() {
        return isDisplayed(savedBanner);
    }
}
