package config;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * ConfigReader — Singleton utility to load and expose all framework configuration.
 *
 * Priority order (highest → lowest):
 *   1. JVM system property  (-Dproperty=value or CI/CD env variable mapped via surefire)
 *   2. config.properties file on the classpath
 *
 * Usage:
 *   String platform = ConfigReader.get("platform");
 *   int timeout     = ConfigReader.getInt("explicit.wait", 20);
 */
public class ConfigReader {

    private static final Logger log = LogManager.getLogger(ConfigReader.class);

    /** Singleton properties holder */
    private static final Properties props = new Properties();

    /** Default config file location (classpath) */
    private static final String CONFIG_FILE = "config.properties";

    // ------------------------------------------------------------------ //
    //  Static initialiser — loads properties exactly once at class-load   //
    // ------------------------------------------------------------------ //
    static {
        loadProperties();
    }

    /** Private constructor — static utility class, not instantiable */
    private ConfigReader() {}

    // ------------------------------------------------------------------ //
    //  Public accessors                                                    //
    // ------------------------------------------------------------------ //

    /**
     * Retrieves a property value. JVM system properties always win over
     * the config file to allow easy CI/CD overrides (-Dkey=value).
     *
     * @param key property key
     * @return property value (never null; throws if missing)
     */
    public static String get(String key) {
        // Check JVM / env system property first
        String systemValue = System.getProperty(key);
        if (systemValue != null && !systemValue.isEmpty()) {
            return systemValue;
        }

        String value = props.getProperty(key);
        if (value == null) {
            throw new RuntimeException(
                "Missing configuration key: '" + key + "'. Add it to config.properties or pass -D" + key);
        }
        return value.trim();
    }

    /**
     * Retrieves a property value with a default fallback.
     *
     * @param key          property key
     * @param defaultValue returned if key is absent
     * @return resolved value
     */
    public static String get(String key, String defaultValue) {
        try {
            return get(key);
        } catch (RuntimeException e) {
            log.warn("Key '{}' not found; using default '{}'", key, defaultValue);
            return defaultValue;
        }
    }

    /**
     * Retrieves a property as an integer.
     *
     * @param key          property key
     * @param defaultValue fallback integer if key absent or non-numeric
     * @return integer value
     */
    public static int getInt(String key, int defaultValue) {
        try {
            return Integer.parseInt(get(key).trim());
        } catch (RuntimeException | NumberFormatException e) {
            log.warn("Could not parse '{}' as integer; using default {}", key, defaultValue);
            return defaultValue;
        }
    }

    /**
     * Retrieves a property as a boolean.
     *
     * @param key          property key
     * @param defaultValue fallback boolean if key absent
     * @return boolean value
     */
    public static boolean getBoolean(String key, boolean defaultValue) {
        try {
            return Boolean.parseBoolean(get(key).trim());
        } catch (RuntimeException e) {
            log.warn("Could not parse '{}' as boolean; using default {}", key, defaultValue);
            return defaultValue;
        }
    }

    /** Convenience: current platform ("android" or "ios") */
    public static String getPlatform() {
        return get("platform", "android").toLowerCase();
    }

    /** Returns true when running on Android */
    public static boolean isAndroid() {
        return "android".equalsIgnoreCase(getPlatform());
    }

    /** Returns true when running on iOS */
    public static boolean isIos() {
        return "ios".equalsIgnoreCase(getPlatform());
    }

    // ------------------------------------------------------------------ //
    //  Internal helpers                                                    //
    // ------------------------------------------------------------------ //

    /**
     * Loads config.properties from the classpath.
     * Falls back to a direct filesystem read if classpath load fails
     * (useful when running outside Maven Surefire).
     */
    private static void loadProperties() {
        // Try classpath first (standard for Maven/Surefire)
        InputStream stream = ConfigReader.class.getClassLoader()
                                               .getResourceAsStream(CONFIG_FILE);
        if (stream == null) {
            // Fallback: load from working directory (useful in IDE runs)
            try {
                stream = new FileInputStream("resources/" + CONFIG_FILE);
                log.warn("config.properties loaded from filesystem fallback path.");
            } catch (IOException e) {
                throw new RuntimeException(
                    "config.properties not found on classpath or at resources/" + CONFIG_FILE, e);
            }
        }

        try (InputStream in = stream) {
            props.load(in);
            log.info("config.properties loaded successfully. Platform='{}'", props.getProperty("platform", "android"));
        } catch (IOException e) {
            throw new RuntimeException("Failed to read config.properties", e);
        }
    }
}
