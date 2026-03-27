# Appium + TestNG Mobile Automation Framework

A production-ready, cross-platform mobile test automation framework for **Android** (UiAutomator2) and **iOS** (XCUITest), featuring thread-safe parallel execution, AI-assisted test input generation, Page Object Model, and ExtentReports HTML reporting.

---

## Table of Contents
1. [Architecture](#architecture)
2. [Prerequisites](#prerequisites)
3. [Project Structure](#project-structure)
4. [Quick Start](#quick-start)
5. [Configuration](#configuration)
6. [Running Tests](#running-tests)
7. [Parallel Execution](#parallel-execution)
8. [AI-Generated Test Inputs](#ai-generated-test-inputs)
9. [Data-Driven Testing](#data-driven-testing)
10. [Reports & Screenshots](#reports--screenshots)
11. [CI/CD Integration](#cicd-integration)

---

## Architecture

```
┌─────────────────────────────────────────────────────┐
│                   Test Classes                       │
│  LoginTests  |  HomeTests  |  SettingsTests         │
└──────────────────────┬──────────────────────────────┘
                       │ extends
┌──────────────────────▼──────────────────────────────┐
│                   BaseTest                           │
│  @BeforeClass: DriverFactory.initDriver()           │
│  @AfterClass:  DriverFactory.quitDriver()           │
│  @AfterMethod: screenshot on failure                │
└──────────┬───────────────────────┬──────────────────┘
           │ uses                  │ uses
┌──────────▼────────┐   ┌──────────▼─────────────────┐
│   Page Objects    │   │        Utilities             │
│  BasePage         │   │  WaitUtils    GestureUtils   │
│  LoginPage        │   │  DataUtils    LogUtils       │
│  HomePage         │   └────────────────────────────┘
│  SettingsPage     │
└──────────┬────────┘
           │ uses
┌──────────▼────────────────────────────────────────┐
│              DriverFactory (ThreadLocal)            │
│  Android: AndroidDriver + UiAutomator2Options      │
│  iOS:     IOSDriver    + XCUITestOptions           │
└────────────────────────────────────────────────────┘
```

---

## Prerequisites

| Tool            | Version       | Notes                          |
|-----------------|---------------|--------------------------------|
| Java JDK        | 11+           | Set `JAVA_HOME`                |
| Maven           | 3.8+          | `mvn -version` to verify       |
| Node.js         | 18+           | Required for Appium server     |
| Appium          | 2.x           | `npm install -g appium`        |
| UiAutomator2    | latest        | `appium driver install uiautomator2` |
| XCUITest        | latest        | `appium driver install xcuitest` (macOS only) |
| Android SDK     | API 30+       | Set `ANDROID_HOME`             |
| Xcode           | 14+           | macOS only, for iOS            |

---

## Project Structure

```
appium-testng-framework/
├── pom.xml
├── resources/
│   ├── config.properties          ← All environment / device config
│   ├── log4j2.xml                 ← Logging configuration
│   ├── testdata/
│   │   ├── login-test-data.json   ← JSON data-driven test cases
│   │   └── login-test-data.csv    ← CSV data-driven test cases
│   └── app/
│       ├── sample-app.apk         ← Android build (place here)
│       └── sample-app.ipa         ← iOS build (place here)
├── src/
│   ├── main/java/
│   │   ├── config/
│   │   │   └── ConfigReader.java  ← Properties reader (JVM prop → file fallback)
│   │   ├── drivers/
│   │   │   └── DriverFactory.java ← ThreadLocal driver init (Android + iOS)
│   │   ├── pages/
│   │   │   ├── BasePage.java      ← Abstract page with reusable helpers
│   │   │   ├── LoginPage.java     ← Login screen POM
│   │   │   ├── HomePage.java      ← Home screen POM
│   │   │   └── SettingsPage.java  ← Settings screen POM
│   │   └── utils/
│   │       ├── WaitUtils.java     ← Explicit wait strategies
│   │       ├── GestureUtils.java  ← Swipe, scroll, tap, long press
│   │       ├── DataUtils.java     ← JSON/CSV reader + AI input generator
│   │       └── LogUtils.java      ← Screenshots + ExtentReports
│   └── test/java/
│       ├── tests/
│       │   ├── BaseTest.java      ← @BeforeClass/@AfterClass driver lifecycle
│       │   ├── LoginTests.java    ← Login tests (happy/negative/AI/data-driven)
│       │   ├── HomeTests.java     ← Home screen tests
│       │   └── SettingsTests.java ← Settings tests
│       └── runners/
│           ├── parallel-suite.xml ← TestNG suite (Android + iOS parallel)
│           ├── RetryAnalyzer.java ← Auto-retry for flaky tests
│           └── ExtentReportListener.java ← Suite-level report init/flush
└── .github/workflows/
    └── mobile-ci.yml              ← GitHub Actions CI pipeline
```

---

## Quick Start

```bash
# 1. Clone and enter the project
git clone <your-repo-url>
cd appium-testng-framework

# 2. Place your APK/IPA in resources/app/
cp /path/to/your.apk resources/app/sample-app.apk

# 3. Edit resources/config.properties — set device name, package, activity
#    (or override via -D flags below)

# 4. Start Appium server in a separate terminal
appium --log target/appium.log

# 5. Start your Android emulator / connect a device
emulator -avd Pixel_7_API_33

# 6. Run all tests
mvn test

# 7. Open the HTML report
open target/reports/ExtentReport.html
```

---

## Configuration

All configuration lives in `resources/config.properties`. Every property can be overridden at runtime with a Maven `-D` flag or CI/CD environment variable.

```properties
# Platform
platform=android                    # android | ios

# Android device
android.device.name=emulator-5554
android.platform.version=13
android.app.package=com.example.myapp
android.app.activity=.MainActivity
android.app.path=resources/app/sample-app.apk

# iOS device
ios.device.name=iPhone 14
ios.platform.version=16.4
ios.bundle.id=com.example.myapp
ios.app.path=resources/app/sample-app.ipa

# Timeouts
explicit.wait=20
implicit.wait=10

# AI integration
ai.enabled=true
ai.api.key=${ANTHROPIC_API_KEY}     # Set as env var or CI secret
```

---

## Running Tests

```bash
# All tests (uses parallel-suite.xml)
mvn test

# Android only with custom device
mvn test -Dplatform=android -Dandroid.device.name=emulator-5554

# iOS only
mvn test -Dplatform=ios "-Dios.device.name=iPhone 14"

# Specific test class
mvn test -Dtest=LoginTests

# Specific test method
mvn test -Dtest=LoginTests#testSuccessfulLogin

# Smoke tests only (via TestNG groups)
mvn test -Dgroups=smoke

# Skip AI tests
mvn test -Dgroups=smoke,regression -DexcludedGroups=ai
```

---

## Parallel Execution

The TestNG suite XML (`parallel-suite.xml`) runs Android and iOS tests concurrently:

```xml
<suite parallel="tests" thread-count="2">
  <test name="Android Tests">
    <parameter name="platform" value="android"/>
    ...
  </test>
  <test name="iOS Tests">
    <parameter name="platform" value="ios"/>
    ...
  </test>
</suite>
```

`DriverFactory` uses `ThreadLocal<AppiumDriver>` so each thread has its own isolated driver session — no shared state between parallel tests.

---

## AI-Generated Test Inputs

Set your Anthropic API key and enable AI generation:

```properties
ai.enabled=true
ai.api.key=${ANTHROPIC_API_KEY}
```

The framework calls Claude to generate three categories of test inputs for any set of form fields:

| Category   | Description                                              |
|------------|----------------------------------------------------------|
| `happyPath`  | Perfectly valid values matching all constraints          |
| `edgeCase`   | Boundary values: min/max length, unicode, special chars  |
| `negative`   | Invalid values: SQL injection, XSS, wrong format, empty  |

```java
Map<String, String> fields = new LinkedHashMap<>();
fields.put("email",    "Valid RFC 5322 email, max 254 chars");
fields.put("password", "Min 8 chars, 1 uppercase, 1 digit, 1 special");

Map<String, Map<String, String>> inputs = DataUtils.generateAiTestInputs(fields);
// inputs.get("happyPath") → {"email": "user@example.com", "password": "SecurePass1!"}
// inputs.get("edgeCase")  → {"email": "a@b.co", "password": "Aa1!Aa1!"}
// inputs.get("negative")  → {"email": "' OR 1=1", "password": "short"}
```

If `ai.enabled=false` or the API key is absent, `DataUtils` falls back to a built-in static dataset — tests continue to run uninterrupted.

---

## Data-Driven Testing

### JSON
```java
@DataProvider(name = "loginDataFromJson")
public Object[][] provideLoginData() {
    List<Map<String, Object>> data = DataUtils.readJsonAsList("resources/testdata/login-test-data.json");
    return DataUtils.jsonListToDataProvider(data);
}

@Test(dataProvider = "loginDataFromJson")
public void testLogin(Map<String, Object> tc) { ... }
```

### CSV
```java
@DataProvider(name = "loginDataFromCsv")
public Object[][] provideCsvData() {
    return DataUtils.readCsvAsDataProvider("resources/testdata/login-test-data.csv");
}

@Test(dataProvider = "loginDataFromCsv")
public void testLoginCsv(String[] row) { ... }
```

---

## Reports & Screenshots

| Artefact                              | Location                           |
|---------------------------------------|------------------------------------|
| ExtentReports HTML                    | `target/reports/ExtentReport.html` |
| Failure screenshots                   | `target/screenshots/`              |
| Log4j2 rolling log file               | `target/logs/automation.log`       |
| Appium server log                     | `target/appium.log`                |

Screenshots are automatically captured on test failure by `BaseTest.afterMethod()` and embedded inline in the HTML report.

---

## CI/CD Integration

The GitHub Actions workflow (`.github/workflows/mobile-ci.yml`) provides:

- **Android job**: boots an API 33 emulator via `reactivecircus/android-emulator-runner`, installs Appium, runs tests.
- **iOS job**: runs on `macos-14`, boots an iPhone 14 simulator, runs iOS tests.
- **Artifact upload**: HTML report, screenshots, and logs archived for 30 days.
- **PR comment**: posts pass/fail emoji with a link to artefacts.

**Required GitHub Secrets:**

| Secret                | Description                                  |
|-----------------------|----------------------------------------------|
| `ANTHROPIC_API_KEY`   | Anthropic API key for AI test generation     |
| `APK_DOWNLOAD_URL`    | (Optional) URL to download the APK build     |

**Local CI simulation:**
```bash
act -j android-tests --secret ANTHROPIC_API_KEY=$ANTHROPIC_API_KEY
```

---

## Adding New Pages

1. Create `src/main/java/pages/MyNewPage.java` extending `BasePage`.
2. Declare elements with `@AndroidFindBy` + `@iOSXCUITFindBy`.
3. Write action methods returning `this` (or the next page) for fluent chaining.
4. Create `src/test/java/tests/MyNewPageTests.java` extending `BaseTest`.

---

## License

MIT — use freely in commercial and open-source projects.
