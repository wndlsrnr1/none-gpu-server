package meetings.minutes.client.error;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Google Gemini 오류 응답을 회의록 파이프라인의 구조화 실패 모델로 변환한다.
 *
 * <p>
 * 호출자/맥락: {@code GoogleVertexClient}가 Gemini {@code generateContent} 호출에서 4xx/5xx 또는
 * {@code RestClientException}을 받았을 때 호출한다.
 *
 * <p>
 * 책임/계약: Google JSON의 {@code error.status}, {@code QuotaFailure}, {@code RetryInfo}를 읽어
 * {@link AiProviderFailure}로 표준화한다. 사용자 메시지는 안전한 한국어 문구로 고정하고,
 * provider 원문 메시지는 개발자 전용 값으로만 남긴다.
 *
 * <p>
 * 설명: 429라도 quota 상세가 있으면 quota 소진, 없으면 일시적 rate limit으로 구분한다.
 * JSON이 깨져도 예외를 밖으로 던지지 않고 일반 provider 실패로 낮춘다.
 */
@Component
@RequiredArgsConstructor
public class GoogleGeminiErrorClassifier {

    private static final String PROVIDER_NAME = "google-gemini";
    private static final String QUOTA_FAILURE_TYPE = "type.googleapis.com/google.rpc.QuotaFailure";
    private static final String RETRY_INFO_TYPE = "type.googleapis.com/google.rpc.RetryInfo";
    private static final TypeReference<Map<String, Object>> STRING_OBJECT_MAP =
            new TypeReference<>() {
            };

    private static final String QUOTA_USER_MESSAGE =
            "Google Gemini 사용량 한도를 초과해 회의록 생성이 일시 중단되었습니다. 잠시 후 다시 시도하거나 관리자에게 문의해 주세요.";
    private static final String RATE_LIMIT_USER_MESSAGE =
            "Google Gemini 요청이 일시적으로 많아 회의록 생성이 지연되고 있습니다. 잠시 후 다시 시도해 주세요.";
    private static final String AUTH_USER_MESSAGE =
            "Google Gemini 인증 설정 문제로 회의록을 생성하지 못했습니다. 관리자에게 문의해 주세요.";
    private static final String INVALID_REQUEST_USER_MESSAGE =
            "Google Gemini 요청 형식 문제로 회의록을 생성하지 못했습니다. 관리자에게 문의해 주세요.";
    private static final String UNAVAILABLE_USER_MESSAGE =
            "Google Gemini 서비스가 일시적으로 응답하지 않습니다. 잠시 후 다시 시도해 주세요.";
    private static final String GENERIC_USER_MESSAGE =
            "AI 회의록 생성 중 일시적인 오류가 발생했습니다. 잠시 후 다시 시도해 주세요.";

    private final ObjectMapper objectMapper;

    /**
     * Gemini 오류 응답을 구조화된 provider 실패로 분류한다.
     *
     * <p>
     * 호출자/맥락: 요청 URL을 별도 metadata로 남기지 않아도 되는 테스트와 간단한 호출 경로에서 사용한다.
     *
     * <p>
     * 설명: 내부적으로 request URL 없는 overload로 위임한다.
     * 반환값의 {@code userMessage}는 public API에 노출 가능한 값이다.
     *
     * @param modelName Gemini 호출 모델명
     * @param httpStatus Gemini HTTP 상태 코드
     * @param responseBody Gemini 오류 JSON 문자열
     * @return 사용자/개발자 오류가 분리된 provider 실패 모델
     */
    public AiProviderFailure classify(String modelName, HttpStatusCode httpStatus, String responseBody) {
        return classify(modelName, httpStatus, responseBody, null);
    }

    /**
     * Gemini 오류 응답과 요청 URL을 구조화된 provider 실패로 분류한다.
     *
     * <p>
     * 호출자/맥락: {@code GoogleVertexClient.callRestApi}가 HTTP 오류를 잡은 뒤 호출한다.
     *
     * <p>
     * 책임/계약: {@code QuotaFailure} 목록은 metadata의 {@code quotaViolations}로 보존하고,
     * {@code RetryInfo.retryDelay}는 초 단위 정수로 올림해 {@code retryAfterSeconds}에 담는다.
     *
     * <p>
     * 설명: provider message에는 quota metric 같은 민감한 운영 정보가 포함될 수 있다.
     * 그래서 반환 객체의 {@code developerMessage}에만 두고, 사용자 메시지는 코드별 안전 문구를 사용한다.
     *
     * @param modelName Gemini 호출 모델명
     * @param httpStatus Gemini HTTP 상태 코드
     * @param responseBody Gemini 오류 JSON 문자열
     * @param requestUrl Gemini 요청 URL
     * @return 사용자/개발자 오류가 분리된 provider 실패 모델
     */
    public AiProviderFailure classify(String modelName,
                                      HttpStatusCode httpStatus,
                                      String responseBody,
                                      String requestUrl) {
        try {
            JsonNode root = objectMapper.readTree(responseBody);
            JsonNode error = root.path("error");
            String providerStatus = textOrNull(error.path("status"));
            String providerMessage = textOrNull(error.path("message"));
            Map<String, Object> metadata = extractMetadata(error, requestUrl);
            Integer retryAfterSeconds = extractRetryAfterSeconds(error.path("details"));
            AiProviderErrorCode errorCode = classifyCode(httpStatus, metadata);

            return AiProviderFailure.builder()
                    .providerName(PROVIDER_NAME)
                    .modelName(modelName)
                    .httpStatus(httpStatus == null ? null : httpStatus.value())
                    .providerStatus(providerStatus)
                    .errorCode(errorCode)
                    .userMessage(userMessageFor(errorCode))
                    .developerMessage(providerMessage)
                    .retryAfterSeconds(retryAfterSeconds)
                    .metadata(metadata)
                    .build();
        } catch (Exception parseException) {
            return buildGenericFailure(
                    modelName,
                    httpStatus,
                    "Failed to parse Google Gemini error response: " + parseException.getMessage(),
                    requestUrl);
        }
    }

    /**
     * Gemini HTTP client 예외를 일반 provider 실패로 변환한다.
     *
     * <p>
     * 호출자/맥락: Gemini 응답 본문을 얻지 못한 {@code RestClientException} 경로에서 사용한다.
     *
     * <p>
     * 책임/계약: HTTP 상태와 provider status를 알 수 없으므로 {@link AiProviderErrorCode#AI_PROVIDER_FAILED}로
     * 낮추고, 예외 메시지는 개발자 전용 메시지로만 보존한다.
     *
     * <p>
     * 설명: 네트워크 오류 문구는 사용자에게 직접 보여주지 않는다.
     * public 응답은 일반 AI 실패 안내를 사용한다.
     *
     * @param modelName Gemini 호출 모델명
     * @param exception RestTemplate 계열 client 예외
     * @param requestUrl Gemini 요청 URL
     * @return 일반 provider 실패 모델
     */
    public AiProviderFailure classifyClientException(String modelName,
                                                     RestClientException exception,
                                                     String requestUrl) {
        return buildGenericFailure(modelName, null, exception.getMessage(), requestUrl);
    }

    /**
     * 분류 또는 JSON 파싱이 불가능한 실패를 안전한 기본 provider 실패로 구성한다.
     *
     * <p>
     * 설명: 이 경로는 사용자가 재시도할 수 있는 일반 메시지만 제공한다.
     * 개발자 메시지는 원인 추적을 위해 DB/전용 로그로만 흐른다.
     */
    private AiProviderFailure buildGenericFailure(String modelName,
                                                  HttpStatusCode httpStatus,
                                                  String developerMessage,
                                                  String requestUrl) {
        Map<String, Object> metadata = new LinkedHashMap<>();
        if (requestUrl != null) {
            metadata.put("requestUrl", requestUrl);
        }
        return AiProviderFailure.builder()
                .providerName(PROVIDER_NAME)
                .modelName(modelName)
                .httpStatus(httpStatus == null ? null : httpStatus.value())
                .errorCode(AiProviderErrorCode.AI_PROVIDER_FAILED)
                .userMessage(GENERIC_USER_MESSAGE)
                .developerMessage(developerMessage)
                .metadata(metadata)
                .build();
    }

    /**
     * Gemini 오류 details에서 운영 진단에 필요한 metadata만 추출한다.
     *
     * <p>
     * 설명: 전체 provider 원문 JSON은 저장하지 않는다.
     * quota metric/id와 request URL처럼 장애 판단에 필요한 구조화 값만 남긴다.
     */
    private Map<String, Object> extractMetadata(JsonNode error, String requestUrl) {
        Map<String, Object> metadata = new LinkedHashMap<>();
        if (requestUrl != null) {
            metadata.put("requestUrl", requestUrl);
        }

        List<Map<String, Object>> quotaViolations = extractQuotaViolations(error.path("details"));
        if (!quotaViolations.isEmpty()) {
            metadata.put("quotaViolations", quotaViolations);
        }
        return metadata;
    }

    /**
     * Google {@code QuotaFailure} details를 DB 저장 가능한 map 목록으로 변환한다.
     *
     * <p>
     * 설명: model/location 같은 quotaDimensions는 원문 객체 대신 Map으로 변환한다.
     * details가 없거나 배열이 아니면 빈 목록을 반환한다.
     */
    private List<Map<String, Object>> extractQuotaViolations(JsonNode details) {
        List<Map<String, Object>> quotaViolations = new ArrayList<>();
        if (!details.isArray()) {
            return quotaViolations;
        }

        for (JsonNode detail : details) {
            if (!QUOTA_FAILURE_TYPE.equals(textOrNull(detail.path("@type")))) {
                continue;
            }
            JsonNode violations = detail.path("violations");
            if (!violations.isArray()) {
                continue;
            }
            for (JsonNode violation : violations) {
                Map<String, Object> violationMetadata = new LinkedHashMap<>();
                violationMetadata.put("quotaMetric", textOrNull(violation.path("quotaMetric")));
                violationMetadata.put("quotaId", textOrNull(violation.path("quotaId")));
                violationMetadata.put("quotaDimensions",
                        objectMapper.convertValue(violation.path("quotaDimensions"), STRING_OBJECT_MAP));
                quotaViolations.add(violationMetadata);
            }
        }
        return quotaViolations;
    }

    /**
     * Google {@code RetryInfo.retryDelay}를 초 단위 재시도 값으로 추출한다.
     *
     * <p>
     * 설명: Gemini 응답은 {@code "47s"}처럼 문자열 duration을 준다.
     * 값이 없으면 프론트 재시도 안내도 생략되도록 null을 반환한다.
     */
    private Integer extractRetryAfterSeconds(JsonNode details) {
        if (!details.isArray()) {
            return null;
        }

        for (JsonNode detail : details) {
            if (!RETRY_INFO_TYPE.equals(textOrNull(detail.path("@type")))) {
                continue;
            }
            String retryDelay = textOrNull(detail.path("retryDelay"));
            return parseRetryDelaySeconds(retryDelay);
        }
        return null;
    }

    /**
     * Google duration 문자열을 초 단위 정수로 변환한다.
     *
     * <p>
     * 설명: 소수 초가 오면 사용자가 너무 일찍 재시도하지 않도록 올림한다.
     * 파싱할 수 없는 값은 null로 두어 안내를 추가하지 않는다.
     */
    private Integer parseRetryDelaySeconds(String retryDelay) {
        if (retryDelay == null || !retryDelay.endsWith("s")) {
            return null;
        }
        String secondsText = retryDelay.substring(0, retryDelay.length() - 1);
        try {
            BigDecimal seconds = new BigDecimal(secondsText);
            return seconds.setScale(0, RoundingMode.CEILING).intValue();
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * HTTP 상태와 quota metadata를 표준 provider 오류 코드로 매핑한다.
     *
     * <p>
     * 설명: quota 상세가 있는 429는 사용량/요금제 문제로 분류한다.
     * 같은 429라도 상세가 없으면 단기 rate limit으로 다르게 안내한다.
     */
    private AiProviderErrorCode classifyCode(HttpStatusCode httpStatus, Map<String, Object> metadata) {
        Integer statusValue = httpStatus == null ? null : httpStatus.value();
        if (statusValue != null && statusValue == 429 && metadata.containsKey("quotaViolations")) {
            return AiProviderErrorCode.GOOGLE_GEMINI_QUOTA_EXHAUSTED;
        }
        if (statusValue != null && statusValue == 429) {
            return AiProviderErrorCode.GOOGLE_GEMINI_RATE_LIMITED;
        }
        if (statusValue != null && (statusValue == 401 || statusValue == 403)) {
            return AiProviderErrorCode.GOOGLE_GEMINI_AUTH_FAILED;
        }
        if (statusValue != null && statusValue == 400) {
            return AiProviderErrorCode.GOOGLE_GEMINI_INVALID_REQUEST;
        }
        if (statusValue != null && statusValue >= 500) {
            return AiProviderErrorCode.GOOGLE_GEMINI_UNAVAILABLE;
        }
        return AiProviderErrorCode.AI_PROVIDER_FAILED;
    }

    /**
     * 표준 provider 오류 코드에 대응하는 사용자용 안전 메시지를 반환한다.
     *
     * <p>
     * 설명: 이 메시지는 status API, 실패 메일, React 오류 모달로 전달될 수 있다.
     * provider 원문 URL, quota JSON, API key, prompt 본문은 포함하지 않는다.
     */
    private String userMessageFor(AiProviderErrorCode errorCode) {
        return switch (errorCode) {
            case GOOGLE_GEMINI_QUOTA_EXHAUSTED -> QUOTA_USER_MESSAGE;
            case GOOGLE_GEMINI_RATE_LIMITED -> RATE_LIMIT_USER_MESSAGE;
            case GOOGLE_GEMINI_AUTH_FAILED -> AUTH_USER_MESSAGE;
            case GOOGLE_GEMINI_INVALID_REQUEST -> INVALID_REQUEST_USER_MESSAGE;
            case GOOGLE_GEMINI_UNAVAILABLE -> UNAVAILABLE_USER_MESSAGE;
            case AI_PROVIDER_FAILED -> GENERIC_USER_MESSAGE;
        };
    }

    private String textOrNull(JsonNode node) {
        if (node == null || node.isMissingNode() || node.isNull()) {
            return null;
        }
        return node.asText();
    }
}
