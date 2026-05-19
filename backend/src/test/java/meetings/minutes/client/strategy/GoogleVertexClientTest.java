package meetings.minutes.client.strategy;

import com.fasterxml.jackson.databind.ObjectMapper;
import meetings.minutes.client.error.AiProviderErrorCode;
import meetings.minutes.client.error.AiProviderException;
import meetings.minutes.client.error.GoogleGeminiErrorClassifier;
import meetings.minutes.client.model.MinutesGenerationRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

/**
 * Tests Google Gemini REST client error mapping.
 */
class GoogleVertexClientTest {

    @Test
    @DisplayName("Gemini 429 quota response becomes structured provider exception")
    void generateMapsGeminiQuotaErrorToProviderException() {
        ObjectMapper objectMapper = new ObjectMapper();
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        GoogleVertexClient client = new GoogleVertexClient(
                objectMapper,
                restTemplate,
                new GoogleGeminiErrorClassifier(objectMapper));

        String modelName = "gemini-3.1-pro-preview";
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
                            "quotaMetric": "generativelanguage.googleapis.com/generate_content_free_tier_requests",
                            "quotaId": "GenerateRequestsPerDayPerProjectPerModel-FreeTier",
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

        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/%s:generateContent".formatted(modelName)))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(providerBody));

        MinutesGenerationRequest request = MinutesGenerationRequest.builder()
                .apiKey("test-api-key")
                .modelName(modelName)
                .systemPrompt("system prompt")
                .userPrompt("meeting transcript")
                .build();

        assertThatThrownBy(() -> client.generate(request))
                .isInstanceOfSatisfying(AiProviderException.class, exception -> {
                    AiProviderException providerException = (AiProviderException) exception;
                    assertThat(providerException.getFailure().getErrorCode())
                            .isEqualTo(AiProviderErrorCode.GOOGLE_GEMINI_QUOTA_EXHAUSTED);
                    assertThat(providerException.getFailure().getUserMessage())
                            .doesNotContain("generativelanguage.googleapis.com")
                            .doesNotContain("QuotaFailure");
                    assertThat(providerException.getFailure().getDeveloperMessage())
                            .contains("Quota exceeded");
                });

        server.verify();
    }
}
