package meetings.minutes.client.error;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests Google Gemini provider error classification.
 */
class GoogleGeminiErrorClassifierTest {

    private final GoogleGeminiErrorClassifier classifier = new GoogleGeminiErrorClassifier(new ObjectMapper());

    @Test
    @DisplayName("classifies Gemini quota JSON as safe quota exhausted failure")
    void classifyQuotaFailure() {
        String providerBody = """
                {
                  "error": {
                    "code": 429,
                    "message": "You exceeded your current quota. Quota exceeded for metric: generativelanguage.googleapis.com/generate_content_free_tier_requests",
                    "status": "RESOURCE_EXHAUSTED",
                    "details": [
                      {
                        "@type": "type.googleapis.com/google.rpc.QuotaFailure",
                        "violations": [
                          {
                            "quotaMetric": "generativelanguage.googleapis.com/generate_content_free_tier_input_token_count",
                            "quotaId": "GenerateContentInputTokensPerModelPerDay-FreeTier",
                            "quotaDimensions": {
                              "location": "global",
                              "model": "gemini-3.1-pro"
                            }
                          }
                        ]
                      },
                      {
                        "@type": "type.googleapis.com/google.rpc.RetryInfo",
                        "retryDelay": "47s"
                      }
                    ]
                  }
                }
                """;

        AiProviderFailure failure = classifier.classify(
                "gemini-3.1-pro-preview",
                HttpStatus.TOO_MANY_REQUESTS,
                providerBody);

        assertThat(failure.getErrorCode()).isEqualTo(AiProviderErrorCode.GOOGLE_GEMINI_QUOTA_EXHAUSTED);
        assertThat(failure.getProviderName()).isEqualTo("google-gemini");
        assertThat(failure.getModelName()).isEqualTo("gemini-3.1-pro-preview");
        assertThat(failure.getHttpStatus()).isEqualTo(429);
        assertThat(failure.getProviderStatus()).isEqualTo("RESOURCE_EXHAUSTED");
        assertThat(failure.getRetryAfterSeconds()).isEqualTo(47);
        assertThat(failure.getUserMessage())
                .isEqualTo("Google Gemini 사용량 한도를 초과해 회의록 생성이 일시 중단되었습니다. 잠시 후 다시 시도하거나 관리자에게 문의해 주세요.");
        assertThat(failure.getDeveloperMessage()).contains("Quota exceeded");

        Object quotaViolations = failure.getMetadata().get("quotaViolations");
        assertThat(quotaViolations).isInstanceOf(List.class);
        List<?> violations = (List<?>) quotaViolations;
        assertThat(violations).hasSize(1);
        assertThat(violations.get(0)).isInstanceOf(Map.class);
        @SuppressWarnings("unchecked")
        Map<String, Object> firstViolation = (Map<String, Object>) violations.get(0);
        assertThat(firstViolation)
                .containsEntry("quotaId", "GenerateContentInputTokensPerModelPerDay-FreeTier")
                .containsEntry("quotaMetric", "generativelanguage.googleapis.com/generate_content_free_tier_input_token_count");
    }

    @Test
    @DisplayName("classifies bare Gemini 429 as rate limited failure")
    void classifyBareRateLimitFailure() {
        String providerBody = """
                {
                  "error": {
                    "code": 429,
                    "message": "Please retry later.",
                    "status": "RESOURCE_EXHAUSTED"
                  }
                }
                """;

        AiProviderFailure failure = classifier.classify(
                "gemini-3.1-pro-preview",
                HttpStatus.TOO_MANY_REQUESTS,
                providerBody);

        assertThat(failure.getErrorCode()).isEqualTo(AiProviderErrorCode.GOOGLE_GEMINI_RATE_LIMITED);
        assertThat(failure.getUserMessage()).contains("잠시 후 다시 시도");
        assertThat(failure.getDeveloperMessage()).contains("Please retry later.");
    }

    @Test
    @DisplayName("uses generic provider failure when Gemini body cannot be parsed")
    void classifyMalformedBody() {
        AiProviderFailure failure = classifier.classify(
                "gemini-3.1-pro-preview",
                HttpStatus.INTERNAL_SERVER_ERROR,
                "not-json");

        assertThat(failure.getErrorCode()).isEqualTo(AiProviderErrorCode.AI_PROVIDER_FAILED);
        assertThat(failure.getUserMessage()).isEqualTo("AI 회의록 생성 중 일시적인 오류가 발생했습니다. 잠시 후 다시 시도해 주세요.");
        assertThat(failure.getDeveloperMessage()).contains("Failed to parse Google Gemini error response");
    }
}
