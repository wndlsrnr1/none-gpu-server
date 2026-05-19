package meetings.minutes.client.model;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.Getter;

/**
 * OpenAI-compatible generation settings for local and remote chat-completion providers.
 *
 * <p>
 * Caller/context: {@code OllamaOpenAiCompatibleClient} converts the JSON config stored in
 * {@code VendorConfig.config} into this typed option object before building the provider request.
 *
 * <p>
 * Responsibility: Keep the OpenAI-compatible option names and defaults in one place so the
 * database config, request mapping, and tests do not duplicate the long-output policy.
 */
@Getter
public class OpenAiCompatibleGenerationOptions {

    public static final double DEFAULT_TEMPERATURE = 0.2;
    public static final double DEFAULT_TOP_P = 0.95;
    public static final int DEFAULT_MAX_TOKENS = 8192;
    public static final String DEFAULT_REASONING_EFFORT = "none";
    public static final String DEFAULT_RESPONSE_FORMAT_TYPE = "json_object";

    private final double temperature;
    private final double topP;
    private final int maxTokens;
    private final String reasoningEffort;
    private final String responseFormatType;

    private OpenAiCompatibleGenerationOptions(double temperature,
                                              double topP,
                                              int maxTokens,
                                              String reasoningEffort,
                                              String responseFormatType) {
        this.temperature = temperature;
        this.topP = topP;
        this.maxTokens = maxTokens;
        this.reasoningEffort = reasoningEffort;
        this.responseFormatType = responseFormatType;
    }

    /**
     * Creates options from the vendor JSON config.
     *
     * @param settings vendor-specific JSON settings from {@code vendor_config.config}
     * @return typed options with project defaults applied
     */
    public static OpenAiCompatibleGenerationOptions from(JsonNode settings) {
        return new OpenAiCompatibleGenerationOptions(
                doubleValue(settings, "temperature", "temperature", DEFAULT_TEMPERATURE),
                doubleValue(settings, "topP", "top_p", DEFAULT_TOP_P),
                positiveIntValue(settings, "maxTokens", "max_tokens", DEFAULT_MAX_TOKENS),
                textValue(settings, "reasoningEffort", "reasoning_effort", DEFAULT_REASONING_EFFORT),
                responseFormatType(settings));
    }

    private static double doubleValue(JsonNode settings, String camelName, String snakeName, double defaultValue) {
        JsonNode value = optionValue(settings, camelName, snakeName);
        if (value == null || !value.isNumber()) {
            return defaultValue;
        }
        return value.asDouble();
    }

    private static int positiveIntValue(JsonNode settings, String camelName, String snakeName, int defaultValue) {
        JsonNode value = optionValue(settings, camelName, snakeName);
        if (value == null || !value.canConvertToInt()) {
            return defaultValue;
        }
        int candidate = value.asInt();
        return candidate > 0 ? candidate : defaultValue;
    }

    private static String textValue(JsonNode settings, String camelName, String snakeName, String defaultValue) {
        JsonNode value = optionValue(settings, camelName, snakeName);
        if (value == null || !value.isTextual() || value.asText().isBlank()) {
            return defaultValue;
        }
        return value.asText();
    }

    private static String responseFormatType(JsonNode settings) {
        JsonNode value = optionValue(settings, "responseFormat", "response_format");
        if (value == null) {
            return DEFAULT_RESPONSE_FORMAT_TYPE;
        }
        if (value.isTextual() && !value.asText().isBlank()) {
            return value.asText();
        }
        JsonNode type = value.path("type");
        if (type.isTextual() && !type.asText().isBlank()) {
            return type.asText();
        }
        return DEFAULT_RESPONSE_FORMAT_TYPE;
    }

    private static JsonNode optionValue(JsonNode settings, String camelName, String snakeName) {
        if (settings == null || settings.isMissingNode() || settings.isNull()) {
            return null;
        }
        if (settings.has(camelName)) {
            return settings.get(camelName);
        }
        if (settings.has(snakeName)) {
            return settings.get(snakeName);
        }
        return null;
    }
}
