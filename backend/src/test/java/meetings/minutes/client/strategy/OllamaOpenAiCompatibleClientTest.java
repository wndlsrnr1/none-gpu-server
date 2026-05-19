package meetings.minutes.client.strategy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import meetings.minutes.client.error.AiProviderErrorCode;
import meetings.minutes.client.error.AiProviderException;
import meetings.minutes.client.error.OpenAiCompatibleErrorClassifier;
import meetings.minutes.client.model.MinutesGenerationRequest;
import meetings.minutes.client.model.MinutesGenerationResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import static org.hamcrest.Matchers.containsString;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/**
 * Tests the Ollama/OpenAI-compatible minutes client contract.
 */
class OllamaOpenAiCompatibleClientTest {

    @Test
    @DisplayName("Ollama client sends Chat Completions request with long output budget and parses content")
    void generateUsesOpenAiChatCompletionsContract() {
        ObjectMapper objectMapper = new ObjectMapper();
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        OllamaOpenAiCompatibleClient client = new OllamaOpenAiCompatibleClient(
                objectMapper,
                restTemplate,
                new OpenAiCompatibleErrorClassifier(objectMapper));

        ObjectNode settings = objectMapper.createObjectNode();
        settings.put("temperature", 0.2);
        settings.put("topP", 0.95);
        settings.put("maxTokens", 8192);
        settings.put("reasoningEffort", "none");
        ObjectNode responseFormat = settings.putObject("responseFormat");
        responseFormat.put("type", "json_object");

        server.expect(requestTo("http://local-llm-26b:11434/v1/chat/completions"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().string(containsString("\"model\":\"gemma4-26b-a4b-q4km-ctx32768-out8192\"")))
                .andExpect(content().string(containsString("\"max_tokens\":8192")))
                .andExpect(content().string(containsString("\"temperature\":0.2")))
                .andExpect(content().string(containsString("\"top_p\":0.95")))
                .andExpect(content().string(containsString("\"reasoning_effort\":\"none\"")))
                .andExpect(content().string(containsString("\"response_format\":{\"type\":\"json_object\"}")))
                .andExpect(content().string(containsString("\"stream\":false")))
                .andExpect(content().string(containsString("\"role\":\"system\"")))
                .andExpect(content().string(containsString("\"content\":\"system prompt\"")))
                .andExpect(content().string(containsString("\"role\":\"user\"")))
                .andExpect(content().string(containsString("\"content\":\"meeting transcript\"")))
                .andRespond(withSuccess("""
                        {
                          "choices": [
                            {
                              "message": {
                                "role": "assistant",
                                "content": "{\\"title\\":\\"Gemma minutes\\",\\"summary\\":\\"테스트 요약\\"}"
                              }
                            }
                          ]
                        }
                        """, MediaType.APPLICATION_JSON));

        MinutesGenerationRequest request = MinutesGenerationRequest.builder()
                .baseUrl("http://local-llm-26b:11434/v1")
                .apiKey("ollama")
                .modelName("gemma4-26b-a4b-q4km-ctx32768-out8192")
                .systemPrompt("system prompt")
                .userPrompt("meeting transcript")
                .settings(settings)
                .build();

        MinutesGenerationResponse response = client.generate(request);

        assertThat(response.isParsed()).isTrue();
        assertThat(response.getParsedResponse().getTitle()).isEqualTo("Gemma minutes");
        assertThat(response.getParsedResponse().getSummary()).isEqualTo("테스트 요약");
        assertThat(response.getRawContent()).contains("Gemma minutes");
        server.verify();
    }

    @Test
    @DisplayName("Ollama client defaults to 8192 max tokens when config omits maxTokens")
    void generateUsesLongDefaultMaxTokens() {
        ObjectMapper objectMapper = new ObjectMapper();
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        OllamaOpenAiCompatibleClient client = new OllamaOpenAiCompatibleClient(
                objectMapper,
                restTemplate,
                new OpenAiCompatibleErrorClassifier(objectMapper));

        server.expect(requestTo("http://local-llm-26b:11434/v1/chat/completions"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().string(containsString("\"max_tokens\":8192")))
                .andExpect(content().string(containsString("\"reasoning_effort\":\"none\"")))
                .andExpect(content().string(containsString("\"response_format\":{\"type\":\"json_object\"}")))
                .andRespond(withSuccess("""
                        {
                          "choices": [
                            {
                              "message": {
                                "role": "assistant",
                                "content": "{\\"title\\":\\"Default options\\"}"
                              }
                            }
                          ]
                        }
                        """, MediaType.APPLICATION_JSON));

        MinutesGenerationRequest request = MinutesGenerationRequest.builder()
                .baseUrl("http://local-llm-26b:11434/v1/")
                .apiKey("ollama")
                .modelName("gemma4-26b-a4b-q4km-ctx32768-out8192")
                .systemPrompt("system")
                .userPrompt("user")
                .build();

        MinutesGenerationResponse response = client.generate(request);

        assertThat(response.isParsed()).isTrue();
        assertThat(response.getParsedResponse().getTitle()).isEqualTo("Default options");
        server.verify();
    }

    @Test
    @DisplayName("Ollama provider failure becomes structured provider exception")
    void generateMapsOpenAiCompatibleFailureToProviderException() {
        ObjectMapper objectMapper = new ObjectMapper();
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        OllamaOpenAiCompatibleClient client = new OllamaOpenAiCompatibleClient(
                objectMapper,
                restTemplate,
                new OpenAiCompatibleErrorClassifier(objectMapper));

        server.expect(requestTo("http://local-llm-26b:11434/v1/chat/completions"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("""
                                {
                                  "error": {
                                    "message": "model is loading",
                                    "type": "server_error",
                                    "code": "unavailable"
                                  }
                                }
                                """));

        MinutesGenerationRequest request = MinutesGenerationRequest.builder()
                .baseUrl("http://local-llm-26b:11434/v1")
                .apiKey("ollama")
                .modelName("gemma4-26b-a4b-q4km-ctx32768-out8192")
                .systemPrompt("system")
                .userPrompt("user")
                .build();

        assertThatThrownBy(() -> client.generate(request))
                .isInstanceOfSatisfying(AiProviderException.class, exception -> {
                    AiProviderException providerException = (AiProviderException) exception;
                    assertThat(providerException.getFailure().getProviderName())
                            .isEqualTo("openai-compatible");
                    assertThat(providerException.getFailure().getErrorCode())
                            .isEqualTo(AiProviderErrorCode.AI_PROVIDER_FAILED);
                    assertThat(providerException.getFailure().getDeveloperMessage())
                            .contains("model is loading");
                    assertThat(providerException.getFailure().getUserMessage())
                            .doesNotContain("model is loading");
                });

        server.verify();
    }
}
