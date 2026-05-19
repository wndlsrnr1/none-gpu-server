package meetings.minutes.client.strategy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.extern.slf4j.Slf4j;
import meetings.common.exception.ErrorCode;
import meetings.common.exception.ServerException;
import meetings.minutes.client.MinutesClient;
import meetings.minutes.client.error.AiProviderException;
import meetings.minutes.client.error.AiProviderFailure;
import meetings.minutes.client.error.GoogleGeminiErrorClassifier;
import meetings.minutes.client.model.AiMinutesResponse;
import meetings.minutes.client.model.MinutesGenerationRequest;
import meetings.minutes.client.model.MinutesGenerationResponse;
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
 * Google Gemini API를 사용하여 회의록을 생성하는 전략 구현체.
 *
 * <p>
 * 호출자/맥락: MinutesAiService에서 Google 벤더 설정이 선택되었을 때 호출된다.
 * Gemini 모델의 REST {@code generateContent} 엔드포인트에 STT 텍스트와 system prompt를 전송한다.
 *
 * <p>
 * 책임/계약:
 * <ul>
 *   <li>Google Gemini API 규격에 맞는 HTTP 요청 본문(JSON) 구성</li>
 *   <li>API Key를 사용한 인증 및 REST 통신 수행</li>
 *   <li>AI 응답에서 텍스트 콘텐츠 추출 및 구조화된 객체로 변환</li>
 *   <li>Google HTTP 오류를 {@link AiProviderException}으로 변환</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: MinutesGenerationRequest -> Gemini API -> GoogleGeminiErrorClassifier(실패 시)
 * -> MinutesGenerationResponse 또는 AiProviderException.
 *
 * <p>
 * 설명: 일반 로그에는 prompt 본문, API key, provider 원문 전체를 남기지 않는다.
 * 실패 상세는 구조화된 failure로 상위 async 파이프라인에 전달된다.
 */
@Component("googleClient")
@Slf4j
public class GoogleVertexClient implements MinutesClient {

    private final ObjectMapper objectMapper;
    private final RestTemplate restTemplate;
    private final GoogleGeminiErrorClassifier errorClassifier;

    private static final String BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/";
    private static final String DEFAULT_MODEL = "gemini-1.5-flash";

    /**
     * Google Gemini REST client adapter를 생성한다.
     *
     * <p>
     * 호출자/맥락: Spring container와 단위 테스트가 생성자 주입으로 구성한다.
     *
     * <p>
     * 책임/계약: {@code googleGeminiRestTemplate} qualifier가 붙은 Gemini 전용 client를 사용한다.
     * STT용 장시간 {@code RestTemplate}과 섞이지 않도록 명시적으로 분리한다.
     *
     * <p>
     * 설명: classifier는 provider 오류 JSON을 구조화 실패로 변환하는 협력자다.
     * 테스트에서는 mock server가 연결된 {@code RestTemplate}을 주입해 오류 매핑을 검증한다.
     *
     * @param objectMapper Gemini 요청/응답 JSON 변환기
     * @param restTemplate Gemini 전용 REST client
     * @param errorClassifier Google Gemini 오류 분류기
     */
    public GoogleVertexClient(ObjectMapper objectMapper,
                              @Qualifier("googleGeminiRestTemplate") RestTemplate restTemplate,
                              GoogleGeminiErrorClassifier errorClassifier) {
        this.objectMapper = objectMapper;
        this.restTemplate = restTemplate;
        this.errorClassifier = errorClassifier;
    }

    /**
     * Google Gemini REST API로 회의록 생성을 요청한다.
     * <p>
     * 호출자/맥락: {@code MinutesService.generateMinutes}가 vendor별 동기 client 계약으로 호출한다.
     *
     * <p>
     * 책임/계약: API key가 없으면 Gemini 호출 전에 {@link ServerException}을 던진다.
     * Gemini provider 오류는 {@link AiProviderException}으로 변환되어 async client가 구조화 실패를 보존할 수 있다.
     *
     * <p>
     * 설명: 요청에는 회의 STT 텍스트가 포함될 수 있으므로 본문을 로그로 남기지 않는다.
     * 성공 시 raw AI 응답과 parsing 결과를 함께 반환한다.
     *
     * @param request prompt, 모델 설정, API key를 담은 회의록 생성 요청
     * @return raw 응답과 파싱 결과를 담은 회의록 생성 응답
     * @throws ServerException API key가 없거나 예상하지 못한 내부 오류가 발생한 경우
     * @throws AiProviderException Gemini provider 오류를 구조화해 전달해야 하는 경우
     */
    @Override
    public MinutesGenerationResponse generate(MinutesGenerationRequest request) {
        String apiKey = request.getApiKey();
        if (apiKey == null || apiKey.isBlank()) {
            log.error("API Key is required for Google Gemini API");
            throw new ServerException(ErrorCode.BAD_REQUEST,
                    "API Key is required for Google Gemini API");
        }

        log.info("Generating minutes using Gemini API REST endpoint");
        return callRestApi(request, apiKey);
    }

    /**
     * Gemini REST 엔드포인트 호출과 provider 오류 변환을 수행한다.
     * <p>
     * 호출자/맥락: {@link #generate(MinutesGenerationRequest)}가 API key 검증 후 호출한다.
     *
     * <p>
     * 책임/계약: Gemini 요청 body를 구성하고 HTTP 응답을 확인한다.
     * 2xx가 아니거나 {@code HttpStatusCodeException}이 발생하면 classifier로 분류한 뒤
     * {@link AiProviderException}을 던진다.
     *
     * <p>
     * 설명: 로그에는 모델명, prompt 길이, 응답 길이 같은 운영 지표만 남긴다.
     * provider 원문 전체와 API key는 일반 로그에 기록하지 않는다.
     *
     * @param request Gemini 생성 요청
     * @param apiKey Google Gemini API key
     * @return raw 응답과 파싱 결과를 담은 회의록 생성 응답
     * @throws AiProviderException Gemini HTTP/client 오류가 provider 실패로 분류된 경우
     * @throws ServerException JSON 구성/응답 처리 중 예상하지 못한 내부 오류가 발생한 경우
     */
    private MinutesGenerationResponse callRestApi(MinutesGenerationRequest request, String apiKey) {
        String modelName = request.getModelName();
        if (modelName == null || modelName.isEmpty()) {
            modelName = DEFAULT_MODEL;
        }

        try {
            // Build URL
            String url = BASE_URL + modelName + ":generateContent";
            log.info("Preparing Gemini API request. model={}, userPromptLength={}, systemPromptLength={}",
                    modelName,
                    request.getUserPrompt() == null ? 0 : request.getUserPrompt().length(),
                    request.getSystemPrompt() == null ? 0 : request.getSystemPrompt().length());

            // Build JSON Body
            ObjectNode rootNode = objectMapper.createObjectNode();

            // Contents Part
            ArrayNode contentsArray = rootNode.putArray("contents");
            ObjectNode contentObj = contentsArray.addObject();
            contentObj.put("role", "user");
            ArrayNode partsArray = contentObj.putArray("parts");
            partsArray.addObject().put("text", request.getUserPrompt());

            // System Instruction Part
            if (request.getSystemPrompt() != null && !request.getSystemPrompt().isEmpty()) {
                ObjectNode systemNode = rootNode.putObject("systemInstruction");
                systemNode.putArray("parts").addObject().put("text", request.getSystemPrompt());
            }

            // Configuration Part
            ObjectNode configNode = rootNode.putObject("generationConfig");
            configNode.put("responseMimeType", "application/json");

            if (request.getSettings() != null) {
                if (request.getSettings().has("temperature")) {
                    Double temperature = request.getSettings().get("temperature").asDouble();
                    configNode.put("temperature", temperature);
                    log.info("Generation Config - temperature: {}", temperature);
                }
                if (request.getSettings().has("maxOutputTokens")) {
                    Integer maxOutputTokens = request.getSettings().get("maxOutputTokens").asInt();
                    configNode.put("maxOutputTokens", maxOutputTokens);
                    log.info("Generation Config - maxOutputTokens: {}", maxOutputTokens);
                }
                if (request.getSettings().has("topP")) {
                    Double topP = request.getSettings().get("topP").asDouble();
                    configNode.put("topP", topP);
                    log.info("Generation Config - topP: {}", topP);
                }
                if (request.getSettings().has("topK")) {
                    Integer topK = request.getSettings().get("topK").asInt();
                    configNode.put("topK", topK);
                    log.info("Generation Config - topK: {}", topK);
                }
            } else {
                log.info("Generation Config - using defaults. model={}, responseMimeType=application/json", modelName);
            }

            String requestBody = objectMapper.writeValueAsString(rootNode);

            // Headers with API Key
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("x-goog-api-key", apiKey);

            HttpEntity<String> entity = new HttpEntity<>(requestBody, headers);

            log.info("Sending Gemini API request. model={}, requestBodyLength={}, contentType={}",
                    modelName, requestBody.length(), headers.getContentType());

            ResponseEntity<String> response = restTemplate.postForEntity(url, entity, String.class);

            log.info("Gemini API response received. model={}, statusCode={}", modelName, response.getStatusCode().value());

            if (!response.getStatusCode().is2xxSuccessful()) {
                AiProviderFailure failure = errorClassifier.classify(
                        modelName,
                        response.getStatusCode(),
                        response.getBody(),
                        url);
                log.warn("Gemini API returned non-success response. model={}, errorCode={}, httpStatus={}",
                        modelName, failure.getErrorCode(), failure.getHttpStatus());
                throw new AiProviderException(failure);
            }

            String responseBody = response.getBody();
            if (responseBody != null) {
                log.info("Gemini API response body received. model={}, responseBodyLength={}", modelName, responseBody.length());
            } else {
                log.warn("Gemini API response body is null. model={}", modelName);
            }

            String extractedText = extractTextFromRestResponse(responseBody);
            log.info("Successfully extracted text from Gemini API response (length: {})", extractedText.length());
            return buildResponse(extractedText);

        } catch (HttpStatusCodeException e) {
            String url = BASE_URL + modelName + ":generateContent";
            AiProviderFailure failure = errorClassifier.classify(
                    modelName,
                    e.getStatusCode(),
                    e.getResponseBodyAsString(),
                    url);
            log.warn("Gemini API provider failure. model={}, errorCode={}, httpStatus={}, providerStatus={}",
                    modelName,
                    failure.getErrorCode(),
                    failure.getHttpStatus(),
                    failure.getProviderStatus());
            throw new AiProviderException(failure, e);
        } catch (RestClientException e) {
            String url = BASE_URL + modelName + ":generateContent";
            AiProviderFailure failure = errorClassifier.classifyClientException(modelName, e, url);
            log.warn("Gemini API client failure. model={}, errorCode={}", modelName, failure.getErrorCode());
            throw new AiProviderException(failure, e);
        } catch (Exception e) {
            log.error("Unexpected error while calling Google Gemini API", e);
            throw new ServerException(ErrorCode.INTERNAL_SERVER_ERROR,
                    "Failed to call Google Gemini API");
        }
    }

    /**
     * Gemini raw 텍스트를 표준 회의록 생성 응답으로 감싼다.
     *
     * <p>
     * 호출자/맥락: Gemini 응답에서 text를 추출한 뒤 최종 client 응답을 만들 때 호출한다.
     *
     * <p>
     * 설명: parsing 실패 시에도 rawContent는 보존된다.
     * 상위 서비스는 {@code parsed} 값을 보고 구조화 여부를 판단한다.
     *
     * @param rawContent Gemini 응답에서 추출한 텍스트
     * @return raw 응답과 parsing 결과를 담은 생성 응답
     */
    private MinutesGenerationResponse buildResponse(String rawContent) {
        AiMinutesResponse parsedResponse = AiResponseParser.parse(rawContent);
        boolean isParsed = parsedResponse.getRawContent() == null;

        return MinutesGenerationResponse.builder()
                .rawContent(rawContent)
                .parsedResponse(parsedResponse)
                .parsed(isParsed)
                .build();
    }

    /**
     * Google AI Studio 응답 JSON에서 후보 텍스트를 추출한다.
     *
     * <p>
     * 호출자/맥락: Gemini HTTP 응답이 2xx일 때만 호출된다.
     *
     * <p>
     * 책임/계약: {@code candidates[0].content.parts[0].text} 경로를 읽고, 구조가 맞지 않거나
     * 파싱이 실패하면 빈 문자열을 반환한다.
     *
     * <p>
     * 설명: 이 메서드는 성공 응답의 content만 다룬다.
     * 오류 응답 JSON은 {@code GoogleGeminiErrorClassifier}가 별도로 담당한다.
     *
     * @param jsonBody Gemini 성공 응답 JSON 문자열
     * @return 추출된 텍스트, 실패 시 빈 문자열
     */
    private String extractTextFromRestResponse(String jsonBody) {
        try {
            com.fasterxml.jackson.databind.JsonNode root = objectMapper.readTree(jsonBody);
            com.fasterxml.jackson.databind.JsonNode candidates = root.path("candidates");
            if (candidates.isArray() && candidates.size() > 0) {
                return candidates.get(0).path("content").path("parts").get(0).path("text").asText();
            }
            return "";
        } catch (Exception e) {
            log.warn("Failed to extract text from REST response", e);
            return "";
        }
    }
}
