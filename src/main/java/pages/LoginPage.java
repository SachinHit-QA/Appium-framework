package pages;

import io.appium.java_client.pagefactory.AndroidFindBy;
import io.appium.java_client.pagefactory.iOSXCUITFindBy;
import org.openqa.selenium.WebElement;

/**
 * LoginPage — Page Object for the Login screen.
 *
 * Element strategy:
 *  • @AndroidFindBy  → resolved on Android devices (resource-id / accessibility-id / xpath)
 *  • @iOSXCUITFindBy → resolved on iOS devices    (accessibility-id / class chain / predicate)
 *
 * Both annotations target the same Java field; AppiumFieldDecorator picks the right one
 * at runtime based on the active driver platform.
 *
 * Locators use accessibility-id (recommended) wherever possible for cross-platform parity.
 */
public class LoginPage extends BasePage {

    // ------------------------------------------------------------------ //
    //  Element declarations                                                //
    // ------------------------------------------------------------------ //

    /** Email / username input field */
    @AndroidFindBy(accessibility = "email_input")
    @iOSXCUITFindBy(accessibility = "email_input")
    private WebElement emailField;

    /** Password input field */
    @AndroidFindBy(accessibility = "password_input")
    @iOSXCUITFindBy(accessibility = "password_input")
    private WebElement passwordField;

    /** Primary login submit button */
    @AndroidFindBy(accessibility = "login_button")
    @iOSXCUITFindBy(accessibility = "login_button")
    private WebElement loginButton;

    /** "Forgot Password?" link */
    @AndroidFindBy(accessibility = "forgot_password_link")
    @iOSXCUITFindBy(accessibility = "forgot_password_link")
    private WebElement forgotPasswordLink;

    /** "Sign Up" / registration link */
    @AndroidFindBy(accessibility = "sign_up_link")
    @iOSXCUITFindBy(accessibility = "sign_up_link")
    private WebElement signUpLink;

    /** Inline validation error label (appears below email or password fields) */
    @AndroidFindBy(accessibility = "validation_error_label")
    @iOSXCUITFindBy(accessibility = "validation_error_label")
    private WebElement validationErrorLabel;

    /** Toast / snackbar for server-side errors ("Invalid credentials") */
    @AndroidFindBy(xpath = "//android.widget.Toast")
    @iOSXCUITFindBy(accessibility = "error_toast")
    private WebElement errorToast;

    /** "Remember Me" toggle/checkbox */
    @AndroidFindBy(accessibility = "remember_me_toggle")
    @iOSXCUITFindBy(accessibility = "remember_me_toggle")
    private WebElement rememberMeToggle;

    // ------------------------------------------------------------------ //
    //  Page Actions                                                        //
    // ------------------------------------------------------------------ //

    /**
     * Types the provided email into the email input field.
     *
     * @param email email address string
     * @return this LoginPage (fluent chaining)
     */
    public LoginPage enterEmail(String email) {
        log.info("Entering email: '{}'", email);
        type(emailField, email);
        hideKeyboard();
        return this;
    }

    /**
     * Types the provided password into the password input field.
     *
     * @param password password string
     * @return this LoginPage (fluent chaining)
     */
    public LoginPage enterPassword(String password) {
        log.info("Entering password: [REDACTED]");
        type(passwordField, password);
        hideKeyboard();
        return this;
    }

    /**
     * Taps the Login button.
     * Returns a HomePage because a successful login should navigate there.
     *
     * @return new HomePage instance
     */
    public HomePage tapLoginButton() {
        log.info("Tapping Login button");
        click(loginButton);
        return new HomePage();
    }

    /**
     * Performs a full login flow (email + password + submit).
     *
     * @param email    user email
     * @param password user password
     * @return HomePage if login succeeds
     */
    public HomePage login(String email, String password) {
        log.info("Performing login for user: '{}'", email);
        enterEmail(email);
        enterPassword(password);
        return tapLoginButton();
    }

    /**
     * Attempts login and stays on LoginPage (for negative-path tests
     * where we expect validation errors, not navigation).
     *
     * @param email    user email
     * @param password user password
     * @return this LoginPage
     */
    public LoginPage attemptInvalidLogin(String email, String password) {
        log.info("Attempting invalid login for: '{}'", email);
        enterEmail(email);
        enterPassword(password);
        click(loginButton);
        return this;
    }

    /**
     * Taps the "Forgot Password?" link.
     *
     * @return this LoginPage (password reset flow typically stays on or near login)
     */
    public LoginPage tapForgotPassword() {
        log.info("Tapping Forgot Password");
        click(forgotPasswordLink);
        return this;
    }

    /**
     * Toggles the "Remember Me" checkbox.
     *
     * @return this LoginPage (fluent chaining)
     */
    public LoginPage toggleRememberMe() {
        log.info("Toggling Remember Me");
        click(rememberMeToggle);
        return this;
    }

    // ------------------------------------------------------------------ //
    //  Assertions / State Queries                                          //
    // ------------------------------------------------------------------ //

    /**
     * Returns true if the login screen is currently visible.
     * Used as a precondition check in tests.
     */
    public boolean isLoginScreenVisible() {
        return isDisplayed(emailField) && isDisplayed(loginButton);
    }

    /**
     * Returns the current validation error message text.
     * Use after an invalid login attempt.
     *
     * @return validation error text, or empty string if no error is shown
     */
    public String getValidationErrorText() {
        try {
            return getText(validationErrorLabel);
        } catch (Exception e) {
            log.debug("No validation error label visible: {}", e.getMessage());
            return "";
        }
    }

    /**
     * Returns the error toast / snackbar text (server-side error messages).
     *
     * @return error message text, or empty string if no toast is visible
     */
    public String getErrorToastText() {
        try {
            return getText(errorToast);
        } catch (Exception e) {
            log.debug("No error toast visible: {}", e.getMessage());
            return "";
        }
    }

    /**
     * Returns true if the "Remember Me" toggle is currently checked/selected.
     */
    public boolean isRememberMeChecked() {
        String checked = getAttribute(rememberMeToggle, "checked");
        return "true".equalsIgnoreCase(checked);
    }

    /**
     * Returns the current text inside the email field (useful for pre-fill assertions).
     */
    public String getEmailFieldText() {
        String value = getAttribute(emailField, "text");
        if (value == null || value.isEmpty()) {
            value = getAttribute(emailField, "value"); // iOS fallback
        }
        return value != null ? value : "";
    }
}
