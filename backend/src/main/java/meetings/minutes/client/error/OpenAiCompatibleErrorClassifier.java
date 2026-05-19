package meetings.minutes.client.error;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Converts OpenAI-compatible provider failures into the shared AI failure model.
 *
 * <p>
 * Caller/context: {@code OllamaOpenAiCompatibleClient} calls this classifier when Ollama or
 * another OpenAI-compatible endpoint returns a non-2xx response or the HTTP client fails.
 *
 * <p>
 * Responsibility: Preserve safe operational metadata without logging prompts, API keys, or full
 * provider response bodies in public-facing error messages.
 */
@Component
@RequiredArgsConstructor
public class OpenAiCompatibleErrorClassifier {

    private static final String PROVIDER_NAME = "openai-compatible";
    private static final String GENERIC_USER_MESSAGE =
            "AI 회의록 생성 중 일시적인 오류가 발생했습니다. 잠시 후 다시 시도해 주세요.";

    private final ObjectMapper objectMapper;

    /**
     * Classifies an HTTP error response from an OpenAI-compatible provider.
     *
     * @param modelName provider model name
     * @param httpStatus HTTP response status
     * @param responseBody provider error response body
     * @param requestUrl request URL
     * @return structured provider failure
     */
    public AiProviderFailure classify(String modelName,
                                      HttpStatusCode httpStatus,
                                      String responseBody,
                                      String requestUrl) {
        String providerStatus = null;
        String developerMessage = "OpenAI-compatible provider returned an error response.";
        Map<String, Object> metadata = metadata(requestUrl);

        try {
            JsonNode error = objectMapper.readTree(responseBody).path("error");
            providerStatus = firstText(error.path("code"), error.path("type"));
            developerMessage = textOrDefault(error.path("message"), developerMessage);
            putIfPresent(metadata, "providerCode", error.path("code"));
            putIfPresent(metadata, "providerType", error.path("type"));
        } catch (Exception parseException) {
            developerMessage = "Failed to parse OpenAI-compatible error response: " + parseException.getMessage();
        }

        return AiProviderFailure.builder()
                .providerName(PROVIDER_NAME)
                .modelName(modelName)
                .httpStatus(httpStatus == null ? null : httpStatus.value())
                .providerStatus(providerStatus)
                .errorCode(AiProviderErrorCode.AI_PROVIDER_FAILED)
                .userMessage(GENERIC_USER_MESSAGE)
                .developerMessage(developerMessage)
                .metadata(metadata)
                .build();
    }

    /**
     * Classifies a client-side HTTP failure such as timeout or connection refusal.
     *
     * @param modelName provider model name
     * @param exception RestTemplate exception
     * @param requestUrl request URL
     * @return structured provider failure
     */
    public AiProviderFailure classifyClientException(String modelName,
                                                     RestClientException exception,
                                                     String requestUrl) {
        return AiProviderFailure.builder()
                .providerName(PROVIDER_NAME)
                .modelName(modelName)
                .errorCode(AiProviderErrorCode.AI_PROVIDER_FAILED)
                .userMessage(GENERIC_USER_MESSAGE)
                .developerMessage(exception.getMessage())
                .metadata(metadata(requestUrl))
                .build();
    }

    private Map<String, Object> metadata(String requestUrl) {
        Map<String, Object> metadata = new LinkedHashMap<>();
        if (requestUrl != null && !requestUrl.isBlank()) {
            metadata.put("requestUrl", requestUrl);
        }
        return metadata;
    }

    private void putIfPresent(Map<String, Object> metadata, String key, JsonNode value) {
        if (value.isTextual() && !value.asText().isBlank()) {
            metadata.put(key, value.asText());
        }
    }

    private String firstText(JsonNode first, JsonNode second) {
        if (first.isTextual() && !first.asText().isBlank()) {
            return first.asText();
        }
        if (second.isTextual() && !second.asText().isBlank()) {
            return second.asText();
        }
        return null;
    }

    private String textOrDefault(JsonNode value, String defaultValue) {
        if (value.isTextual() && !value.asText().isBlank()) {
            return value.asText();
        }
        return defaultValue;
    }
}
