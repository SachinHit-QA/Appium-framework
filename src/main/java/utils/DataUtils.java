package utils;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.opencsv.CSVReader;
import com.opencsv.exceptions.CsvException;
import config.ConfigReader;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;

/**
 * DataUtils — Utility for reading test data from JSON/CSV files
 * and integrating AI-generated test inputs via the Anthropic API.
 *
 * Responsibilities:
 *  • Parse JSON test data files into maps / lists / POJOs.
 *  • Parse CSV test data files into Object[][] for TestNG @DataProvider.
 *  • Call the Anthropic Claude API to generate dynamic test inputs
 *    (happy path, edge case, negative values) for any input field set.
 */
public class DataUtils {

    private static final Logger log = LogManager.getLogger(DataUtils.class);
    private static final ObjectMapper objectMapper = new ObjectMapper();

    // ------------------------------------------------------------------ //
    //  JSON Utilities                                                      //
    // ------------------------------------------------------------------ //

    /**
     * Reads a JSON file and returns the root as a JsonNode tree.
     *
     * @param filePath path to the JSON file (relative to project root or absolute)
     * @return parsed JsonNode root
     */
    public static JsonNode readJsonFile(String filePath) {
        log.info("Reading JSON file: {}", filePath);
        try (InputStream stream = resolveInputStream(filePath)) {
            return objectMapper.readTree(stream);
        } catch (IOException e) {
            throw new RuntimeException("Failed to read JSON file: " + filePath, e);
        }
    }

    /**
     * Reads a JSON file into a List of Maps — useful for data-driven test arrays.
     *
     * @param filePath path to the JSON file containing a JSON array
     * @return list of string→object maps, one per test case
     */
    public static List<Map<String, Object>> readJsonAsList(String filePath) {
        log.info("Reading JSON as list: {}", filePath);
        try (InputStream stream = resolveInputStream(filePath)) {
            return objectMapper.readValue(stream,
                new TypeReference<List<Map<String, Object>>>() {});
        } catch (IOException e) {
            throw new RuntimeException("Failed to parse JSON list from: " + filePath, e);
        }
    }

    /**
     * Converts a List<Map<String,Object>> into TestNG Object[][] format.
     * Each map becomes one row; map values become columns in insertion-order.
     *
     * @param data list of maps from readJsonAsList
     * @return Object[][] suitable for @DataProvider
     */
    public static Object[][] jsonListToDataProvider(List<Map<String, Object>> data) {
        Object[][] result = new Object[data.size()][1];
        for (int i = 0; i < data.size(); i++) {
            result[i][0] = data.get(i);
        }
        return result;
    }

    // ------------------------------------------------------------------ //
    //  CSV Utilities                                                       //
    // ------------------------------------------------------------------ //

    /**
     * Reads a CSV file (with header row) into Object[][] for TestNG @DataProvider.
     * First row is treated as headers and skipped; subsequent rows become data rows.
     *
     * @param filePath path to the CSV file
     * @return Object[][] where each row corresponds to a test case
     */
    public static Object[][] readCsvAsDataProvider(String filePath) {
        log.info("Reading CSV as DataProvider: {}", filePath);
        try (InputStream stream = resolveInputStream(filePath);
             CSVReader csvReader = new CSVReader(new InputStreamReader(stream))) {

            List<String[]> allRows = csvReader.readAll();
            if (allRows.isEmpty()) {
                log.warn("CSV file is empty: {}", filePath);
                return new Object[0][0];
            }

            // Skip header row (index 0)
            String[] headers = allRows.get(0);
            log.debug("CSV headers: {}", Arrays.toString(headers));

            Object[][] result = new Object[allRows.size() - 1][headers.length];
            for (int i = 1; i < allRows.size(); i++) {
                result[i - 1] = allRows.get(i);
            }
            return result;

        } catch (IOException | CsvException e) {
            throw new RuntimeException("Failed to read CSV file: " + filePath, e);
        }
    }

    /**
     * Reads a CSV file into a List of Maps (header→value for each row).
     * Useful when column names matter in test logic.
     */
    public static List<Map<String, String>> readCsvAsMaps(String filePath) {
        log.info("Reading CSV as Maps: {}", filePath);
        List<Map<String, String>> records = new ArrayList<>();

        try (InputStream stream = resolveInputStream(filePath);
             CSVReader csvReader = new CSVReader(new InputStreamReader(stream))) {

            List<String[]> allRows = csvReader.readAll();
            if (allRows.size() < 2) return records;

            String[] headers = allRows.get(0);
            for (int i = 1; i < allRows.size(); i++) {
                Map<String, String> row = new LinkedHashMap<>();
                for (int j = 0; j < headers.length; j++) {
                    row.put(headers[j].trim(), j < allRows.get(i).length ? allRows.get(i)[j].trim() : "");
                }
                records.add(row);
            }

        } catch (IOException | CsvException e) {
            throw new RuntimeException("Failed to read CSV file: " + filePath, e);
        }

        return records;
    }

    // ------------------------------------------------------------------ //
    //  AI-Generated Test Input Integration (Anthropic API)                //
    // ------------------------------------------------------------------ //

    /**
     * Calls the Anthropic Claude API to generate test inputs for a given set of fields.
     *
     * Returns a map containing three categories:
     *   "happyPath"  → valid, expected inputs
     *   "edgeCase"   → boundary / unusual but technically valid inputs
     *   "negative"   → invalid inputs that should trigger error handling
     *
     * Example fieldDescriptions:
     *   { "username": "5–20 alphanumeric characters", "password": "min 8 chars, 1 uppercase, 1 digit" }
     *
     * @param fieldDescriptions map of fieldName → constraint description
     * @return map of category → (map of fieldName → generated value)
     */
    @SuppressWarnings("unchecked")
    public static Map<String, Map<String, String>> generateAiTestInputs(
            Map<String, String> fieldDescriptions) {

        if (!ConfigReader.getBoolean("ai.enabled", false)) {
            log.warn("AI test generation is disabled (ai.enabled=false). Returning empty map.");
            return Collections.emptyMap();
        }

        log.info("Requesting AI-generated test inputs for fields: {}", fieldDescriptions.keySet());

        String prompt = buildAiPrompt(fieldDescriptions);
        String apiKey = ConfigReader.get("ai.api.key", "");
        String model  = ConfigReader.get("ai.model", "claude-sonnet-4-20250514");
        int maxTokens = ConfigReader.getInt("ai.max.tokens", 1000);

        if (apiKey.isEmpty() || apiKey.equals("${ANTHROPIC_API_KEY}")) {
            log.warn("ANTHROPIC_API_KEY not set. Returning fallback test data.");
            return buildFallbackTestData(fieldDescriptions);
        }

        try {
            String responseBody = callAnthropicApi(apiKey, model, maxTokens, prompt);
            return parseAiResponse(responseBody);
        } catch (Exception e) {
            log.error("AI API call failed: {}. Falling back to static test data.", e.getMessage());
            return buildFallbackTestData(fieldDescriptions);
        }
    }

    /**
     * Builds the structured prompt sent to Claude for test input generation.
     */
    private static String buildAiPrompt(Map<String, String> fieldDescriptions) {
        StringBuilder sb = new StringBuilder();
        sb.append("You are a QA test data generation assistant. ");
        sb.append("Generate test inputs for the following form fields and their constraints.\n\n");
        sb.append("Fields:\n");

        fieldDescriptions.forEach((field, constraint) ->
            sb.append(String.format("  - %s: %s\n", field, constraint)));

        sb.append("\nRespond with ONLY valid JSON (no markdown, no backticks) in this exact structure:\n");
        sb.append("{\n");
        sb.append("  \"happyPath\": {\"fieldName\": \"value\", ...},\n");
        sb.append("  \"edgeCase\":  {\"fieldName\": \"value\", ...},\n");
        sb.append("  \"negative\":  {\"fieldName\": \"value\", ...}\n");
        sb.append("}\n\n");
        sb.append("Rules:\n");
        sb.append("- happyPath: perfectly valid values matching all constraints.\n");
        sb.append("- edgeCase: boundary values (min length, max length, special characters, unicode).\n");
        sb.append("- negative: values that VIOLATE constraints (too short, wrong format, SQL injection, XSS).\n");
        sb.append("Respond with JSON only.");

        return sb.toString();
    }

    /**
     * Makes the HTTP POST request to the Anthropic Messages API.
     */
    private static String callAnthropicApi(String apiKey, String model,
                                            int maxTokens, String prompt) throws IOException {
        okhttp3.OkHttpClient client = new okhttp3.OkHttpClient.Builder()
            .connectTimeout(java.time.Duration.ofSeconds(30))
            .readTimeout(java.time.Duration.ofSeconds(60))
            .build();

        String requestBody = objectMapper.writeValueAsString(Map.of(
            "model",      model,
            "max_tokens", maxTokens,
            "messages",   List.of(Map.of("role", "user", "content", prompt))
        ));

        okhttp3.Request request = new okhttp3.Request.Builder()
            .url("https://api.anthropic.com/v1/messages")
            .addHeader("x-api-key",         apiKey)
            .addHeader("anthropic-version", "2023-06-01")
            .addHeader("content-type",      "application/json")
            .post(okhttp3.RequestBody.create(
                requestBody, okhttp3.MediaType.parse("application/json")))
            .build();

        try (okhttp3.Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new IOException("Anthropic API error " + response.code() +
                    ": " + (response.body() != null ? response.body().string() : "no body"));
            }
            return response.body() != null ? response.body().string() : "";
        }
    }

    /**
     * Parses the Anthropic API JSON response and extracts the generated test inputs.
     * The API returns content blocks; we extract the text block containing the JSON.
     */
    @SuppressWarnings("unchecked")
    private static Map<String, Map<String, String>> parseAiResponse(String responseBody) {
        try {
            JsonNode root = objectMapper.readTree(responseBody);
            // Navigate: root → content[0] → text
            String text = root.path("content").get(0).path("text").asText();
            log.debug("AI raw response text: {}", text);

            // The text should be a JSON object; parse it directly
            Map<String, Map<String, String>> result =
                objectMapper.readValue(text, new TypeReference<Map<String, Map<String, String>>>() {});
            log.info("AI test inputs parsed successfully. Categories: {}", result.keySet());
            return result;
        } catch (Exception e) {
            throw new RuntimeException("Failed to parse AI response: " + e.getMessage(), e);
        }
    }

    /**
     * Static fallback test data used when AI is disabled or API key is missing.
     * Covers all three categories with sensible defaults.
     */
    private static Map<String, Map<String, String>> buildFallbackTestData(
            Map<String, String> fieldDescriptions) {

        Map<String, String> happyPath = new LinkedHashMap<>();
        Map<String, String> edgeCase  = new LinkedHashMap<>();
        Map<String, String> negative  = new LinkedHashMap<>();

        fieldDescriptions.forEach((field, constraint) -> {
            // Generic fallback values by field name heuristic
            if (field.toLowerCase().contains("email")) {
                happyPath.put(field, "valid.user@example.com");
                edgeCase.put(field,  "a@b.co");
                negative.put(field,  "not-an-email");
            } else if (field.toLowerCase().contains("password")) {
                happyPath.put(field, "SecurePass1!");
                edgeCase.put(field,  "Aa1!Aa1!");
                negative.put(field,  "short");
            } else if (field.toLowerCase().contains("phone")) {
                happyPath.put(field, "+1-800-555-0100");
                edgeCase.put(field,  "1234567890");
                negative.put(field,  "abc-xyz");
            } else {
                happyPath.put(field, "ValidInput123");
                edgeCase.put(field,  "A");
                negative.put(field,  "");
            }
        });

        return Map.of("happyPath", happyPath, "edgeCase", edgeCase, "negative", negative);
    }

    // ------------------------------------------------------------------ //
    //  Internal Helpers                                                    //
    // ------------------------------------------------------------------ //

    /**
     * Resolves a file path to an InputStream, checking classpath first
     * then the filesystem (relative to project root).
     */
    private static InputStream resolveInputStream(String filePath) throws FileNotFoundException {
        // Try classpath
        InputStream stream = DataUtils.class.getClassLoader().getResourceAsStream(filePath);
        if (stream != null) return stream;

        // Try filesystem relative to project root
        File file = new File(filePath);
        if (!file.isAbsolute()) {
            file = new File(System.getProperty("user.dir"), filePath);
        }
        if (file.exists()) {
            return new FileInputStream(file);
        }

        throw new FileNotFoundException("Could not locate file: " + filePath +
            " on classpath or filesystem.");
    }
}
