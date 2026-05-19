package meetings.minutes.client.strategy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.extern.slf4j.Slf4j;
import meetings.common.exception.ErrorCode;
import meetings.common.exception.ServerException;
import meetings.minutes.client.MinutesClient;
import meetings.minutes.client.error.AiProviderException;
import meetings.minutes.client.error.AiProviderFailure;
import meetings.minutes.client.error.OpenAiCompatibleErrorClassifier;
import meetings.minutes.client.model.AiMinutesResponse;
import meetings.minutes.client.model.MinutesGenerationRequest;
import meetings.minutes.client.model.MinutesGenerationResponse;
import meetings.minutes.client.model.OpenAiCompatibleGenerationOptions;
import meetings.minutes.client.util.AiResponseParser;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

/**
 * Ollama adapter that uses the OpenAI-compatible Chat Completions API.
 *
 * <p>
 * Caller/context: {@code MinutesAiServiceImpl} selects this client when active
 * {@code VendorConfig.vendorName} is {@code ollama}. The client receives prompts prepared by
 * {@code MinutesPromptService}, calls Ollama, extracts {@code choices[0].message.content}, and
 * delegates content parsing to the existing {@link AiResponseParser}.
 *
 * <p>
 * Responsibility: Translate the project-neutral {@link MinutesGenerationRequest} into the
 * OpenAI-compatible wire format while keeping provider details out of domain services.
 */
@Component("ollamaClient")
@Slf4j
public class OllamaOpenAiCompatibleClient implements MinutesClient {

    private final ObjectMapper objectMapper;
    private final RestTemplate restTemplate;
    private final OpenAiCompatibleErrorClassifier errorClassifier;

    /**
     * Creates the Ollama/OpenAI-compatible client adapter.
     *
     * @param objectMapper JSON mapper
     * @param restTemplate OpenAI-compatible RestTemplate
     * @param errorClassifier provider error classifier
     */
    public OllamaOpenAiCompatibleClient(ObjectMapper objectMapper,
                                        @Qualifier("openAiCompatibleRestTemplate") RestTemplate restTemplate,
                                        OpenAiCompatibleErrorClassifier errorClassifier) {
        this.objectMapper = objectMapper;
        this.restTemplate = restTemplate;
        this.errorClassifier = errorClassifier;
    }

    /**
     * Generates minutes by calling Ollama's OpenAI-compatible Chat Completions endpoint.
     *
     * @param request prompt, model, endpoint, and settings for the active vendor
     * @return raw and parsed minutes generation response
     */
    @Override
    public MinutesGenerationResponse generate(MinutesGenerationRequest request) {
        String baseUrl = requiredText(request.getBaseUrl(), "OpenAI-compatible baseUrl is required");
        String modelName = requiredText(request.getModelName(), "OpenAI-compatible modelName is required");
        String requestUrl = normalizeBaseUrl(baseUrl) + "/chat/completions";

        try {
            OpenAiCompatibleGenerationOptions options =
                    OpenAiCompatibleGenerationOptions.from(request.getSettings());
            String requestBody = objectMapper.writeValueAsString(buildRequestBody(request, modelName, options));
            HttpEntity<String> entity = new HttpEntity<>(requestBody, buildHeaders(request.getApiKey()));

            log.info("Sending Ollama OpenAI-compatible request. model={}, requestBodyLength={}, maxTokens={}",
                    modelName, requestBody.length(), options.getMaxTokens());

            ResponseEntity<String> response = restTemplate.postForEntity(requestUrl, entity, String.class);
            if (!response.getStatusCode().is2xxSuccessful()) {
                AiProviderFailure failure = errorClassifier.classify(
                        modelName,
                        response.getStatusCode(),
                        response.getBody(),
                        requestUrl);
                throw new AiProviderException(failure);
            }

            String extractedText = extractContent(response.getBody());
            log.info("Ollama OpenAI-compatible response extracted. model={}, contentLength={}",
                    modelName, extractedText.length());
            return buildResponse(extractedText);
        } catch (HttpStatusCodeException e) {
            AiProviderFailure failure = errorClassifier.classify(
                    modelName,
                    e.getStatusCode(),
                    e.getResponseBodyAsString(),
                    requestUrl);
            log.warn("Ollama OpenAI-compatible provider failure. model={}, httpStatus={}",
                    modelName, failure.getHttpStatus());
            throw new AiProviderException(failure, e);
        } catch (RestClientException e) {
            AiProviderFailure failure = errorClassifier.classifyClientException(modelName, e, requestUrl);
            log.warn("Ollama OpenAI-compatible client failure. model={}, errorCode={}",
                    modelName, failure.getErrorCode());
            throw new AiProviderException(failure, e);
        } catch (ServerException e) {
            throw e;
        } catch (Exception e) {
            log.error("Unexpected error while calling Ollama OpenAI-compatible API", e);
            throw new ServerException(ErrorCode.INTERNAL_SERVER_ERROR,
                    "Failed to call Ollama OpenAI-compatible API", e);
        }
    }

    private ObjectNode buildRequestBody(MinutesGenerationRequest request,
                                        String modelName,
                                        OpenAiCompatibleGenerationOptions options) {
        ObjectNode rootNode = objectMapper.createObjectNode();
        rootNode.put("model", modelName);
        rootNode.put("temperature", options.getTemperature());
        rootNode.put("top_p", options.getTopP());
        rootNode.put("max_tokens", options.getMaxTokens());
        rootNode.put("reasoning_effort", options.getReasoningEffort());
        rootNode.put("stream", false);
        rootNode.putObject("response_format").put("type", options.getResponseFormatType());

        ArrayNode messages = rootNode.putArray("messages");
        if (request.getSystemPrompt() != null && !request.getSystemPrompt().isBlank()) {
            messages.addObject()
                    .put("role", "system")
                    .put("content", request.getSystemPrompt());
        }
        messages.addObject()
                .put("role", "user")
                .put("content", request.getUserPrompt() == null ? "" : request.getUserPrompt());
        return rootNode;
    }

    private HttpHeaders buildHeaders(String apiKey) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (apiKey != null && !apiKey.isBlank()) {
            headers.setBearerAuth(apiKey);
        }
        return headers;
    }

    private String extractContent(String responseBody) {
        try {
            JsonNode root = objectMapper.readTree(responseBody);
            JsonNode choices = root.path("choices");
            if (!choices.isArray() || choices.isEmpty()) {
                throw new ServerException(ErrorCode.INTERNAL_SERVER_ERROR,
                        "OpenAI-compatible response choices are empty");
            }
            JsonNode content = choices.get(0).path("message").path("content");
            if (!content.isTextual() || content.asText().isBlank()) {
                throw new ServerException(ErrorCode.INTERNAL_SERVER_ERROR,
                        "OpenAI-compatible response message content is empty");
            }
            return content.asText();
        } catch (ServerException e) {
            throw e;
        } catch (Exception e) {
            throw new ServerException(ErrorCode.INTERNAL_SERVER_ERROR,
                    "Failed to parse OpenAI-compatible response", e);
        }
    }

    private MinutesGenerationResponse buildResponse(String rawContent) {
        AiMinutesResponse parsedResponse = AiResponseParser.parse(rawContent);
        boolean isParsed = parsedResponse.getRawContent() == null;

        return MinutesGenerationResponse.builder()
                .rawContent(rawContent)
                .parsedResponse(parsedResponse)
                .parsed(isParsed)
                .build();
    }

    private String requiredText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new ServerException(ErrorCode.INTERNAL_SERVER_ERROR, message);
        }
        return value;
    }

    private String normalizeBaseUrl(String baseUrl) {
        String trimmed = baseUrl.trim();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }
}
