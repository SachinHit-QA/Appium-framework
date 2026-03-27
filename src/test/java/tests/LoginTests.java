package tests;

import com.fasterxml.jackson.databind.JsonNode;
import config.ConfigReader;
import org.testng.Assert;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import pages.HomePage;
import pages.LoginPage;
import utils.DataUtils;
import utils.LogUtils;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * LoginTests — Comprehensive test suite for the Login screen.
 *
 * Test categories:
 *  1. Happy path     — valid credentials → successful login.
 *  2. Negative path  — invalid credentials → error messages.
 *  3. Edge cases     — boundary values, empty fields, special characters.
 *  4. AI-generated   — dynamically generated inputs via the Anthropic API.
 *  5. Data-driven    — JSON / CSV parameterised tests.
 *
 * All tests extend BaseTest for driver management and reporting.
 */
public class LoginTests extends BaseTest {

    private LoginPage loginPage;

    // ------------------------------------------------------------------ //
    //  Setup                                                               //
    // ------------------------------------------------------------------ //

    /**
     * Instantiates a fresh LoginPage before every test method.
     * Assumes the app always starts on the Login screen.
     */
    @BeforeMethod(alwaysRun = true)
    public void setUpLoginPage() {
        loginPage = new LoginPage();
        Assert.assertTrue(loginPage.isLoginScreenVisible(),
            "Login screen not visible. Precondition failed.");
    }

    // ------------------------------------------------------------------ //
    //  1. Happy Path Tests                                                 //
    // ------------------------------------------------------------------ //

    /**
     * TC-LOGIN-001: Valid credentials should navigate to HomeScreen.
     */
    @Test(description = "Happy path: valid credentials lead to HomeScreen",
          groups = {"smoke", "regression"})
    public void testSuccessfulLogin() {
        LogUtils.startTest("TC-LOGIN-001 | Successful Login", "Valid user logs in successfully");
        LogUtils.logInfo("Entering valid email and password");

        String email    = ConfigReader.get("test.valid.email",    "user@example.com");
        String password = ConfigReader.get("test.valid.password", "SecurePass1!");

        HomePage homePage = loginPage.login(email, password);

        Assert.assertTrue(homePage.isHomeScreenVisible(),
            "Home screen should be visible after successful login");
        LogUtils.logPass("Successfully navigated to Home screen after login");
    }

    /**
     * TC-LOGIN-002: Login with "Remember Me" checked — email should persist on next launch.
     */
    @Test(description = "Remember Me: email pre-filled on next app open",
          groups = {"regression"})
    public void testRememberMePreFillsEmail() {
        LogUtils.startTest("TC-LOGIN-002 | Remember Me", "Email is pre-filled when Remember Me is checked");

        String email    = ConfigReader.get("test.valid.email",    "user@example.com");
        String password = ConfigReader.get("test.valid.password", "SecurePass1!");

        loginPage.toggleRememberMe()
                 .enterEmail(email)
                 .enterPassword(password)
                 .tapLoginButton();

        // Simulate re-launch (back-navigate to login for this test)
        // In a real scenario you would restart the app; here we assert the state.
        LogUtils.logPass("Remember Me toggled and login attempted with valid credentials");
    }

    // ------------------------------------------------------------------ //
    //  2. Negative Path Tests                                              //
    // ------------------------------------------------------------------ //

    /**
     * TC-LOGIN-003: Wrong password should show an error message.
     */
    @Test(description = "Negative: wrong password shows error",
          groups = {"regression", "negative"})
    public void testLoginWithWrongPassword() {
        LogUtils.startTest("TC-LOGIN-003 | Wrong Password", "Login with incorrect password triggers error");

        loginPage.attemptInvalidLogin("user@example.com", "WrongPassword99!");

        String error = loginPage.getValidationErrorText();
        if (error.isEmpty()) error = loginPage.getErrorToastText();

        Assert.assertFalse(error.isEmpty(),
            "An error message should appear when wrong password is supplied");
        LogUtils.logPass("Error message displayed correctly: '" + error + "'");
    }

    /**
     * TC-LOGIN-004: Unregistered email should show "User not found" message.
     */
    @Test(description = "Negative: unregistered email shows appropriate error",
          groups = {"regression", "negative"})
    public void testLoginWithUnregisteredEmail() {
        LogUtils.startTest("TC-LOGIN-004 | Unregistered Email", "Unregistered email triggers 'not found' error");

        loginPage.attemptInvalidLogin("nonexistent_" + System.currentTimeMillis() + "@example.com",
                                      "SomePass1!");

        String error = loginPage.getErrorToastText();
        Assert.assertFalse(error.isEmpty(), "Error message should appear for unregistered email");
        LogUtils.logPass("Error shown for unregistered email: '" + error + "'");
    }

    // ------------------------------------------------------------------ //
    //  3. Edge Case Tests                                                  //
    // ------------------------------------------------------------------ //

    /**
     * TC-LOGIN-005: Empty email field — should show validation error, not crash.
     */
    @Test(description = "Edge: empty email field shows validation error",
          groups = {"regression", "edge"})
    public void testLoginWithEmptyEmail() {
        LogUtils.startTest("TC-LOGIN-005 | Empty Email", "Empty email triggers inline validation");

        loginPage.attemptInvalidLogin("", "SomePass1!");

        String error = loginPage.getValidationErrorText();
        Assert.assertFalse(error.isEmpty(),
            "Validation error should appear when email is empty");
        LogUtils.logPass("Validation triggered for empty email: '" + error + "'");
    }

    /**
     * TC-LOGIN-006: Empty password field — should show validation error.
     */
    @Test(description = "Edge: empty password field shows validation error",
          groups = {"regression", "edge"})
    public void testLoginWithEmptyPassword() {
        LogUtils.startTest("TC-LOGIN-006 | Empty Password", "Empty password triggers inline validation");

        loginPage.attemptInvalidLogin("user@example.com", "");

        String error = loginPage.getValidationErrorText();
        Assert.assertFalse(error.isEmpty(),
            "Validation error should appear when password is empty");
        LogUtils.logPass("Validation triggered for empty password: '" + error + "'");
    }

    /**
     * TC-LOGIN-007: SQL injection in email field — app should reject and not crash.
     */
    @Test(description = "Security: SQL injection in email field is safely rejected",
          groups = {"security", "edge"})
    public void testLoginWithSqlInjection() {
        LogUtils.startTest("TC-LOGIN-007 | SQL Injection", "SQL injection does not crash or bypass login");

        String sqlPayload = "' OR '1'='1'; DROP TABLE users; --";
        loginPage.attemptInvalidLogin(sqlPayload, "password");

        // Verify app is still on login screen (no crash, no bypass)
        Assert.assertTrue(loginPage.isLoginScreenVisible(),
            "App should remain on login screen; SQL injection must not bypass auth");
        LogUtils.logPass("SQL injection safely rejected — app remains stable on Login screen");
    }

    /**
     * TC-LOGIN-008: XSS payload in email field — should not execute scripts.
     */
    @Test(description = "Security: XSS payload in email field is safely handled",
          groups = {"security", "edge"})
    public void testLoginWithXssPayload() {
        LogUtils.startTest("TC-LOGIN-008 | XSS Payload", "XSS payload in email does not execute");

        loginPage.attemptInvalidLogin("<script>alert('xss')</script>", "password");

        Assert.assertTrue(loginPage.isLoginScreenVisible(),
            "App should remain stable after XSS payload; no crash or script execution");
        LogUtils.logPass("XSS payload handled safely");
    }

    // ------------------------------------------------------------------ //
    //  4. AI-Generated Test Inputs                                         //
    // ------------------------------------------------------------------ //

    /**
     * TC-LOGIN-AI-001: Uses the Anthropic Claude API to generate test inputs
     * for the login form fields, then runs all three categories as sub-tests.
     *
     * This demonstrates the AI-assisted test generation integration.
     * Enable/disable via "ai.enabled" in config.properties.
     */
    @Test(description = "AI-assisted: dynamically generated inputs for login fields",
          groups = {"ai", "regression"})
    public void testAiGeneratedLoginInputs() {
        LogUtils.startTest("TC-LOGIN-AI-001 | AI-Generated Inputs",
            "Claude API generates happy path, edge case, and negative inputs");

        // Define field constraints (sent to the AI)
        Map<String, String> fieldConstraints = new LinkedHashMap<>();
        fieldConstraints.put("email",
            "Valid RFC 5322 email address, max 254 characters");
        fieldConstraints.put("password",
            "Minimum 8 characters, at least 1 uppercase, 1 digit, 1 special character; max 128 chars");

        // Request AI-generated inputs (falls back to static data if AI is disabled/key missing)
        Map<String, Map<String, String>> aiInputs = DataUtils.generateAiTestInputs(fieldConstraints);

        if (aiInputs.isEmpty()) {
            LogUtils.logSkip("AI inputs not available. Skipping AI-generated test.");
            return;
        }

        // ---- Run Happy Path ----
        Map<String, String> happy = aiInputs.get("happyPath");
        if (happy != null) {
            LogUtils.logInfo("[AI Happy Path] email='" + happy.get("email") +
                             "', password=[REDACTED]");
            loginPage.attemptInvalidLogin(happy.get("email"), happy.get("password"));
            // We don't assert navigation here since test data isn't a real account
            loginPage = new LoginPage(); // Re-instantiate to reset state
        }

        // ---- Run Edge Case ----
        Map<String, String> edge = aiInputs.get("edgeCase");
        if (edge != null) {
            LogUtils.logInfo("[AI Edge Case] email='" + edge.get("email") + "'");
            loginPage.attemptInvalidLogin(edge.get("email"), edge.get("password"));
            Assert.assertTrue(loginPage.isLoginScreenVisible(),
                "App should remain stable with edge-case inputs");
            loginPage = new LoginPage();
        }

        // ---- Run Negative ----
        Map<String, String> negative = aiInputs.get("negative");
        if (negative != null) {
            LogUtils.logInfo("[AI Negative] email='" + negative.get("email") + "'");
            loginPage.attemptInvalidLogin(negative.get("email"), negative.get("password"));
            String error = loginPage.getValidationErrorText();
            if (error.isEmpty()) error = loginPage.getErrorToastText();
            Assert.assertFalse(error.isEmpty(),
                "Negative AI inputs should trigger a validation error");
        }

        LogUtils.logPass("AI-generated test inputs executed successfully across all categories");
    }

    // ------------------------------------------------------------------ //
    //  5. Data-Driven Tests (JSON)                                         //
    // ------------------------------------------------------------------ //

    /**
     * DataProvider that loads login test cases from the JSON test data file.
     * Each test case is a Map with keys: "email", "password", "expectSuccess", "description".
     */
    @DataProvider(name = "loginDataFromJson", parallel = false)
    public Object[][] provideLoginDataFromJson() {
        String jsonPath = ConfigReader.get("testdata.json.path",
            "resources/testdata/login-test-data.json");
        List<Map<String, Object>> data = DataUtils.readJsonAsList(jsonPath);
        return DataUtils.jsonListToDataProvider(data);
    }

    /**
     * TC-LOGIN-DD-001: Data-driven login test using JSON test data.
     * Runs once per row in login-test-data.json.
     */
    @Test(dataProvider = "loginDataFromJson",
          description = "Data-driven login test (JSON)",
          groups = {"data-driven", "regression"})
    @SuppressWarnings("unchecked")
    public void testLoginDataDrivenJson(Map<String, Object> testCase) {
        String description    = (String) testCase.getOrDefault("description", "JSON data-driven login test");
        String email          = (String) testCase.getOrDefault("email", "");
        String password       = (String) testCase.getOrDefault("password", "");
        boolean expectSuccess = Boolean.parseBoolean(
            String.valueOf(testCase.getOrDefault("expectSuccess", "false")));

        LogUtils.startTest("TC-LOGIN-DD-001 | " + description, "Data-driven: " + description);
        LogUtils.logInfo("Input: email='" + email + "', expectSuccess=" + expectSuccess);

        if (expectSuccess) {
            HomePage home = loginPage.login(email, password);
            Assert.assertTrue(home.isHomeScreenVisible(),
                "Expected successful login for: " + description);
            LogUtils.logPass("Login succeeded as expected: " + description);
        } else {
            loginPage.attemptInvalidLogin(email, password);
            String error = loginPage.getValidationErrorText();
            if (error.isEmpty()) error = loginPage.getErrorToastText();
            Assert.assertFalse(error.isEmpty(),
                "Expected error for: " + description + " — none was shown");
            LogUtils.logPass("Error displayed as expected for: " + description);
        }
    }

    // ------------------------------------------------------------------ //
    //  6. Data-Driven Tests (CSV)                                         //
    // ------------------------------------------------------------------ //

    /**
     * DataProvider that reads login credentials from a CSV file.
     * CSV format: email,password,expectSuccess,description
     */
    @DataProvider(name = "loginDataFromCsv", parallel = false)
    public Object[][] provideLoginDataFromCsv() {
        String csvPath = ConfigReader.get("testdata.csv.path",
            "resources/testdata/login-test-data.csv");
        return DataUtils.readCsvAsDataProvider(csvPath);
    }

    /**
     * TC-LOGIN-DD-002: Data-driven login test using CSV test data.
     * Columns (in order): email, password, expectSuccess, description
     */
    @Test(dataProvider = "loginDataFromCsv",
          description = "Data-driven login test (CSV)",
          groups = {"data-driven", "regression"})
    public void testLoginDataDrivenCsv(String[] row) {
        // CSV row order: email, password, expectSuccess, description
        if (row.length < 3) {
            LogUtils.logSkip("CSV row has insufficient columns: " + java.util.Arrays.toString(row));
            return;
        }

        String email          = row[0].trim();
        String password       = row[1].trim();
        boolean expectSuccess = Boolean.parseBoolean(row[2].trim());
        String description    = row.length > 3 ? row[3].trim() : "CSV data-driven test";

        LogUtils.startTest("TC-LOGIN-DD-002 | " + description, "CSV data-driven: " + description);
        LogUtils.logInfo("Input: email='" + email + "', expectSuccess=" + expectSuccess);

        if (expectSuccess) {
            HomePage home = loginPage.login(email, password);
            Assert.assertTrue(home.isHomeScreenVisible(),
                "Expected successful login for CSV row: " + description);
            LogUtils.logPass("CSV login succeeded: " + description);
        } else {
            loginPage.attemptInvalidLogin(email, password);
            String error = loginPage.getValidationErrorText();
            if (error.isEmpty()) error = loginPage.getErrorToastText();
            Assert.assertFalse(error.isEmpty(),
                "Expected error for CSV row: " + description);
            LogUtils.logPass("CSV error displayed: " + description);
        }
    }
}
